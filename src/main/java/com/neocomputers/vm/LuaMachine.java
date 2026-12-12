package com.neocomputers.vm;

import com.neocomputers.NeoComputers;
import com.neocomputers.core.NCConfig;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import org.luaj.vm2.Globals;
import org.luaj.vm2.LoadState;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaFunction;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.compiler.LuaC;
import org.luaj.vm2.lib.Bit32Lib;
import org.luaj.vm2.lib.BaseLib;
import org.luaj.vm2.lib.CoroutineLib;
import org.luaj.vm2.lib.DebugLib;
import org.luaj.vm2.lib.PackageLib;
import org.luaj.vm2.lib.StringLib;
import org.luaj.vm2.lib.TableLib;
import org.luaj.vm2.lib.VarArgFunction;
import org.luaj.vm2.lib.jse.JseMathLib;

/**
 * Uma maquina Lua. O Lua roda numa corrotina; computer.pullSignal faz yield para o host.
 * Cada "passo" (resume) roda no pool de threads, com limite de instrucoes e de tempo.
 */
public final class LuaMachine {
    public enum State { NEW, RUNNING, STOPPED, CRASHED }
    private enum Pending { NONE, SHUTDOWN, REBOOT }

    private static final int HOOK_INTERVAL = 2000; // deve bater com HOOK_COUNT do sandbox

    private final String address;
    private final Map<String, Component> components = new LinkedHashMap<>();
    private final ConcurrentLinkedQueue<Object[]> signals = new ConcurrentLinkedQueue<>();
    private final ConcurrentLinkedQueue<String> output = new ConcurrentLinkedQueue<>();
    private final AtomicBoolean busy = new AtomicBoolean();

    private volatile State state = State.NEW;
    private volatile Pending pending = Pending.NONE;
    private volatile boolean rebootRequested;
    private volatile long nowTick, startTick, wakeTick;

    /** Data centers (Fase 5) multiplicam o orcamento de instrucoes. */
    public volatile double budgetMultiplier = 1.0;
    /** Soma da RAM instalada (informativo; ainda nao limita o Lua). */
    public volatile int totalMemoryKb = 256;
    /** Threads da rede de data centers (informativo, vem do GridScanner). */
    public volatile int threads = 1;

    private Globals globals;
    private LuaValue co, resumeFn, statusFn;
    private volatile long instrUsed, instrBudget, deadlineNanos;

    public LuaMachine(String address) { this.address = address; }

    public String address() { return address; }
    public State state() { return state; }
    public boolean isRunning() { return state == State.RUNNING; }

    public void addComponent(Component c) { components.put(c.address(), c); }
    public synchronized void clearComponents() { components.clear(); }

    public void pushSignal(Object... args) {
        if (state == State.RUNNING && signals.size() < 256) signals.add(args);
    }

    public String pollOutput() { return output.poll(); }

    public boolean consumeReboot() {
        boolean r = rebootRequested; rebootRequested = false; return r;
    }

    // ---------- ciclo de vida ----------

    private String fallbackCode;
    private boolean usingFallback;

    /** Inicia com um firmware; se ele quebrar logo no comeco (ate ~10 s), cai para o firmware padrao em vez de morrer. */
    public synchronized void startWithFallback(String code, String fallback, long tick) {
        this.fallbackCode = fallback;
        this.usingFallback = code.equals(fallback);
        start(code, tick);
    }

    private boolean tryFallback(String msg) {
        if (fallbackCode == null || usingFallback || nowTick - startTick > 200) return false;
        usingFallback = true;
        output.add("[erro] firmware da EEPROM falhou: " + msg);
        output.add("[NeoBIOS] iniciando o firmware padrao. A EEPROM nao foi alterada (use 'flash -r' para limpar).");
        synchronized (this) {
            long tk = nowTick;
            stopInternal(State.NEW);
            signals.clear();
            try {
                build(fallbackCode);
                startTick = tk; nowTick = tk; wakeTick = 0;
                pending = Pending.NONE;
                state = State.RUNNING;
                for (Component c : components.values()) c.onStart();
            } catch (Throwable t) {
                crash("falha ao iniciar o firmware padrao: " + t);
            }
        }
        return true;
    }

    public synchronized void start(String code, long tick) {
        stopInternal(State.NEW);
        signals.clear();
        try {
            build(code);
            startTick = tick; nowTick = tick; wakeTick = 0;
            pending = Pending.NONE;
            state = State.RUNNING;
            for (Component c : components.values()) c.onStart();
        } catch (Throwable t) {
            crash("falha ao iniciar: " + (t instanceof LuaError ? t.getMessage() : t.toString()));
        }
    }

    public synchronized void stop() { stopInternal(State.STOPPED); }
    public synchronized void reset() { stopInternal(State.NEW); signals.clear(); rebootRequested = false; }

    private void stopInternal(State to) {
        state = to;
        for (Component c : components.values()) c.onStop();
        co = null; resumeFn = null; statusFn = null; globals = null;
    }

    private synchronized void crash(String msg) {
        output.add("[erro] " + msg);
        NeoComputers.LOGGER.warn("Maquina {} caiu: {}", address, msg);
        stopInternal(State.CRASHED);
    }

    // ---------- tick (thread do servidor) ----------

    public void tick(long gameTick) {
        if (state != State.RUNNING) return;
        nowTick = gameTick;
        if (busy.get()) return;
        if (signals.isEmpty() && gameTick < wakeTick) return;
        if (!busy.compareAndSet(false, true)) return;
        MachineManager.pool().submit(() -> {
            try { step(); } finally { busy.set(false); }
        });
    }

    // ---------- passo (thread da VM) ----------

    private void step() {
        LuaValue c = co, rf = resumeFn, sf = statusFn;
        if (c == null || rf == null || sf == null || state != State.RUNNING) return;
        try {
            Object[] sig = signals.poll();
            Varargs args = sig == null ? LuaValue.NONE : LuaValues.varargs(sig);
            instrUsed = 0;
            instrBudget = (long) (NCConfig.INSTRUCTION_BUDGET_PER_TICK.get() * budgetMultiplier);
            deadlineNanos = System.nanoTime() + NCConfig.VM_TIMEOUT_MS.get() * 1_000_000L;

            Varargs r = rf.invoke(LuaValue.varargsOf(c, args));
            if (state != State.RUNNING) return;

            if (!r.arg1().toboolean()) {
                String msg = r.arg(2).tojstring();
                if (tryFallback(msg)) return;
                crash(msg);
                return;
            }
            Pending p = pending;
            if (p != Pending.NONE) {
                pending = Pending.NONE;
                if (p == Pending.REBOOT) rebootRequested = true;
                synchronized (this) { stopInternal(State.STOPPED); }
                return;
            }
            if (sf.call(c).tojstring().equals("dead")) {
                output.add("[programa terminou]");
                synchronized (this) { stopInternal(State.STOPPED); }
                return;
            }
            LuaValue t = r.arg(2);
            if (t.type() == LuaValue.TNUMBER && !Double.isInfinite(t.todouble()) && t.todouble() >= 0) {
                wakeTick = nowTick + Math.max(1L, (long) Math.ceil(t.todouble() * 20.0));
            } else {
                wakeTick = Long.MAX_VALUE; // so acorda com sinal
            }
        } catch (Throwable t) {
            crash(String.valueOf(t));
        }
    }

    // ---------- construcao do ambiente Lua ----------

    private static LuaFunction fn(Function<Varargs, Varargs> f) {
        return new VarArgFunction() {
            @Override public Varargs invoke(Varargs a) { return f.apply(a); }
        };
    }

    private void build(String code) {
        Globals g = new Globals();
        g.load(new BaseLib());
        g.load(new PackageLib()); // as outras libs registram-se em package.loaded
        g.load(new Bit32Lib());
        g.load(new TableLib());
        g.load(new StringLib());
        g.load(new CoroutineLib());
        g.load(new JseMathLib());
        g.load(new DebugLib());
        LoadState.install(g);
        LuaC.install(g);
        // sem acesso a arquivos / modulos
        g.set("dofile", LuaValue.NIL);
        g.set("loadfile", LuaValue.NIL);
        g.set("require", LuaValue.NIL);
        g.set("package", LuaValue.NIL);

        LuaValue coLib = g.get("coroutine");
        this.resumeFn = coLib.get("resume");
        this.statusFn = coLib.get("status");

        g.set("__nc_hook", fn(a -> {
            instrUsed += HOOK_INTERVAL;
            if (instrUsed > instrBudget) throw new LuaError("too long without yielding (instructions)");
            if (System.nanoTime() > deadlineNanos) throw new LuaError("too long without yielding (time)");
            return LuaValue.NONE;
        }));
        g.set("__nc_shutdown", fn(a -> {
            pending = a.arg1().toboolean() ? Pending.REBOOT : Pending.SHUTDOWN;
            return LuaValue.NONE;
        }));
        g.set("__nc_code", code);

        g.set("print", fn(a -> {
            StringBuilder sb = new StringBuilder();
            for (int i = 1; i <= a.narg(); i++) {
                if (i > 1) sb.append('\t');
                sb.append(a.arg(i).tojstring());
            }
            String line = sb.length() > 240 ? sb.substring(0, 240) : sb.toString();
            if (output.size() < 100) output.add(line);
            return LuaValue.NONE;
        }));

        installComputer(g);
        installComponent(g);

        LuaValue boot = g.load(SandboxScript.CODE, "=sandbox");
        this.co = coLib.get("create").call(boot);
        this.globals = g;
    }

    private void installComputer(Globals g) {
        LuaTable computer = new LuaTable();
        computer.set("address", fn(a -> LuaValue.valueOf(address)));
        computer.set("totalMemory", fn(a -> LuaValue.valueOf(totalMemoryKb * 1024)));
        computer.set("threads", fn(a -> LuaValue.valueOf(threads)));
        computer.set("speed", fn(a -> LuaValue.valueOf(budgetMultiplier)));
        computer.set("uptime", fn(a -> LuaValue.valueOf((nowTick - startTick) / 20.0)));
        computer.set("pushSignal", fn(a -> {
            int n = Math.min(a.narg(), 8);
            Object[] o = new Object[n];
            for (int i = 0; i < n; i++) o[i] = LuaValues.toJava(a.arg(i + 1));
            pushSignal(o);
            return LuaValue.NONE;
        }));
        // compatibilidade com programas do OpenComputers
        computer.set("getBootAddress", fn(a -> {
            for (Component c : components.values()) {
                if (c.type().equals("eeprom")) {
                    LuaValue v = c.invoke("getData", LuaValue.NONE).arg1();
                    return v.isstring() && !v.tojstring().isEmpty() ? v : LuaValue.NIL;
                }
            }
            return LuaValue.NIL;
        }));
        computer.set("setBootAddress", fn(a -> {
            for (Component c : components.values()) {
                if (c.type().equals("eeprom")) { c.invoke("setData", a.arg1().isnil() ? LuaValue.valueOf("") : a.arg1()); break; }
            }
            return LuaValue.NONE;
        }));
        computer.set("tmpAddress", fn(a -> LuaValue.valueOf(com.neocomputers.storage.DiskVolume.tmpAddress(address))));
        computer.set("freeMemory", fn(a -> LuaValue.valueOf(totalMemoryKb * 1024 * 0.75)));
        computer.set("energy", fn(a -> LuaValue.valueOf(1000)));
        computer.set("maxEnergy", fn(a -> LuaValue.valueOf(1000)));
        computer.set("getArchitecture", fn(a -> LuaValue.valueOf("Lua 5.2")));
        computer.set("beep", fn(a -> LuaValue.NONE));
        computer.set("users", fn(a -> new LuaTable()));
        computer.set("realTime", fn(a -> LuaValue.valueOf(System.currentTimeMillis() / 1000.0)));
        g.set("computer", computer);
    }

    private void installComponent(Globals g) {
        final Map<String, Component> comps = Collections.unmodifiableMap(new LinkedHashMap<>(components));
        LuaTable t = new LuaTable();
        final LuaTable callMeta = new LuaTable();
        // como no OpenComputers: a tabela devolvida tambem funciona como iterador (component.list("gpu")())
        callMeta.set("__call", fn(a -> a.arg1().checktable().next(a.arg(2))));
        t.set("list", fn(a -> {
            String filter = a.optjstring(1, null);
            boolean exact = a.optboolean(2, false);
            LuaTable out = new LuaTable();
            for (Component c : comps.values())
                if (filter == null || (exact ? c.type().equals(filter) : c.type().contains(filter)))
                    out.set(c.address(), LuaValue.valueOf(c.type()));
            out.setmetatable(callMeta);
            return out;
        }));
        t.set("type", fn(a -> {
            Component c = comps.get(a.checkjstring(1));
            return c == null ? LuaValue.NIL : LuaValue.valueOf(c.type());
        }));
        t.set("methods", fn(a -> {
            Component c = comps.get(a.checkjstring(1));
            if (c == null) throw new LuaError("no such component");
            LuaTable m = new LuaTable();
            for (String s : c.methods()) m.set(s, LuaValue.TRUE);
            return m;
        }));
        t.set("invoke", fn(a -> {
            Component c = comps.get(a.checkjstring(1));
            if (c == null) throw new LuaError("no such component");
            return c.invoke(a.checkjstring(2), a.subargs(3));
        }));
        g.set("component", t);
    }
}
