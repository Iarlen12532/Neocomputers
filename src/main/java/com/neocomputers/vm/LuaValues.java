package com.neocomputers.vm;

import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;

final class LuaValues {
    static LuaValue of(Object o) {
        if (o == null) return LuaValue.NIL;
        if (o instanceof Boolean b) return LuaValue.valueOf(b);
        if (o instanceof Number n) return LuaValue.valueOf(n.doubleValue());
        return LuaValue.valueOf(o.toString());
    }

    static Varargs varargs(Object[] a) {
        LuaValue[] v = new LuaValue[a.length];
        for (int i = 0; i < a.length; i++) v[i] = of(a[i]);
        return LuaValue.varargsOf(v);
    }

    static Object toJava(LuaValue v) {
        return switch (v.type()) {
            case LuaValue.TBOOLEAN -> v.toboolean();
            case LuaValue.TNUMBER -> v.todouble();
            case LuaValue.TSTRING -> v.tojstring();
            default -> null;
        };
    }

    private LuaValues() {}
}
