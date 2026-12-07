package com.neocomputers.phone;

import com.neocomputers.network.FrameCodec;
import com.neocomputers.network.FramePayload;
import com.neocomputers.network.InputPayload;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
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

    private static final Map<java.util.UUID, PhoneSession> SESSIONS = new ConcurrentHashMap<>();
    private static final Map<String, PhoneSession> BY_NAME = new ConcurrentHashMap<>();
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

    /** Abre (ou reaproveita) a sessao do jogador e liga a tela. */
    public static void open(ServerPlayer p) {
        server = p.server;
        PhoneSession s = SESSIONS.computeIfAbsent(p.getUUID(), id -> {
            PhoneSession ns = new PhoneSession(id, p.getGameProfile().getName(), PhoneStore.get(p.server));
            BY_NAME.put(ns.playerName.toLowerCase(Locale.ROOT), ns);
            return ns;
        });
        s.screenOpen = true;
        s.touchScreen();
    }

    /** Entrada vinda do cliente: kind 0 = tecla, 1 = toque, 2 = tela fechada. */
    public static void input(ServerPlayer p, InputPayload in) {
        PhoneSession s = SESSIONS.get(p.getUUID());
        if (s == null) return;
        String addr = s.machine.address();
        switch (in.kind()) {
            case 0 -> s.machine.pushSignal("key_down", addr, in.a(), in.b(), s.playerName);
            case 1 -> s.machine.pushSignal("touch", addr, in.a(), in.b(), in.c(), s.playerName);
            case 2 -> s.screenOpen = false;
            default -> { }
        }
    }

    /** Envia uma mensagem; chamado da thread da VM. Retorna false se o texto/destino for invalido. */
    public static boolean deliver(String from, String to, String text) {
        to = to.trim();
        if (to.isEmpty() || to.length() > 16 || text.isBlank()) return false;
        final String target = to;
        PhoneSession ts = BY_NAME.get(target.toLowerCase(Locale.ROOT));
        PhoneStore store = ts != null ? ts.store : globalStore();
        if (store == null) return false;
        long now = server == null ? 0L : server.overworld().getGameTime();
        store.addMessage(target, from, text, now);
        if (ts != null) ts.machine.pushSignal("phone_message", from, text);
        TASKS.add(() -> {
            MinecraftServer srv = server;
            if (srv == null) return;
            ServerPlayer tp = srv.getPlayerList().getPlayerByName(target);
            if (tp != null) tp.displayClientMessage(Component.literal("[Celular] Mensagem de " + from), true);
        });
        return true;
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
        String[] names = t % 20 == 0 ? srv.getPlayerList().getPlayerNamesArray() : null;
        long day = srv.overworld().getDayTime();
        for (PhoneSession s : SESSIONS.values()) {
            ServerPlayer p = srv.getPlayerList().getPlayer(s.playerId);
            if (p == null) { remove(s.playerId); continue; }
            if (names != null) s.online = names;
            s.dayTime = day;
            if (s.tick(t)) {
                sendFrame(p, s);
            }
        }
    }

    private static void sendFrame(ServerPlayer p, PhoneSession s) {
        var snap = s.screen.snapshot();
        s.screen.clearDirty();
        PacketDistributor.sendToPlayer(p, new FramePayload(POS, snap.w(), snap.h(), FrameCodec.compress(snap)));
    }

    public static void remove(java.util.UUID id) {
        PhoneSession s = SESSIONS.remove(id);
        if (s != null) {
            BY_NAME.remove(s.playerName.toLowerCase(Locale.ROOT), s);
            s.stop();
        }
    }

    public static void stopAll() {
        for (PhoneSession s : SESSIONS.values()) s.stop();
        SESSIONS.clear();
        BY_NAME.clear();
        TASKS.clear();
        server = null;
    }

    private PhoneManager() {}
}
