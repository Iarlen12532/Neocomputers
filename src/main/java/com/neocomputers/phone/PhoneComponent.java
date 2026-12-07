package com.neocomputers.phone;

import com.neocomputers.vm.Component;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;

/** phone: contatos, mensagens entre jogadores, armazenamento dos apps, relogio. Chamado na thread da VM. */
public final class PhoneComponent implements Component {
    private final PhoneSession s;
    private final String address;

    public PhoneComponent(PhoneSession session) {
        this.s = session;
        this.address = UUID.nameUUIDFromBytes((session.machine.address() + ":phone").getBytes()).toString();
    }

    @Override public String type() { return "phone"; }
    @Override public String address() { return address; }
    @Override public Set<String> methods() {
        return Set.of("owner", "players", "send", "inbox", "clearInbox", "contacts", "addContact", "removeContact",
                "get", "set", "time");
    }

    private static LuaTable names(List<String> list) {
        LuaTable t = new LuaTable();
        for (int i = 0; i < list.size(); i++) t.set(i + 1, LuaValue.valueOf(list.get(i)));
        return t;
    }

    @Override
    public Varargs invoke(String m, Varargs a) {
        switch (m) {
            case "owner": return LuaValue.valueOf(s.playerName);
            case "time": return LuaValue.valueOf((double) s.dayTime);
            case "players": return names(List.of(s.online));
            case "send": {
                String text = a.checkjstring(2);
                if (text.length() > 200) text = text.substring(0, 200);
                return LuaValue.valueOf(PhoneManager.deliver(s.playerName, a.checkjstring(1), text));
            }
            case "inbox": {
                LuaTable out = new LuaTable();
                int i = 1;
                for (String[] msg : s.store.inbox(s.playerName)) {
                    LuaTable e = new LuaTable();
                    e.set("from", msg[0]);
                    e.set("text", msg[1]);
                    e.set("t", msg[2]);
                    out.set(i++, e);
                }
                return out;
            }
            case "clearInbox": s.store.clearInbox(s.playerName); return LuaValue.NONE;
            case "contacts": return names(s.store.contacts(s.playerName));
            case "addContact": return LuaValue.valueOf(s.store.addContact(s.playerName, a.checkjstring(1)));
            case "removeContact": s.store.removeContact(s.playerName, a.checkjstring(1)); return LuaValue.NONE;
            case "get": {
                String v = s.store.get(s.playerName, a.checkjstring(1));
                return v == null ? LuaValue.NIL : LuaValue.valueOf(v);
            }
            case "set": return LuaValue.valueOf(s.store.set(s.playerName, a.checkjstring(1), a.checkjstring(2)));
            default: throw new LuaError("no such method: " + m);
        }
    }
}
