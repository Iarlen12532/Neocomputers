package com.neocomputers.vm;

/** Conteudo da EEPROM (codigo de boot em Lua). Guardado no BlockEntity. */
public final class EepromData {
    public static final int CODE_MAX = 4096;
    public static final int DATA_MAX = 256;

    public volatile String code = "";
    public volatile String label = "EEPROM";
    public volatile String data = "";
    public volatile boolean dirty;

    public String codeOrDefault() {
        return code.isBlank() ? DefaultBios.CODE : code;
    }
}
