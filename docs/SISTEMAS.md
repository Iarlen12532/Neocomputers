# Sistemas, discos e terminal Lua (fase 7)

## O que mudou
- **Nada vem pre-instalado.** A EEPROM vazia roda o **NeoBIOS**: ele monta os discos, roda `/init.lua` se existir
  (qualquer tecla nos primeiros 1,2 s pula) e, se nao houver, abre o **NeoShell**, um terminal Lua.
- **HD, SSD e SSD Pro** (4 / 16 / 64 MB). Cada disco e uma **pasta real** no mundo:
  `world/neocomputers/disks/<UUID>/`. O UUID aparece em `df` / `mounts`. Voce pode criar arquivos no PC
  (copiando para essa pasta) e eles aparecem dentro do jogo, e vice-versa. O disco carrega o proprio UUID, entao
  pode ser tirado de uma maquina e posto em outra.
- Slots de disco: gabinete (2), servidor (1), notebook (1). **Todo notebook tem slot de CPU, de GPU e de disco.**
- **Resolucao pela GPU**: a tela comeca no tamanho maximo da placa (T1 160x100, T2 320x200, T3 960x400 = 160x50 colunas). Placa melhor =
  mais pixels = texto menor. Notebook sem placa usa grafico integrado (T1).
- `/tmp` (512 KB) existe em toda maquina e e apagado a cada boot.

## NeoShell: comandos
`help ls cd pwd cat mkdir rm cp mv echo edit lua wget pastebin df label format components free uptime date flash bootfs run reboot shutdown`

- `a && b`, `a ; b`, `echo oi > arq`, `echo mais >> arq`, Tab completa, setas = historico.
- `edit arq`: editor com botoes na tela (Salvar, Executar, Sair) e toque para mover o cursor.
- `wget [-f] [-q] URL [arquivo]` e `pastebin get|run CODIGO ...` (placa de internet ja vem em toda maquina).
- Exemplo do OpenComputers que funciona do mesmo jeito:
  `wget -f https://raw.githubusercontent.com/.../OpenOS.lua /tmp/installer.lua && /tmp/installer.lua`
- Um programa e qualquer `.lua`: digite o caminho (`/home/prog.lua`) ou o nome se estiver em `/bin`, `/usr/bin`, `/home/bin`.
- Boot automatico: crie `/init.lua` no disco. Para trocar o firmware inteiro: `flash arquivo.lua` (EEPROM aceita 4096 bytes)
  e `flash -r` volta ao NeoBIOS.

## Recuperar uma EEPROM com firmware que nao inicia
- Se o firmware da EEPROM quebrar nos primeiros ~10 segundos, a maquina **cai sozinha no NeoBIOS** (aviso no chat) e a
  EEPROM nao e alterada. No shell, `flash -r` limpa a EEPROM; `flash -d arquivo` despeja o firmware gravado num arquivo (para ler com `head`).
- Se mesmo assim ficar travada (tela preta sem erro): coloque a EEPROM **sozinha na bancada de criacao** e pegue o
  resultado: volta uma EEPROM limpa (o NeoBIOS padrao volta a valer).
- `component.list("tipo")()` agora funciona como no OpenComputers (a tabela tambem e um iterador), e existem
  `computer.getBootAddress()` / `setBootAddress()` (guardados nos dados da EEPROM) para firmwares do OC.

## Monitores juntos
Monitores na mesma direcao, lado a lado e/ou empilhados, formando um retangulo completo, viram **uma tela so**
(2x1, 2x2, 3x2...). A imagem continua de um bloco para o outro. Basta um deles encostar no gabinete. Clique direito em
qualquer um abre a tela do computador.

## Notebooks e servidores
- Notebook: slots de CPU, GPU, disco e **2 de memoria** (a RAM total = RAM do modelo + pentes).
- Servidor: nova **Placa de Armazenamento** (4 slots de HD/SSD). Cada disco vira um sistema de arquivos no servidor.
  Tambem ha 1 slot de disco ao lado da EEPROM.

## Diagnostico de erros
Quando um programa falha, o shell mostra `arquivo:linha: erro` e o texto da linha. Para ver o inicio de um arquivo:
`head -n 20 /tmp/arquivo.lua`, `lines /tmp/arquivo.lua 60 80` (linhas de 60 a 80) ou `cat -n arquivo.lua`.

## MineOS e OpenOS
O README do MineOS diz que o instalador roda **em cima do OpenOS** (disquete do OpenOS + cartao de internet). Aqui nao ha OpenOS
real: o NeoShell so emula parte da API. Se o instalador falhar, use `head -n 20 /tmp/pastebin_CODIGO.lua` e mande a linha que
quebrou para eu completar a compatibilidade. Rodar o OpenOS de verdade (baixando os arquivos dele do GitHub) e a proxima etapa.

## Criando seu proprio sistema
Escreva em Lua (no PC ou com `edit`), coloque em `/init.lua`. Dentro do jogo voce tem a API nativa
(`component.gpu.text/fill/...`, `computer.pullSignal`, `component.proxy(addr)` para `filesystem`, `internet`, `eeprom`) e
tambem a API no estilo OpenComputers via `require`.

## Compatibilidade com programas do OpenComputers (parcial)
Funcionam via `require`: `component` (`list` com iterador, `proxy`, `invoke`, `getPrimary`, campos por tipo),
`computer` (`getBootAddress`, `setBootAddress`, `tmpAddress`...), `filesystem` (`list` como iterador, `open` com
`read/write/seek/close`, `copy`, `path`, `name`, `concat`...), `term`, `event` (`pull`, `listen`, `timer`), `keyboard`,
`text`, `serialization`, `internet` (`request` com iterador), `shell`, `unicode`, `io`, `os`.
A GPU de OC (`require("component").gpu`) e emulada em cima de uma grade de texto: `set`, `get`, `fill`, `copy`,
`setForeground/Background`, `getResolution`.

**Limites honestos**
- O OpenOS e o MineOS completos **nao** estao garantidos: eles dependem de coisas que esta maquina nao tem
  (gpu em celulas Unicode, tela/teclado como componentes reais, `process`/`thread`, bibliotecas grandes).
  Scripts e programas de texto simples costumam rodar; instaladores grandes podem falhar. Use o `wget` para testar.
- Sem tela de cores indexadas (paleta) e sem caracteres Unicode fora do que a fonte 5x7 desenha.
- Internet: so HTTP/HTTPS. Redes locais (127.x, 192.168.x, 10.x) ficam **bloqueadas** por padrao.
  Tela: as chaves `maxPixelWidth`/`maxPixelHeight` (padrao 960x400) limitam a resolucao; saves com a config antiga usam o padrao novo.
  Config (`neocomputers-common.toml`, secao `internet`): `enabled`, `allowLocalNetwork`, `maxResponseBytes`, `timeoutSeconds`.

## Celular: camera com previa
No app Camera o visor mostra o que o jogo esta vendo (atualiza umas 3 vezes por segundo). **Arraste sobre o visor para
girar a visao** e mirar; o botao redondo tira a foto; "Frente/Tras." alterna a selfie. Dica de desempenho: se o jogo
engasgar na previa, saia do app Camera.
