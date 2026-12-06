package com.neocomputers.devices;

import com.neocomputers.vm.Component;

/** Dispositivo encostado no gabinete que vira um componente Lua (ex.: impressora). */
public interface ComponentProvider {
    Component createComponent(String machineAddress);
}
