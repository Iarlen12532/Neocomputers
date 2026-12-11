package com.neocomputers.phone;

import com.neocomputers.network.FrameCodec;
import com.neocomputers.network.FramePayload;
import com.neocomputers.network.InputPayload;
import com.neocomputers.network.PhonePreviewPayload;
import com.neocomputers.network.PhotoPayload;
import com.neocomputers.network.PhotoRequestPayload;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Sessoes dos celulares (uma por jogador). Tudo aqui e chamado no servidor; deliver() tambem da thread da VM. */
public final class PhoneManager {
    /** Chave "fake" usada nos payloads de frame/entrada do celular (abaixo do mundo, cabe no BlockPos). */
    public static final BlockPos POS = new BlockPos(0, -2000, 0);
    public static final String NET = "neocomputers:phones";

    private static final Map<String, PhoneSession> SESSIONS = new ConcurrentHashMap<>();
    private static final Map<java.util.UUID, String> ACTIVE = new ConcurrentHashMap<>();
    private static final ConcurrentLinkedQueue<Runnable> TASKS = new ConcurrentLinkedQueue<>();
    private static volatile MinecraftServer server;
    private static String os;

    /** Codigo Lua do sistema do celular (resource /phone/neoos.lua). */
    public static synchronized String osCode() {
        if (os == null) {
            try (InputStream in = PhoneManager.class.getResourceAsStream("/phone/neoos.lua")) {
                os = in == null ? "print('neoos.lua nao encontrado')" : new String(in.readAllBytes(), StandardCharsets.UTF_8);
            } catch (IOException e) {
                os = "print('erro ao ler neoos.lua')";
            }
        }
        return os;
    }

    /** Abre (ou reaproveita) a sessao do celular de ID dado e liga a tela. */
    public static void open(ServerPlayer p, String id, boolean sim) {
        server = p.server;
        PhoneStore store = PhoneStore.get(p.server);
        store.ensure(id);
        PhoneSession s = SESSIONS.computeIfAbsent(id, k -> new PhoneSession(k, store));
        s.playerId = p.getUUID();
        s.playerName = p.getGameProfile().getName();
        s.sim = sim;
        ACTIVE.put(p.getUUID(), id);
        updateSignals(p, s, true);
        s.unlocked = !store.hasPin(id);
        s.screenOpen = true;
        s.machine.pushSignal("phone_wake");
        s.touchScreen();
    }

    /** Atualiza o chip SIM de uma sessao ja ligada (jogador acabou de inserir o chip). */
    public static void setSim(String id, boolean sim) {
        PhoneSession s = SESSIONS.get(id);
        if (s != null) { s.sim = sim; s.machine.pushSignal("phone_signal"); }
    }

    /** Reinicia o celular (apos trocar de sistema). */
    public static void reboot(String id) {
        PhoneSession s = SESSIONS.get(id);
        if (s != null) s.rebootRequested = true;
    }

    /** Entrada vinda do cliente: kind 0 = tecla, 1 = toque, 2 = tela fechada. */
    public static void input(ServerPlayer p, InputPayload in) {
        String id = ACTIVE.get(p.getUUID());
        PhoneSession s = id == null ? null : SESSIONS.get(id);
        if (s == null) return;
        String addr = s.machine.address();
        switch (in.kind()) {
            case 0 -> s.machine.pushSignal("key_down", addr, in.a(), in.b(), s.playerName);
            case 1 -> s.machine.pushSignal("touch", addr, in.a(), in.b(), in.c(), s.playerName);
            case 2 -> s.screenOpen = false;
            default -> { }
        }
    }

    /** Foto recebida do cliente (camera do celular): guarda na galeria e avisa o sistema. */
    public static void onPhoto(ServerPlayer p, byte[] z) {
        String id = ACTIVE.get(p.getUUID());
        PhoneSession s = id == null ? null : SESSIONS.get(id);
        if (s == null) return;
        byte[] raw = FrameCodec.decompress(z, PhotoPayload.W, PhotoPayload.H);
        if (raw == null) return;
        s.store.addPhoto(id, z);
        s.screenOpen = true;                    // o cliente reabre a tela do celular logo apos enviar
        s.machine.pushSignal("phone_photo", s.store.photoCount(id));
    }

    /** Envia uma mensagem de um celular para o ID de outro; chamado da thread da VM. */
    public static boolean deliver(String fromId, String toId, String text) {
        if (!PhoneStore.validId(toId) || text.isBlank()) return false;
        PhoneStore store = globalStore();
        if (store == null) return false;
        long now = server == null ? 0L : server.overworld().getDayTime();
        if (!store.queueMessage(toId, fromId, text, now)) return false;
        PhoneSession ts = SESSIONS.get(toId);
        if (ts != null) TASKS.add(() -> flush(ts));
        return true;
    }

    /** Entrega mensagens pendentes se o destinatario tem internet. Thread principal. */
    private static void flush(PhoneSession s) {
        if (!s.internet() || !s.store.hasPending(s.id)) return;
        List<String[]> list = s.store.deliverPending(s.id);
        MinecraftServer srv = server;
        ServerPlayer owner = srv == null || s.playerId == null ? null : srv.getPlayerList().getPlayer(s.playerId);
        for (String[] m : list) {
            s.machine.pushSignal("phone_message", m[0], m[1]);
            if (owner != null) owner.displayClientMessage(Component.literal("[Celular] Mensagem de " + m[0]), true);
        }
    }

    private static void updateSignals(ServerPlayer p, PhoneSession s, boolean force) {
        var lv = p.serverLevel();
        var at = p.position();
        int cell = SignalRegistry.cell(lv, at), wifi = SignalRegistry.wifi(lv, at);
        boolean changed = cell != s.cell || wifi != s.wifi;
        s.cell = cell;
        s.wifi = wifi;
        s.px = at.x; s.py = at.y; s.pz = at.z;
        s.yaw = p.getYRot();
        s.dimension = lv.dimension().location().toString();
        s.weather = lv.isThundering() ? 2 : lv.isRaining() ? 1 : 0;
        if (changed && !force) s.machine.pushSignal("phone_signal");
    }

    private static PhoneStore globalStore() {
        MinecraftServer srv = server;
        return srv == null ? null : PhoneStore.get(srv);
    }

    public static void tick(MinecraftServer srv) {
        server = srv;
        Runnable r;
        while ((r = TASKS.poll()) != null) r.run();
        if (SESSIONS.isEmpty()) return;
        long t = srv.overworld().getGameTime();
        long day = srv.overworld().getDayTime();
        for (PhoneSession s : SESSIONS.values()) {
            ServerPlayer p = s.playerId == null ? null : srv.getPlayerList().getPlayer(s.playerId);
            if (p == null) { remove(s.playerId); continue; }
            s.dayTime = day;
            if (t % 20 == 0) { updateSignals(p, s, false); flush(s); }
            String note = s.notice;
            if (note != null) { s.notice = null; p.displayClientMessage(Component.literal("[Celular] " + note), false); }
            if (s.screenOpen && (s.previewDirty || (t % 20 == 0 && s.preview != null))) {
                s.previewDirty = false;
                int[] pv = s.preview;
                PacketDistributor.sendToPlayer(p, pv == null ? new PhonePreviewPayload(false, 0, 0, 0, 0, false)
                        : new PhonePreviewPayload(true, pv[0], pv[1], pv[2], pv[3], pv[4] == 1));
            }
            int pr = s.photoRequest;
            if (pr != 0) {
                s.photoRequest = 0;
                if (s.screenOpen) PacketDistributor.sendToPlayer(p, new PhotoRequestPayload(pr == 2));
            }
            if (s.tick(t)) sendFrame(p, s);
        }
    }

    private static void sendFrame(ServerPlayer p, PhoneSession s) {
        var snap = s.screen.snapshot();
        s.screen.clearDirty();
        PacketDistributor.sendToPlayer(p, new FramePayload(POS, snap.w(), snap.h(), FrameCodec.compress(snap)));
    }

    public static void remove(java.util.UUID id) {
        if (id == null) return;
        ACTIVE.remove(id);
        SESSIONS.values().removeIf(s -> {
            if (id.equals(s.playerId)) { s.stop(); return true; }
            return false;
        });
    }

    public static void stopAll() {
        for (PhoneSession s : SESSIONS.values()) s.stop();
        SESSIONS.clear();
        ACTIVE.clear();
        TASKS.clear();
        server = null;
    }

    private PhoneManager() {}
}
