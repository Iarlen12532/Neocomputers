# Créditos
- Texturas do gabinete, monitor e teclado: derivadas das texturas do OpenComputers
  (Florian "Sangar" Nücke), domínio público (CC0 1.0), recoloridas (mais claras, tom azulado).
  Script: tools/recolor_oc_textures.py
- LuaJ (org.luaj:luaj-jse 3.0.1): MIT, embutido no .jar (veja LICENSE do LuaJ).

## Fase 5
- Icones de slot da interface do gabinete (cpu, memory, card, eeprom) e texturas de rack, switch, distribuidor de energia e cabo: OpenComputers (CC0), recoloridas.

## Fase 5b - Data center (Create: Datacenter, MIT)
Modelos (rack, portas, cabo de fibra), texturas `server_cabinet_*` e `fiber_optic_cable` e sons `rack_hum`/`hdd_seek_*` vem do mod
"Create: Datacenter" (licenca MIT, ver docs/LICENCA-create_datacenter-MIT.txt). A porta do rack foi movida para dentro do bloco
e vira um estado `open` (abre/fecha com clique direito).
Nao foram copiados: Device Mod (sem licenca) e Create Data Centres Neo (licenca custom) - esses seguem reescritos do zero.

## Fase 6 - Celular
NeoOS (src/main/resources/phone/neoos.lua) e codigo original deste projeto. O MineOS ainda NAO foi portado (precisa de
componente filesystem e das libs do OC); fica para a proxima fase.
