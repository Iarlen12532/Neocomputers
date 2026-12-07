package com.neocomputers.phone;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Dados persistentes dos celulares, por nome de jogador: contatos, caixa de mensagens e armazenamento dos apps. */
public final class PhoneStore extends SavedData {
    public static final int MAX_INBOX = 50, MAX_CONTACTS = 64, MAX_KEYS = 64, MAX_VALUE = 16_384;

    private static final class Data {
        final List<String> contacts = new ArrayList<>();
        final List<String[]> inbox = new ArrayList<>(); // {de, texto, tick}
        final Map<String, String> kv = new LinkedHashMap<>();
    }

    private final Map<String, Data> players = new HashMap<>();

    public static PhoneStore get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(new SavedData.Factory<>(PhoneStore::new, PhoneStore::load, null), "neocomputers_phones");
    }

    private Data data(String name) { return players.computeIfAbsent(name.toLowerCase(Locale.ROOT), k -> new Data()); }

    // ---------- contatos ----------
    public synchronized List<String> contacts(String name) { return new ArrayList<>(data(name).contacts); }

    public synchronized boolean addContact(String name, String contact) {
        Data d = data(name);
        contact = contact.trim();
        if (contact.isEmpty() || contact.length() > 16 || d.contacts.size() >= MAX_CONTACTS) return false;
        for (String c : d.contacts) if (c.equalsIgnoreCase(contact)) return false;
        d.contacts.add(contact);
        setDirty();
        return true;
    }

    public synchronized void removeContact(String name, String contact) {
        if (data(name).contacts.removeIf(c -> c.equalsIgnoreCase(contact))) setDirty();
    }

    // ---------- mensagens ----------
    public synchronized List<String[]> inbox(String name) { return new ArrayList<>(data(name).inbox); }

    public synchronized void addMessage(String to, String from, String text, long tick) {
        Data d = data(to);
        d.inbox.add(new String[] {from, text, Long.toString(tick)});
        while (d.inbox.size() > MAX_INBOX) d.inbox.remove(0);
        setDirty();
    }

    public synchronized void clearInbox(String name) { data(name).inbox.clear(); setDirty(); }

    // ---------- armazenamento dos apps ----------
    public synchronized String get(String name, String key) { return data(name).kv.get(key); }

    public synchronized boolean set(String name, String key, String value) {
        Data d = data(name);
        if (key.isEmpty() || key.length() > 64 || value.length() > MAX_VALUE) return false;
        if (!d.kv.containsKey(key) && d.kv.size() >= MAX_KEYS) return false;
        d.kv.put(key, value);
        setDirty();
        return true;
    }

    // ---------- NBT ----------
    @Override
    public synchronized CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        ListTag list = new ListTag();
        for (Map.Entry<String, Data> e : players.entrySet()) {
            CompoundTag p = new CompoundTag();
            p.putString("name", e.getKey());
            ListTag contacts = new ListTag();
            for (String c : e.getValue().contacts) contacts.add(StringTag.valueOf(c));
            p.put("contacts", contacts);
            ListTag inbox = new ListTag();
            for (String[] m : e.getValue().inbox) {
                CompoundTag mt = new CompoundTag();
                mt.putString("from", m[0]);
                mt.putString("text", m[1]);
                mt.putString("t", m[2]);
                inbox.add(mt);
            }
            p.put("inbox", inbox);
            ListTag kv = new ListTag();
            for (Map.Entry<String, String> k : e.getValue().kv.entrySet()) {
                CompoundTag kt = new CompoundTag();
                kt.putString("k", k.getKey());
                kt.putString("v", k.getValue());
                kv.add(kt);
            }
            p.put("kv", kv);
            list.add(p);
        }
        tag.put("players", list);
        return tag;
    }

    public static PhoneStore load(CompoundTag tag, HolderLookup.Provider lookup) {
        PhoneStore s = new PhoneStore();
        ListTag list = tag.getList("players", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag p = list.getCompound(i);
            Data d = s.data(p.getString("name"));
            ListTag contacts = p.getList("contacts", Tag.TAG_STRING);
            for (int j = 0; j < contacts.size(); j++) d.contacts.add(contacts.getString(j));
            ListTag inbox = p.getList("inbox", Tag.TAG_COMPOUND);
            for (int j = 0; j < inbox.size(); j++) {
                CompoundTag m = inbox.getCompound(j);
                d.inbox.add(new String[] {m.getString("from"), m.getString("text"), m.getString("t")});
            }
            ListTag kv = p.getList("kv", Tag.TAG_COMPOUND);
            for (int j = 0; j < kv.size(); j++) {
                CompoundTag k = kv.getCompound(j);
                d.kv.put(k.getString("k"), k.getString("v"));
            }
        }
        return s;
    }
}
