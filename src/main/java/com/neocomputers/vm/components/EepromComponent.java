package com.neocomputers.vm.components;

import com.neocomputers.vm.Component;
import com.neocomputers.vm.EepromData;
import java.util.Set;
import java.util.UUID;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;

public final class EepromComponent implements Component {
    private final String address;
    private final EepromData d;

    public EepromComponent(String machineAddress, EepromData data) {
        this.address = UUID.nameUUIDFromBytes((machineAddress + ":eeprom").getBytes()).toString();
        this.d = data;
    }

    @Override public String type() { return "eeprom"; }
    @Override public String address() { return address; }
    @Override public Set<String> methods() {
        return Set.of("get", "set", "getLabel", "setLabel", "getData", "setData", "getSize", "getDataSize");
    }

    @Override
    public Varargs invoke(String m, Varargs a) {
        switch (m) {
            case "get": return LuaValue.valueOf(d.codeOrDefault());
            case "set": {
                String s = a.checkjstring(1);
                if (s.length() > EepromData.CODE_MAX) throw new LuaError("not enough space");
                d.code = s; d.dirty = true; return LuaValue.NONE;
            }
            case "getLabel": return LuaValue.valueOf(d.label);
            case "setLabel": {
                String s = a.checkjstring(1);
                d.label = s.length() > 24 ? s.substring(0, 24) : s; d.dirty = true;
                return LuaValue.valueOf(d.label);
            }
            case "getData": return LuaValue.valueOf(d.data);
            case "setData": {
                String s = a.checkjstring(1);
                if (s.length() > EepromData.DATA_MAX) throw new LuaError("not enough space");
                d.data = s; d.dirty = true; return LuaValue.NONE;
            }
            case "getSize": return LuaValue.valueOf(EepromData.CODE_MAX);
            case "getDataSize": return LuaValue.valueOf(EepromData.DATA_MAX);
            default: throw new LuaError("no such method: " + m);
        }
    }
}
