package com.neocomputers.vm.components;

import com.neocomputers.core.NCConfig;
import com.neocomputers.vm.Component;
import com.neocomputers.vm.ScreenBuffer;
import java.util.Set;
import java.util.UUID;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaString;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;

/** gpu: pixels 24-bit (0xRRGGBB), coordenadas 1-based. */
public final class GpuComponent implements Component {
    private final String address;
    private final ScreenBuffer b;

    public GpuComponent(String machineAddress, ScreenBuffer buffer) {
        this.address = UUID.nameUUIDFromBytes((machineAddress + ":gpu").getBytes()).toString();
        this.b = buffer;
    }

    @Override public String type() { return "gpu"; }
    @Override public String address() { return address; }
    @Override public Set<String> methods() {
        return Set.of("getResolution", "setResolution", "maxResolution", "set", "get", "fill", "clear",
                "rect", "line", "text", "blit", "copy");
    }

    private static int color(Varargs a, int i) { return a.checkint(i) & 0xFFFFFF; }
    private static int optColor(Varargs a, int i) { return a.narg() >= i && !a.arg(i).isnil() ? color(a, i) : -1; }

    @Override
    public Varargs invoke(String m, Varargs a) {
        switch (m) {
            case "getResolution": return LuaValue.varargsOf(LuaValue.valueOf(b.width()), LuaValue.valueOf(b.height()));
            case "maxResolution": return LuaValue.varargsOf(LuaValue.valueOf(NCConfig.SCREEN_MAX_WIDTH.get()),
                    LuaValue.valueOf(NCConfig.SCREEN_MAX_HEIGHT.get()));
            case "setResolution": return LuaValue.valueOf(b.resize(a.checkint(1), a.checkint(2)));
            case "set": b.set(a.checkint(1), a.checkint(2), color(a, 3)); return LuaValue.NONE;
            case "get": return LuaValue.valueOf(b.get(a.checkint(1), a.checkint(2)));
            case "fill": b.fill(a.checkint(1), a.checkint(2), a.checkint(3), a.checkint(4), color(a, 5)); return LuaValue.NONE;
            case "clear": b.clear(a.narg() >= 1 ? color(a, 1) : 0); return LuaValue.NONE;
            case "rect": b.rect(a.checkint(1), a.checkint(2), a.checkint(3), a.checkint(4), color(a, 5)); return LuaValue.NONE;
            case "line": b.line(a.checkint(1), a.checkint(2), a.checkint(3), a.checkint(4), color(a, 5)); return LuaValue.NONE;
            case "text": b.text(a.checkint(1), a.checkint(2), a.checkjstring(3), a.narg() >= 4 ? color(a, 4) : 0xFFFFFF, optColor(a, 5)); return LuaValue.NONE;
            case "blit": {
                LuaString s = a.checkstring(5);
                byte[] data = new byte[s.length()];
                for (int i = 0; i < data.length; i++) data[i] = (byte) s.luaByte(i);
                b.blit(a.checkint(1), a.checkint(2), a.checkint(3), a.checkint(4), data, optColor(a, 6));
                return LuaValue.NONE;
            }
            case "copy": b.copy(a.checkint(1), a.checkint(2), a.checkint(3), a.checkint(4), a.checkint(5), a.checkint(6)); return LuaValue.NONE;
            default: throw new LuaError("no such method: " + m);
        }
    }
}
