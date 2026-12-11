# NeoComputers

## Fase 6b (servidor, celular, rede)
- **Servidor**: computador em rack. Abre a interface (a porta de vidro abre sozinha) com 4 slots de placas empilhadas.
  Placa de Computacao = 1 CPU + 4 pentes de memoria; Placa Grafica = 1 placa de video; Placa de Enlace = liga o servidor a outros servidores
  (encostados ou por Cabo de Dados), formando um cluster que divide CPU/RAM. Precisa de EEPROM no slot proprio. Refrigerador perto = 100% do desempenho.
  Agachado + clique abre/fecha a porta. Monitores e teclados funcionam encostados nele como no gabinete.
- **Celular**: cada um tem ID de 7 digitos (aparece na dica do item). Tela de bloqueio e senha opcionais, mensagens por ID, contatos, apps
  (Relogio, GPS, Clima, Cobra, Calculadora, Notas, Terminal na Loja). **Chip SIM**: com o chip na outra mao, clique direito no celular.
  **Sinal**: celular = chip + Antena de Celular num ponto alto (Y minimo e ceu aberto, alcance cresce com a altura); Wi-Fi = perto de um Roteador.
- **Sistema proprio e apps proprios**: veja docs/CELULAR.md.
- Notebook gamer, impressora de 2 blocos, cadeira gamer, roteador e antena novos. Regenerar assets: `python3 tools/gen_textures.py && python3 tools/gen_models.py && python3 tools/gen_laptops.py && python3 tools/gen_phone_model.py && python3 tools/gen_phone_icons.py`.
 (NeoForge 1.21.1, Java 21)

Fase 4: pecas no gabinete (CPU, RAM, GPU, EEPROM), computador compacto, roteador, impressora e cadeira.

## Montar um computador
Gabinete + **CPU + RAM + EEPROM** (obrigatorios) + **placa de video** (para ter `component.gpu`) + monitor e teclado encostados.
Clique direito no gabinete: botao redondo de ligar (como no OC). Clique no monitor para digitar.
- CPU: tier 1/2/3 = x1/x2/x4 instrucoes por tick. GPU: 160x100 / 320x200 / 640x400. RAM: 256 KB / 512 KB / 1 MB (informativo).
- Sem GPU nao ha imagem; sem EEPROM/CPU/RAM o gabinete nao liga (a interface mostra o que falta).

## Dispositivos
- **Notebooks** (7 modelos: Gamer, Pro, Ultrabook, Executivo, Nuvem, Retro, Basico): memoria, placa de video e tela fixas por modelo. O **processador e removivel**: segure Shift e clique no notebook (com a mao vazia ou com uma peca na mao) para abrir a parte interna, onde fica o slot do chip e o botao de ligar. Sem processador o notebook nao liga. Clique normal = liga e abre a tela. Regenerar modelos/texturas: `python3 tools/gen_laptops.py` (fonte em `tools/laptop_models/`).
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

## Fase 7
Veja `docs/SISTEMAS.md`: HD/SSD (pasta real no mundo), GPU e disco em todo notebook, resolucao pela GPU, NeoBIOS + NeoShell
(terminal Lua sem sistema pre-instalado, `wget`, `pastebin`, editor, `require` estilo OpenComputers) e previa ao vivo da camera do celular.
