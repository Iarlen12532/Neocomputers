package com.neocomputers.phone;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Dados persistentes dos celulares, por ID do celular (7 digitos): contatos (nome + ID), caixa de entrada, mensagens
 * pendentes (aguardando sinal do destinatario), armazenamento dos apps, apps instalados, senha e sistema proprio.
 */
public final class PhoneStore extends SavedData {
    public static final int MAX_INBOX = 60, MAX_CONTACTS = 64, MAX_KEYS = 64, MAX_VALUE = 16_384,
            MAX_PENDING = 100, MAX_APPS = 16, MAX_APP_CODE = 32_768, MAX_OS_CODE = 65_536, MAX_PHOTOS = 8;

    private static final class Data {
        final List<String[]> contacts = new ArrayList<>();   // {nome, id}
        final List<String[]> inbox = new ArrayList<>();      // {deId, texto, tick}
        final List<String[]> pending = new ArrayList<>();    // idem, ainda nao entregues
        final Map<String, String> kv = new LinkedHashMap<>();
        final Map<String, String> apps = new LinkedHashMap<>();
        String pin = "";        // hash; vazio = sem senha
        String os = "";         // codigo do sistema proprio; vazio = NeoOS
        final List<byte[]> photos = new ArrayList<>();       // fotos (RGB 60x108 comprimido com zlib), mais nova no fim
    }

    private final Map<String, Data> phones = new HashMap<>();

    public static PhoneStore get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(new SavedData.Factory<>(PhoneStore::new, PhoneStore::load, null), "neocomputers_phones2");
    }

    // ---------- identidade ----------
    public synchronized String allocateId() {
        String id;
        do { id = Integer.toString(1_000_000 + ThreadLocalRandom.current().nextInt(9_000_000)); } while (phones.containsKey(id));
        phones.put(id, new Data());
        setDirty();
        return id;
    }

    public synchronized boolean exists(String id) { return phones.containsKey(id); }

    /** Garante que um ID vindo de um item exista no registro (itens copiados, mundos antigos). */
    public synchronized void ensure(String id) { if (phones.putIfAbsent(id, new Data()) == null) setDirty(); }

    private Data d(String id) { return phones.computeIfAbsent(id, k -> new Data()); }

    // ---------- senha ----------
    private static String hash(String id, String pin) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest((id + ":nc:" + pin).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : h) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            return pin;
        }
    }

    public synchronized boolean hasPin(String id) { return !d(id).pin.isEmpty(); }

    public synchronized boolean checkPin(String id, String pin) {
        Data x = d(id);
        return x.pin.isEmpty() || x.pin.equals(hash(id, pin));
    }

    /** pin vazio remove a senha. Senha: 4 a 12 caracteres. */
    public synchronized boolean setPin(String id, String pin) {
        if (!pin.isEmpty() && (pin.length() < 4 || pin.length() > 12)) return false;
        d(id).pin = pin.isEmpty() ? "" : hash(id, pin);
        setDirty();
        return true;
    }

    // ---------- contatos ----------
    public synchronized List<String[]> contacts(String id) { return new ArrayList<>(d(id).contacts); }

    public synchronized boolean addContact(String id, String name, String contactId) {
        Data x = d(id);
        name = name.trim();
        if (name.isEmpty() || name.length() > 16 || !validId(contactId) || x.contacts.size() >= MAX_CONTACTS) return false;
        for (String[] c : x.contacts) if (c[1].equals(contactId)) { c[0] = name; setDirty(); return true; }
        x.contacts.add(new String[] {name, contactId});
        setDirty();
        return true;
    }

    public synchronized void removeContact(String id, String contactId) {
        if (d(id).contacts.removeIf(c -> c[1].equals(contactId))) setDirty();
    }

    public static boolean validId(String s) { return s != null && s.matches("[0-9]{7}"); }

    // ---------- mensagens ----------
    public synchronized List<String[]> inbox(String id) { return new ArrayList<>(d(id).inbox); }

    public synchronized void clearInbox(String id) { d(id).inbox.clear(); setDirty(); }

    /** Coloca na fila do destinatario; so chega na caixa de entrada quando ele tiver sinal. */
    public synchronized boolean queueMessage(String to, String from, String text, long tick) {
        if (!phones.containsKey(to)) return false;
        Data x = d(to);
        x.pending.add(new String[] {from, text, Long.toString(tick)});
        while (x.pending.size() > MAX_PENDING) x.pending.remove(0);
        setDirty();
        return true;
    }

    public synchronized boolean hasPending(String id) { return !d(id).pending.isEmpty(); }

    /** Move pendentes para a caixa de entrada; devolve o que foi entregue. */
    public synchronized List<String[]> deliverPending(String id) {
        Data x = d(id);
        if (x.pending.isEmpty()) return List.of();
        List<String[]> out = new ArrayList<>(x.pending);
        x.inbox.addAll(out);
        x.pending.clear();
        while (x.inbox.size() > MAX_INBOX) x.inbox.remove(0);
        setDirty();
        return out;
    }

    // ---------- armazenamento dos apps ----------
    public synchronized String get(String id, String key) { return d(id).kv.get(key); }

    public synchronized boolean set(String id, String key, String value) {
        Data x = d(id);
        if (key.isEmpty() || key.length() > 64 || value.length() > MAX_VALUE) return false;
        if (!x.kv.containsKey(key) && x.kv.size() >= MAX_KEYS) return false;
        x.kv.put(key, value);
        setDirty();
        return true;
    }

    // ---------- apps e sistema proprio ----------
    public synchronized List<String> apps(String id) { return new ArrayList<>(d(id).apps.keySet()); }

    public synchronized String appCode(String id, String name) { return d(id).apps.get(name); }

    public synchronized boolean installApp(String id, String name, String code) {
        Data x = d(id);
        if (!name.matches("[A-Za-z0-9 ]{1,16}") || code.isEmpty() || code.length() > MAX_APP_CODE) return false;
        if (!x.apps.containsKey(name) && x.apps.size() >= MAX_APPS) return false;
        x.apps.put(name, code);
        setDirty();
        return true;
    }

    public synchronized void uninstallApp(String id, String name) { if (d(id).apps.remove(name) != null) setDirty(); }

    public synchronized String os(String id) { return d(id).os; }

    public synchronized boolean setOs(String id, String code) {
        if (code == null) code = "";
        if (code.length() > MAX_OS_CODE) return false;
        d(id).os = code;
        setDirty();
        return true;
    }

    // ---------- fotos ----------
    public synchronized int photoCount(String id) { return d(id).photos.size(); }

    /** Foto i (1-based) comprimida, ou null. */
    public synchronized byte[] photo(String id, int i) {
        List<byte[]> l = d(id).photos;
        return i >= 1 && i <= l.size() ? l.get(i - 1) : null;
    }

    public synchronized void addPhoto(String id, byte[] z) {
        List<byte[]> l = d(id).photos;
        l.add(z);
        while (l.size() > MAX_PHOTOS) l.remove(0);
        setDirty();
    }

    public synchronized void removePhoto(String id, int i) {
        List<byte[]> l = d(id).photos;
        if (i >= 1 && i <= l.size()) { l.remove(i - 1); setDirty(); }
    }

    // ---------- NBT ----------
    private static ListTag pairs(List<String[]> l, String a, String b, String c) {
        ListTag out = new ListTag();
        for (String[] m : l) {
            CompoundTag t = new CompoundTag();
            t.putString(a, m[0]);
            t.putString(b, m[1]);
            if (c != null) t.putString(c, m[2]);
            out.add(t);
        }
        return out;
    }

    private static void readPairs(ListTag l, List<String[]> into, String a, String b, String c) {
        for (int i = 0; i < l.size(); i++) {
            CompoundTag t = l.getCompound(i);
            into.add(c == null ? new String[] {t.getString(a), t.getString(b)} : new String[] {t.getString(a), t.getString(b), t.getString(c)});
        }
    }

    private static ListTag map(Map<String, String> m) {
        ListTag out = new ListTag();
        for (Map.Entry<String, String> e : m.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putString("k", e.getKey());
            t.putString("v", e.getValue());
            out.add(t);
        }
        return out;
    }

    private static void readMap(ListTag l, Map<String, String> into) {
        for (int i = 0; i < l.size(); i++) into.put(l.getCompound(i).getString("k"), l.getCompound(i).getString("v"));
    }

    @Override
    public synchronized CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        ListTag list = new ListTag();
        for (Map.Entry<String, Data> e : phones.entrySet()) {
            CompoundTag p = new CompoundTag();
            Data x = e.getValue();
            p.putString("id", e.getKey());
            p.put("contacts", pairs(x.contacts, "n", "id", null));
            p.put("inbox", pairs(x.inbox, "from", "text", "t"));
            p.put("pending", pairs(x.pending, "from", "text", "t"));
            p.put("kv", map(x.kv));
            p.put("apps", map(x.apps));
            p.putString("pin", x.pin);
            p.putString("os", x.os);
            ListTag ph = new ListTag();
            for (byte[] z : x.photos) { CompoundTag t = new CompoundTag(); t.putByteArray("d", z); ph.add(t); }
            p.put("photos", ph);
            list.add(p);
        }
        tag.put("phones", list);
        return tag;
    }

    public static PhoneStore load(CompoundTag tag, HolderLookup.Provider lookup) {
        PhoneStore s = new PhoneStore();
        ListTag list = tag.getList("phones", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag p = list.getCompound(i);
            Data x = s.d(p.getString("id"));
            readPairs(p.getList("contacts", Tag.TAG_COMPOUND), x.contacts, "n", "id", null);
            readPairs(p.getList("inbox", Tag.TAG_COMPOUND), x.inbox, "from", "text", "t");
            readPairs(p.getList("pending", Tag.TAG_COMPOUND), x.pending, "from", "text", "t");
            readMap(p.getList("kv", Tag.TAG_COMPOUND), x.kv);
            readMap(p.getList("apps", Tag.TAG_COMPOUND), x.apps);
            x.pin = p.getString("pin");
            x.os = p.getString("os");
            ListTag ph = p.getList("photos", Tag.TAG_COMPOUND);
            for (int k = 0; k < ph.size(); k++) x.photos.add(ph.getCompound(k).getByteArray("d"));
        }
        return s;
    }
}
