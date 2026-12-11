package com.neocomputers.phone;

import com.neocomputers.vm.LuaMachine;
import com.neocomputers.vm.ScreenBuffer;
import com.neocomputers.vm.components.GpuComponent;
import com.neocomputers.vm.components.ModemComponent;
import java.util.UUID;

/** Um celular ligado (por ID): maquina Lua + tela 144x256 + componentes (gpu, phone, modem). Vive enquanto o dono esta online. */
public final class PhoneSession {
    public static final int W = 144, H = 256;

    public final String id;
    public final LuaMachine machine;
    public final ScreenBuffer screen = new ScreenBuffer(W, H);
    public final PhoneStore store;

    public volatile UUID playerId;
    public volatile String playerName = "";
    public volatile boolean screenOpen;
    public volatile boolean unlocked = true;
    public volatile boolean sim;
    public volatile int cell, wifi;
    public volatile long dayTime;
    public volatile int weather;                         // 0 limpo, 1 chuva, 2 tempestade
    public volatile double px, py, pz;
    public volatile float yaw;
    public volatile String dimension = "";
    public volatile boolean rebootRequested;
    public volatile int[] preview;                       // null = sem previa; senao {x, y, w, h, selfie}
    public volatile boolean previewDirty;
    public volatile int photoRequest;                    // 0 = nenhum, 1 = camera traseira, 2 = selfie
    volatile String notice;                              // aviso a mostrar ao jogador (thread principal)

    private long restartAt = -1, bootTick;
    private int crashes;

    public PhoneSession(String id, PhoneStore store) {
        this.id = id;
        this.store = store;
        this.machine = new LuaMachine(UUID.nameUUIDFromBytes(("phone:" + id).getBytes()).toString());
    }

    public boolean internet() { return (sim && cell > 0) || wifi > 0; }

    /** Marca a tela como suja para o proximo frame ser enviado. */
    public void touchScreen() { screen.fill(1, 1, 1, 1, screen.get(1, 1)); }

    private void boot(long tick) {
        String addr = machine.address();
        machine.reset();
        machine.clearComponents();
        screen.configure(320, 480);
        screen.resize(W, H);
        machine.addComponent(new GpuComponent(addr, screen));
        machine.addComponent(new PhoneComponent(this));
        machine.addComponent(new ModemComponent(machine, addr, PhoneManager.NET));
        machine.budgetMultiplier = 1.0;
        machine.totalMemoryKb = 512;
        machine.threads = 1;
        screen.clear(0);
        String custom = store.os(id);
        machine.start(custom.isEmpty() ? PhoneManager.osCode() : custom, tick);
        bootTick = tick;
    }

    /** Chamado todo tick de servidor. Retorna true se um frame deve ser enviado agora. */
    public boolean tick(long t) {
        if (rebootRequested) {
            rebootRequested = false;
            machine.reset();
            restartAt = -1;
        }
        switch (machine.state()) {
            case NEW -> boot(t);
            case STOPPED -> {
                if (machine.consumeReboot()) machine.reset();
                else if (restartAt < 0) restartAt = t + 40;
            }
            case CRASHED -> {
                if (restartAt < 0) {
                    restartAt = t + 100;
                    if (!store.os(id).isEmpty() && ++crashes >= 2) {   // sistema proprio quebrado: volta para o NeoOS
                        store.setOs(id, "");
                        crashes = 0;
                        notice = "Seu sistema personalizado falhou duas vezes. NeoOS restaurado.";
                    }
                }
            }
            default -> { if (t - bootTick > 400) crashes = 0; }
        }
        if (restartAt >= 0 && t >= restartAt) { restartAt = -1; machine.reset(); }
        machine.tick(t);
        while (machine.pollOutput() != null) { /* print() do celular e descartado */ }
        return screenOpen && ((screen.isDirty() && t % 2 == 0) || t % 40 == 0);
    }

    public void stop() { machine.stop(); }
}
