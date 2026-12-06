package com.neocomputers.vm;

import java.util.Set;
import org.luaj.vm2.Varargs;

/** Componente visivel para o Lua (eeprom, gpu, disco...). Chamado na thread da VM. */
public interface Component {
    String type();
    String address();
    Set<String> methods();
    Varargs invoke(String method, Varargs args);

    default void onStart() { }
    default void onStop() { }
}
