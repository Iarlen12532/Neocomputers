package com.neocomputers.storage;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/** Onde ficam os arquivos dos discos: pasta real dentro do mundo (world/neocomputers/disks/UUID). */
public final class DiskStore {
    private static final Pattern ID = Pattern.compile("[0-9a-fA-F\\-]{36}");

    public static boolean validId(String id) { return id != null && ID.matcher(id).matches(); }

    private static Path base(MinecraftServer s) {
        return s.getWorldPath(LevelResource.ROOT).resolve("neocomputers");
    }

    /** Pasta de um disco (cria se nao existir). */
    public static Path disk(MinecraftServer s, String id) {
        if (!validId(id)) throw new IllegalArgumentException("id de disco invalido");
        return ensure(base(s).resolve("disks").resolve(id));
    }

    /** Pasta do /tmp de uma maquina (apagada a cada boot). */
    public static Path tmp(MinecraftServer s, String machineAddress) {
        if (!validId(machineAddress)) throw new IllegalArgumentException("endereco invalido");
        return ensure(base(s).resolve("tmp").resolve(machineAddress));
    }

    private static Path ensure(Path p) {
        try { Files.createDirectories(p); } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        return p;
    }

    private DiskStore() {}
}
