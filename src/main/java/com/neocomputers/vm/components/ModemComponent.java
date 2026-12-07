package com.neocomputers.vm.components;

import com.neocomputers.vm.Component;
import com.neocomputers.vm.LuaMachine;
import com.neocomputers.vm.RouterNetwork;
import java.util.Set;
import java.util.UUID;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;

/** modem: aparece quando o computador esta encostado em um roteador. Sinal: modem_message(local, remoto, porta, dist, ...) */
public final class ModemComponent implements Component {
    private final String address, net, net2;
    private final RouterNetwork.Endpoint ep;

    public ModemComponent(LuaMachine machine, String machineAddress, String net) {
        this(machine, machineAddress, net, null);
    }

    /** net2 (opcional): segunda rede, usada para ligar computadores com roteador a rede dos celulares. */
    public ModemComponent(LuaMachine machine, String machineAddress, String net, String net2) {
        this.address = UUID.nameUUIDFromBytes((machineAddress + ":modem").getBytes()).toString();
        this.net = net;
        this.net2 = net2;
        this.ep = new RouterNetwork.Endpoint(machine, address);
    }

    @Override public String type() { return "modem"; }
    @Override public String address() { return address; }
    @Override public Set<String> methods() { return Set.of("open", "close", "isOpen", "send", "broadcast"); }
    @Override public void onStart() { RouterNetwork.join(net, ep); if (net2 != null) RouterNetwork.join(net2, ep); }
    @Override public void onStop() {
        RouterNetwork.leave(net, address);
        if (net2 != null) RouterNetwork.leave(net2, address);
        ep.ports.clear();
    }

    private int deliver(String target, int port, Object[] pl) {
        int n = RouterNetwork.deliver(net, ep, target, port, pl);
        if (net2 != null) n += RouterNetwork.deliver(net2, ep, target, port, pl);
        return n;
    }

    private static Object[] payload(Varargs a, int from) {
        int n = Math.min(Math.max(0, a.narg() - from + 1), 8);
        Object[] o = new Object[n];
        for (int i = 0; i < n; i++) {
            LuaValue v = a.arg(from + i);
            o[i] = switch (v.type()) {
                case LuaValue.TBOOLEAN -> v.toboolean();
                case LuaValue.TNUMBER -> v.todouble();
                case LuaValue.TSTRING -> { String s = v.tojstring(); yield s.length() > 8192 ? s.substring(0, 8192) : s; }
                default -> null;
            };
        }
        return o;
    }

    @Override
    public Varargs invoke(String m, Varargs a) {
        switch (m) {
            case "open": ep.ports.add(a.checkint(1)); return LuaValue.TRUE;
            case "close":
                if (a.narg() == 0) ep.ports.clear(); else ep.ports.remove(a.checkint(1));
                return LuaValue.TRUE;
            case "isOpen": return LuaValue.valueOf(ep.ports.contains(a.checkint(1)));
            case "send": return LuaValue.valueOf(deliver(a.checkjstring(1), a.checkint(2), payload(a, 3)) > 0);
            case "broadcast": return LuaValue.valueOf(deliver(null, a.checkint(1), payload(a, 2)) > 0);
            default: throw new LuaError("no such method: " + m);
        }
    }
}
