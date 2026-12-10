# Créditos
- Texturas do gabinete, monitor e teclado: derivadas das texturas do OpenComputers
  (Florian "Sangar" Nücke), domínio público (CC0 1.0), recoloridas (mais claras, tom azulado).
  Script: tools/recolor_oc_textures.py
- LuaJ (org.luaj:luaj-jse 3.0.1): MIT, embutido no .jar (veja LICENSE do LuaJ).

## Fase 5
- Icones de slot da interface do gabinete (cpu, memory, card, eeprom) e texturas de rack, switch, distribuidor de energia e cabo: OpenComputers (CC0), recoloridas.

## Fase 6b - Servidor, rede e visual novo
- **Create: Datacenter 0.1.0** (licenca MIT; autor aparece como "YourName"; texto em docs/LICENCA-create_datacenter-MIT.txt). Portados para o
  namespace `neocomputers`: texturas do rack e da porta (`server_cabinet_*`), textura dos servidores (`server_unit.png`), 11 sons, modelo do rack
  (`server.json`, com 1,5 px de recuo na frente para a porta animada) e modelos/multipart do cabo de fibra. O codigo Java (porta giratoria,
  servidores deslizando, LEDs) foi escrito do zero; so a ideia e o layout da textura dos servidores seguem o original.
- Cabo de dados: textura animada (pulsos de luz) gerada por `tools/gen_assets.py` a partir da paleta do cabo original.
- **Modelos de notebook** (tools/laptop_models/): enviados pelo autor do projeto; texturas desenhadas por codigo (tools/gen_laptops.py).
- **Originais deste projeto**: celular 3D (frente/costas), notebook gamer, impressora multifuncional de 2 blocos, cadeira gamer, roteador Wi-Fi, antena de celular, refrigerador
  (e ventoinha), placas de servidor, chip SIM, icones do NeoOS e todas as texturas correspondentes (`tools/gen_textures.py`, `tools/gen_models.py`,
  `tools/gen_phone_icons.py`). O Device Mod (sem licenca) so serviu de referencia de proporcoes; nada dele foi copiado.

## Fase 6 - Celular
NeoOS (src/main/resources/phone/neoos.lua) e codigo original deste projeto. O MineOS ainda NAO foi portado (precisa de
componente filesystem e das libs do OC); fica para a proxima fase.
