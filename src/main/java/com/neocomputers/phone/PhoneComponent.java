package com.neocomputers.phone;

import com.neocomputers.network.FrameCodec;
import com.neocomputers.network.PhotoPayload;
import com.neocomputers.vm.Component;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaString;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;

/**
 * phone: identidade (ID), chip/sinal/Wi-Fi, bloqueio por senha, contatos, mensagens por ID, armazenamento, apps e
 * sistema proprio. Chamado na thread da VM. Com a tela bloqueada so as chamadas de "livre" funcionam.
 */
public final class PhoneComponent implements Component {
    private static final Set<String> OPEN = Set.of("id", "sim", "signal", "internet", "time", "hasPin", "checkPin", "locked", "osInfo");

    private final PhoneSession s;
    private final String address;

    public PhoneComponent(PhoneSession session) {
        this.s = session;
        this.address = UUID.nameUUIDFromBytes((session.machine.address() + ":phone").getBytes()).toString();
    }

    @Override public String type() { return "phone"; }
    @Override public String address() { return address; }
    @Override public Set<String> methods() {
        return Set.of("id", "owner", "sim", "signal", "internet", "time", "weather", "pos",
                "hasPin", "checkPin", "setPin", "lock", "locked",
                "send", "inbox", "clearInbox", "contacts", "addContact", "removeContact",
                "get", "set", "apps", "appCode", "install", "uninstall", "installOS", "resetOS", "osInfo",
                "takePhoto", "photoCount", "photo", "deletePhoto", "preview");
    }

    private static LuaTable list(List<String> l) {
        LuaTable t = new LuaTable();
        for (int i = 0; i < l.size(); i++) t.set(i + 1, LuaValue.valueOf(l.get(i)));
        return t;
    }

    private static LuaValue bool(boolean b) { return LuaValue.valueOf(b); }

    @Override
    public Varargs invoke(String m, Varargs a) {
        if (!s.unlocked && !OPEN.contains(m) && !(m.equals("get") && "wall".equals(a.optjstring(1, ""))) && !m.equals("preview")) {
            throw new LuaError("celular bloqueado");   // o papel de parede e a unica chave lida na tela de bloqueio
        }
        String id = s.id;
        switch (m) {
            case "id": return LuaValue.valueOf(id);
            case "owner": return LuaValue.valueOf(s.playerName);
            case "sim": return bool(s.sim);
            case "signal": return LuaValue.varargsOf(LuaValue.valueOf(s.sim ? s.cell : 0), LuaValue.valueOf(s.wifi));
            case "internet": return bool(s.internet());
            case "time": return LuaValue.valueOf((double) s.dayTime);
            case "weather": return LuaValue.valueOf(s.weather);
            case "pos": return LuaValue.varargsOf(new LuaValue[] {LuaValue.valueOf(s.px), LuaValue.valueOf(s.py),
                    LuaValue.valueOf(s.pz), LuaValue.valueOf((double) s.yaw), LuaValue.valueOf(s.dimension)});
            case "locked": return bool(!s.unlocked);
            case "hasPin": return bool(s.store.hasPin(id));
            case "checkPin": {
                boolean ok = s.store.checkPin(id, a.checkjstring(1));
                if (ok) s.unlocked = true;
                return bool(ok);
            }
            case "lock": s.unlocked = !s.store.hasPin(id); return LuaValue.NONE;
            case "setPin": {
                if (!s.store.checkPin(id, a.checkjstring(1))) return bool(false);
                return bool(s.store.setPin(id, a.checkjstring(2)));
            }
            case "send": {
                if (!s.internet()) return LuaValue.varargsOf(bool(false), LuaValue.valueOf("sem internet"));
                String text = a.checkjstring(2);
                if (text.length() > 200) text = text.substring(0, 200);
                boolean ok = PhoneManager.deliver(id, a.checkjstring(1).trim(), text);
                return ok ? bool(true) : LuaValue.varargsOf(bool(false), LuaValue.valueOf("ID invalido"));
            }
            case "inbox": {
                LuaTable out = new LuaTable();
                int i = 1;
                for (String[] msg : s.store.inbox(id)) {
                    LuaTable e = new LuaTable();
                    e.set("from", msg[0]);
                    e.set("text", msg[1]);
                    e.set("t", msg[2]);
                    out.set(i++, e);
                }
                return out;
            }
            case "clearInbox": s.store.clearInbox(id); return LuaValue.NONE;
            case "contacts": {
                LuaTable out = new LuaTable();
                int i = 1;
                for (String[] c : s.store.contacts(id)) {
                    LuaTable e = new LuaTable();
                    e.set("name", c[0]);
                    e.set("id", c[1]);
                    out.set(i++, e);
                }
                return out;
            }
            case "addContact": return bool(s.store.addContact(id, a.checkjstring(1), a.checkjstring(2).trim()));
            case "removeContact": s.store.removeContact(id, a.checkjstring(1)); return LuaValue.NONE;
            case "get": {
                String v = s.store.get(id, a.checkjstring(1));
                return v == null ? LuaValue.NIL : LuaValue.valueOf(v);
            }
            case "set": return bool(s.store.set(id, a.checkjstring(1), a.checkjstring(2)));
            case "apps": return list(s.store.apps(id));
            case "appCode": {
                String c = s.store.appCode(id, a.checkjstring(1));
                return c == null ? LuaValue.NIL : LuaValue.valueOf(c);
            }
            case "install": return bool(s.store.installApp(id, a.checkjstring(1), a.checkjstring(2)));
            case "uninstall": s.store.uninstallApp(id, a.checkjstring(1)); return LuaValue.NONE;
            case "installOS": {
                boolean ok = s.store.setOs(id, a.checkjstring(1));
                if (ok) s.rebootRequested = true;
                return bool(ok);
            }
            case "resetOS": s.store.setOs(id, ""); s.rebootRequested = true; return LuaValue.NONE;
            case "preview": {                         // preview(x, y, w, h, selfie)  ou  preview(false)
                if (a.arg1().isboolean() || a.arg1().isnil()) s.preview = null;
                else s.preview = new int[] {a.checkint(1), a.checkint(2), a.checkint(3), a.checkint(4), a.optboolean(5, false) ? 1 : 0};
                s.previewDirty = true;
                return LuaValue.NONE;
            }
            case "takePhoto": {                       // true = pedido enviado; a foto chega no sinal phone_photo
                if (!s.screenOpen) return bool(false);
                s.photoRequest = a.optboolean(1, false) ? 2 : 1;
                return bool(true);
            }
            case "photoCount": return LuaValue.valueOf(s.store.photoCount(id));
            case "deletePhoto": s.store.removePhoto(id, a.checkint(1)); return LuaValue.NONE;
            case "photo": {                           // photo(i, escala) -> largura, altura, RGB (3 bytes por pixel)
                byte[] z = s.store.photo(id, a.checkint(1));
                if (z == null) return LuaValue.NIL;
                byte[] raw = FrameCodec.decompress(z, PhotoPayload.W, PhotoPayload.H);
                if (raw == null) return LuaValue.NIL;
                int sc = a.optint(2, 1);
                if (sc == 1 || sc == 0 || sc > 4 || sc < -4) return LuaValue.varargsOf(new LuaValue[] {LuaValue.valueOf(PhotoPayload.W),
                        LuaValue.valueOf(PhotoPayload.H), LuaString.valueOf(raw)});
                int ow = PhotoPayload.W, oh = PhotoPayload.H;
                int nw = sc > 0 ? ow * sc : ow / -sc, nh = sc > 0 ? oh * sc : oh / -sc;
                byte[] out = new byte[nw * nh * 3];
                for (int y = 0; y < nh; y++) {
                    for (int x = 0; x < nw; x++) {
                        int sx = sc > 0 ? x / sc : x * -sc, sy = sc > 0 ? y / sc : y * -sc;
                        int so = (sy * ow + sx) * 3, d = (y * nw + x) * 3;
                        out[d] = raw[so]; out[d + 1] = raw[so + 1]; out[d + 2] = raw[so + 2];
                    }
                }
                return LuaValue.varargsOf(new LuaValue[] {LuaValue.valueOf(nw), LuaValue.valueOf(nh), LuaString.valueOf(out)});
            }
            case "osInfo": return LuaValue.valueOf(s.store.os(id).isEmpty() ? "NeoOS" : "personalizado");
            default: throw new LuaError("no such method: " + m);
        }
    }
}
