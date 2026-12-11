package com.neocomputers.vm;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Firmware padrao da EEPROM (quando a EEPROM esta vazia): NeoBIOS + NeoShell, em resources/neobios.lua.
 * Nao tem sistema pre-instalado: monta os discos, roda /init.lua se existir, senao abre o terminal Lua.
 */
public final class DefaultBios {
    public static final String CODE = load();

    private static String load() {
        try (InputStream in = DefaultBios.class.getResourceAsStream("/neobios.lua")) {
            if (in != null) return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ignored) { }
        // plano B minimo (nao deve acontecer): so mostra um aviso
        return "local g = component.gpu\nif g then g.clear(0) g.text(1, 1, \"neobios.lua nao encontrado\", 0xFF5555) end\n"
                + "while true do computer.pullSignal() end\n";
    }

    private DefaultBios() {}
}
