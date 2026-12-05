# NeoComputers (NeoForge 1.21.1, Java 21)

Fase 2: VM Lua (LuaJ) rodando em thread separada + gabinete funcional.

## Como testar
1. Coloque o **gabinete**, clique com o botão direito para ligar/desligar.
2. Olhe para o gabinete e use:
   - `/nc lua print(1+1)`   → roda Lua dentro da máquina (a saída aparece no chat)
   - `/nc send olá`         → manda um sinal "chat"
   - `/nc eeprom <código>`  → grava um programa de boot (desligue e ligue)
   - `/nc reset`            → volta ao programa padrão

## Lua disponível
`computer.address/uptime/pushSignal/pullSignal/shutdown`, `component.list/type/methods/invoke/proxy`,
`component.eeprom`, `print`, libs base/string/table/math/bit32/coroutine.

## Limites (config/neocomputers-common.toml)
instruções por tick, timeout em ms, threads. LIMITAÇÕES da Fase 2: LuaJ é Lua 5.2 (o alvo 5.3 exige
máquina nativa, avaliar na fase do celular); limite de RAM por máquina ainda não é aplicado.
