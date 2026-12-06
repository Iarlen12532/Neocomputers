# NeoComputers (NeoForge 1.21.1, Java 21)

Fase 4: pecas no gabinete (CPU, RAM, GPU, EEPROM), computador compacto, roteador, impressora e cadeira.

## Montar um computador
Gabinete + **CPU + RAM + EEPROM** (obrigatorios) + **placa de video** (para ter `component.gpu`) + monitor e teclado encostados.
Clique direito no gabinete: botao redondo de ligar (como no OC). Clique no monitor para digitar.
- CPU: tier 1/2/3 = x1/x2/x4 instrucoes por tick. GPU: 160x100 / 320x200 / 640x400. RAM: 256 KB / 512 KB / 1 MB (informativo).
- Sem GPU nao ha imagem; sem EEPROM/CPU/RAM o gabinete nao liga (a interface mostra o que falta).

## Dispositivos
- **Computador compacto**: ja vem com tudo (CPU T2, 512 KB, GPU T2) e tela propria. Clique = liga e abre a tela; agachado + clique = desliga.
- **Roteador**: computadores encostados nele (ou em roteadores ligados a ele) ganham `component.modem`.
  Reinicie o computador depois de ligar/mover roteadores.
- **Impressora**: clique com papel recarrega, clique vazio pega as paginas. Encostada no gabinete vira `component.printer`.
- **Cadeira**: clique direito para sentar.

## Lua
    print(1+1)                                   -- REPL do terminal
    local gpu = component.gpu
    gpu.fill(10,10,50,30,0xFF0000)
    local m = component.modem; m.open(1); m.broadcast(1,"oi")   -- sinal: modem_message(local, remoto, porta, dist, ...)
    local p = component.printer; p.print("Ola"); p.image(w,h,rgb); p.finish()
    computer.totalMemory()

## Comandos
`/nc lua ...`, `/nc send ...`, `/nc eeprom <codigo>`, `/nc reset` (olhando para o gabinete).

## Limitacoes
LuaJ = Lua 5.2. Limite de RAM nao aplicado. Servidor dedicado nao testado.
