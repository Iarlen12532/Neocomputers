# Licenças dos mods de referência (verificado nos .jar)

| Mod | Licença encontrada | O que pode | Decisão |
|---|---|---|---|
| OpenComputers 1.12.2 (Sangar) | Código: MIT. Texturas e textos de idioma: CC0 | Reaproveitar com aviso de copyright MIT; assets CC0 livres | Reescrever o núcleo em Java 21 (o original é Scala/1.12). Lua BIOS/machine.lua e libs OpenOS: ler como referência; se copiar, manter o aviso MIT. LuaJ, JNLua, unifont e wcwidth têm licenças próprias (arquivos LICENSE-*). |
| Device Mod 0.4.1 (MrCrayfish) | Nenhum arquivo de licença no .jar | Sem licença explícita = não copiar | Só estudar a ideia. Modelos, texturas e código reescritos do zero. |
| Create Data Centres (Neo 1.21.1, TougherJaw3) | "Custom license" (feito com MCreator) | Não copiar | Só estudar a ideia. Tudo original. |
| create_datacenter 0.1.0 | MIT (autor aparece como "YourName") | Pode, com aviso MIT | Usar só como referência. Exige Create >= 6.0 + TFMG + Chemica + Power Grid, então não serve de dependência. |
| eyemod 3.0.0 (Podloot) | MIT, mas é Forge 1.20.1 | Pode, com aviso MIT | Referência para o celular. Portar a lógica, não os assets. |

Create 6.x para NeoForge 1.21.1 existe (o create_datacenter já depende dele), então a integração opcional com o Create é viável.
