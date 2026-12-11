package com.neocomputers.storage;

import com.neocomputers.vm.Component;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaString;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;

/**
 * Sistema de arquivos de um disco (HD/SSD) ou do /tmp. API igual ao componente "filesystem" do OpenComputers:
 * open/read/write/seek/close, list, exists, isDirectory, size, lastModified, makeDirectory, remove, rename,
 * spaceTotal, spaceUsed, getLabel, setLabel, isReadOnly. Tudo preso dentro da pasta do disco.
 */
public final class DiskVolume implements Component {
    private static final int MAX_HANDLES = 16, MAX_READ = 65_536, MAX_PATH = 240;
    private static final String LABEL_FILE = ".nc_label";

    private static final class Handle {
        final FileChannel ch;
        final boolean writable;
        Handle(FileChannel ch, boolean writable) { this.ch = ch; this.writable = writable; }
    }

    private final String address;
    private final Path root;
    private final long capacity;
    private final String defaultLabel;
    private final Map<Integer, Handle> handles = new HashMap<>();
    private int nextHandle = 1;
    private long usedCache = -1;
    private long usedStamp;

    public DiskVolume(String address, Path root, long capacity, String defaultLabel) {
        this.address = address;
        this.root = root.toAbsolutePath().normalize();
        this.capacity = capacity;
        this.defaultLabel = defaultLabel;
    }

    /** /tmp da maquina: pasta limpa a cada boot. */
    public static DiskVolume tmp(String machineAddress, Path dir, long capacity) {
        wipe(dir);
        return new DiskVolume(UUID.nameUUIDFromBytes((machineAddress + ":tmpfs").getBytes(StandardCharsets.UTF_8)).toString(),
                dir, capacity, "tmpfs");
    }

    public static String tmpAddress(String machineAddress) {
        return UUID.nameUUIDFromBytes((machineAddress + ":tmpfs").getBytes(StandardCharsets.UTF_8)).toString();
    }

    private static void wipe(Path dir) {
        try (Stream<Path> s = Files.walk(dir)) {
            s.sorted(Comparator.reverseOrder()).filter(p -> !p.equals(dir)).forEach(p -> {
                try { Files.deleteIfExists(p); } catch (IOException ignored) { }
            });
        } catch (IOException ignored) { }
    }

    @Override public String type() { return "filesystem"; }
    @Override public String address() { return address; }
    @Override public Set<String> methods() {
        return Set.of("getLabel", "setLabel", "isReadOnly", "spaceTotal", "spaceUsed", "exists", "isDirectory", "size",
                "lastModified", "list", "makeDirectory", "remove", "rename", "open", "read", "write", "seek", "close");
    }

    @Override
    public void onStop() {
        for (Handle h : handles.values()) { try { h.ch.close(); } catch (IOException ignored) { } }
        handles.clear();
    }

    // ---------- caminhos ----------
    private Path resolve(String raw) {
        if (raw == null || raw.length() > MAX_PATH || raw.indexOf('\0') >= 0 || raw.indexOf('\\') >= 0) throw new LuaError("invalid path");
        List<String> parts = new ArrayList<>();
        for (String s : raw.split("/")) {
            if (s.isEmpty() || s.equals(".")) continue;
            if (s.equals("..")) { if (!parts.isEmpty()) parts.remove(parts.size() - 1); continue; }   // nunca sai da raiz
            parts.add(s);
        }
        Path p = root;
        for (String s : parts) p = p.resolve(s);
        p = p.normalize();
        if (!p.startsWith(root)) throw new LuaError("invalid path");
        if (parts.size() == 1 && parts.get(0).equals(LABEL_FILE)) throw new LuaError("invalid path");
        return p;
    }

    private long used() {
        long now = System.nanoTime();
        if (usedCache >= 0 && now - usedStamp < 2_000_000_000L) return usedCache;
        long sum = 0;
        try (Stream<Path> s = Files.walk(root)) {
            sum = s.filter(Files::isRegularFile).filter(p -> !p.getFileName().toString().equals(LABEL_FILE))
                    .mapToLong(p -> { try { return Files.size(p); } catch (IOException e) { return 0; } }).sum();
        } catch (IOException ignored) { }
        usedCache = sum; usedStamp = now;
        return sum;
    }

    private static LuaValue bool(boolean b) { return LuaValue.valueOf(b); }

    private static byte[] bytes(LuaString s) {
        byte[] b = new byte[s.length()];
        s.copyInto(0, b, 0, b.length);
        return b;
    }

    // ---------- chamadas ----------
    @Override
    public Varargs invoke(String m, Varargs a) {
        try {
            switch (m) {
                case "getLabel": {
                    Path f = root.resolve(LABEL_FILE);
                    if (Files.isRegularFile(f)) return LuaValue.valueOf(Files.readString(f, StandardCharsets.UTF_8));
                    return LuaValue.valueOf(defaultLabel);
                }
                case "setLabel": {
                    String l = a.checkjstring(1);
                    if (l.length() > 16) l = l.substring(0, 16);
                    Files.writeString(root.resolve(LABEL_FILE), l, StandardCharsets.UTF_8);
                    return LuaValue.valueOf(l);
                }
                case "isReadOnly": return bool(false);
                case "spaceTotal": return LuaValue.valueOf((double) capacity);
                case "spaceUsed": return LuaValue.valueOf((double) used());
                case "exists": return bool(Files.exists(resolve(a.checkjstring(1))));
                case "isDirectory": return bool(Files.isDirectory(resolve(a.checkjstring(1))));
                case "size": {
                    Path p = resolve(a.checkjstring(1));
                    return LuaValue.valueOf(Files.isRegularFile(p) ? (double) Files.size(p) : 0.0);
                }
                case "lastModified": {
                    Path p = resolve(a.checkjstring(1));
                    return LuaValue.valueOf(Files.exists(p) ? (double) Files.getLastModifiedTime(p).toMillis() : 0.0);
                }
                case "list": return list(resolve(a.checkjstring(1)));
                case "makeDirectory": {
                    Path p = resolve(a.checkjstring(1));
                    if (Files.exists(p)) return bool(false);
                    Files.createDirectories(p);
                    return bool(true);
                }
                case "remove": return bool(remove(resolve(a.checkjstring(1))));
                case "rename": {
                    Path from = resolve(a.checkjstring(1)), to = resolve(a.checkjstring(2));
                    if (!Files.exists(from) || Files.exists(to) || from.equals(root)) return bool(false);
                    Files.createDirectories(to.getParent());
                    Files.move(from, to);
                    return bool(true);
                }
                case "open": return open(a);
                case "read": return read(a);
                case "write": return write(a);
                case "seek": return seek(a);
                case "close": {
                    Handle h = handles.remove(a.checkint(1));
                    if (h == null) throw new LuaError("bad file descriptor");
                    h.ch.close();
                    return LuaValue.NONE;
                }
                default: throw new LuaError("no such method: " + m);
            }
        } catch (IOException e) {
            throw new LuaError(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    private Varargs list(Path dir) throws IOException {
        if (!Files.isDirectory(dir)) return LuaValue.varargsOf(LuaValue.NIL, LuaValue.valueOf("not a directory"));
        List<String> names = new ArrayList<>();
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir)) {
            for (Path p : ds) {
                String n = p.getFileName().toString();
                if (n.equals(LABEL_FILE)) continue;
                names.add(Files.isDirectory(p) ? n + "/" : n);
            }
        }
        names.sort(String::compareTo);
        LuaTable t = new LuaTable();
        for (int i = 0; i < names.size(); i++) t.set(i + 1, LuaValue.valueOf(names.get(i)));
        return t;
    }

    private boolean remove(Path p) throws IOException {
        if (!Files.exists(p) || p.equals(root)) return false;
        if (Files.isDirectory(p)) {
            try (Stream<Path> s = Files.walk(p)) {
                for (Path x : (Iterable<Path>) s.sorted(Comparator.reverseOrder())::iterator) Files.deleteIfExists(x);
            }
        } else {
            Files.deleteIfExists(p);
        }
        usedCache = -1;
        return true;
    }

    private Varargs open(Varargs a) throws IOException {
        Path p = resolve(a.checkjstring(1));
        String mode = a.optjstring(2, "r");
        boolean w = mode.startsWith("w"), ap = mode.startsWith("a");
        if (!w && !ap && !mode.startsWith("r")) throw new LuaError("unsupported mode");
        if (handles.size() >= MAX_HANDLES) throw new LuaError("too many open handles");
        FileChannel ch;
        if (!w && !ap) {
            if (!Files.isRegularFile(p)) return LuaValue.varargsOf(LuaValue.NIL, LuaValue.valueOf(p.equals(root) || Files.isDirectory(p) ? "is a directory" : "file not found"));
            ch = FileChannel.open(p, StandardOpenOption.READ);
        } else {
            if (Files.isDirectory(p)) return LuaValue.varargsOf(LuaValue.NIL, LuaValue.valueOf("is a directory"));
            Path parent = p.getParent();
            if (parent == null || !Files.isDirectory(parent)) return LuaValue.varargsOf(LuaValue.NIL, LuaValue.valueOf("file not found"));
            usedCache = -1;
            ch = w ? FileChannel.open(p, StandardOpenOption.WRITE, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)
                    : FileChannel.open(p, StandardOpenOption.WRITE, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        }
        int id = nextHandle++;
        handles.put(id, new Handle(ch, w || ap));
        return LuaValue.valueOf(id);
    }

    private Handle handle(Varargs a) {
        Handle h = handles.get(a.checkint(1));
        if (h == null) throw new LuaError("bad file descriptor");
        return h;
    }

    private Varargs read(Varargs a) throws IOException {
        Handle h = handle(a);
        double want = a.optdouble(2, MAX_READ);
        int n = (int) Math.max(0, Math.min(want, MAX_READ));
        if (n == 0) return LuaValue.valueOf("");
        ByteBuffer buf = ByteBuffer.allocate(n);
        int total = 0;
        while (total < n) {
            int r = h.ch.read(buf);
            if (r < 0) break;
            total += r;
            if (r == 0) break;
        }
        if (total == 0) return LuaValue.NIL;          // fim do arquivo
        return LuaString.valueOf(buf.array(), 0, total);
    }

    private Varargs write(Varargs a) throws IOException {
        Handle h = handle(a);
        if (!h.writable) return LuaValue.varargsOf(LuaValue.NIL, LuaValue.valueOf("bad file descriptor"));
        byte[] data = bytes(a.checkstring(2));
        long growth = Math.max(0, h.ch.position() + data.length - h.ch.size());
        if (used() + growth > capacity) throw new LuaError("not enough space");
        h.ch.write(ByteBuffer.wrap(data));
        usedCache = used() + growth;
        usedStamp = System.nanoTime();
        return bool(true);
    }

    private Varargs seek(Varargs a) throws IOException {
        Handle h = handle(a);
        String whence = a.checkjstring(2);
        long off = (long) a.optdouble(3, 0);
        long pos = switch (whence) {
            case "set" -> off;
            case "cur" -> h.ch.position() + off;
            case "end" -> h.ch.size() + off;
            default -> throw new LuaError("invalid mode");
        };
        if (pos < 0) return LuaValue.varargsOf(LuaValue.NIL, LuaValue.valueOf("invalid offset"));
        h.ch.position(pos);
        return LuaValue.valueOf((double) pos);
    }
}
