package com.neocomputers.phone;

import com.neocomputers.vm.LuaMachine;
import com.neocomputers.vm.ScreenBuffer;
import com.neocomputers.vm.components.GpuComponent;
import com.neocomputers.vm.components.ModemComponent;
import java.util.UUID;

/** Um celular ligado: maquina Lua + tela 144x256 + componentes (gpu, phone, modem). Vive enquanto o jogador esta online. */
public final class PhoneSession {
    public static final int W = 144, H = 256;

    public final UUID playerId;
    public final String playerName;
    public final LuaMachine machine;
    public final ScreenBuffer screen = new ScreenBuffer(W, H);
    public final PhoneStore store;

    public volatile boolean screenOpen;
    public volatile String[] online = new String[0];
    public volatile long dayTime;
    private long restartAt = -1;

    public PhoneSession(UUID playerId, String playerName, PhoneStore store) {
        this.playerId = playerId;
        this.playerName = playerName;
        this.store = store;
        this.machine = new LuaMachine(UUID.nameUUIDFromBytes(("phone:" + playerId).getBytes()).toString());
    }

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
        machine.start(PhoneManager.osCode(), tick);
    }

    /** Chamado todo tick de servidor. Retorna true se um frame deve ser enviado agora. */
    public boolean tick(long t) {
        switch (machine.state()) {
            case NEW -> boot(t);
            case STOPPED -> {
                if (machine.consumeReboot()) machine.reset();
                else if (restartAt < 0) restartAt = t + 40;
            }
            case CRASHED -> { if (restartAt < 0) restartAt = t + 100; }
            default -> { }
        }
        if (restartAt >= 0 && t >= restartAt) { restartAt = -1; machine.reset(); }
        machine.tick(t);
        while (machine.pollOutput() != null) { /* print() do celular e descartado */ }
        return screenOpen && ((screen.isDirty() && t % 2 == 0) || t % 40 == 0);
    }

    public void stop() { machine.stop(); }
}
