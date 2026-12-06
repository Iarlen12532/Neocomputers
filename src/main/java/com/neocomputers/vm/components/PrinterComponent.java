package com.neocomputers.vm.components;

import com.neocomputers.core.data.PageContent;
import com.neocomputers.devices.PrinterBlockEntity;
import com.neocomputers.vm.Component;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaString;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;

/** printer: print(texto), image(w,h,rgb), finish(), clear(), paper(), queued(). */
public final class PrinterComponent implements Component {
    private final String address;
    private final PrinterBlockEntity be;
    private final List<String> lines = new ArrayList<>();
    private int imgW, imgH;
    private String img = "";

    public PrinterComponent(String machineAddress, PrinterBlockEntity be) {
        this.address = UUID.nameUUIDFromBytes((machineAddress + ":printer:" + be.getBlockPos().asLong()).getBytes()).toString();
        this.be = be;
    }

    @Override public String type() { return "printer"; }
    @Override public String address() { return address; }
    @Override public Set<String> methods() { return Set.of("print", "image", "finish", "clear", "paper", "queued"); }

    @Override
    public Varargs invoke(String m, Varargs a) {
        switch (m) {
            case "print": {
                String s = a.checkjstring(1);
                for (String l : s.split("\n", -1)) {
                    if (lines.size() >= 60) throw new LuaError("page is full");
                    lines.add(l.length() > 200 ? l.substring(0, 200) : l);
                }
                return LuaValue.NONE;
            }
            case "image": {
                int w = a.checkint(1), h = a.checkint(2);
                LuaString s = a.checkstring(3);
                if (w < 1 || h < 1 || w > 64 || h > 64) throw new LuaError("image must be 1..64 pixels");
                if (s.length() < w * h * 3) throw new LuaError("not enough data (need w*h*3 bytes)");
                byte[] raw = new byte[w * h * 3];
                for (int i = 0; i < raw.length; i++) raw[i] = (byte) s.luaByte(i);
                imgW = w; imgH = h; img = Base64.getEncoder().encodeToString(raw);
                return LuaValue.NONE;
            }
            case "finish": {
                boolean ok = be.enqueue(new PageContent(List.copyOf(lines), imgW, imgH, img));
                if (ok) { lines.clear(); imgW = 0; imgH = 0; img = ""; }
                return LuaValue.valueOf(ok);
            }
            case "clear": lines.clear(); imgW = 0; imgH = 0; img = ""; return LuaValue.NONE;
            case "paper": return LuaValue.valueOf(be.paper());
            case "queued": return LuaValue.valueOf(be.queued());
            default: throw new LuaError("no such method: " + m);
        }
    }
}
