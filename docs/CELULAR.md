# Celular NeoComputers: sistema proprio e apps

## Identidade, chip e sinal
- Cada celular recebe um **ID de 7 digitos** no primeiro uso (fica no item). Mensagens vao para o ID, nao para o jogador.
- **Chip SIM**: segure o chip na outra mao e clique direito no celular.
- **Celular**: chip + sinal de uma **Antena de Celular** (precisa estar acima de Y=80 e com vista para o ceu; alcance = 96 + 2 por bloco acima, maximo 400; configuravel em `neocomputers-common.toml`, secao `phone`).
- **Wi-Fi**: ate 24 blocos de um **Roteador**.
- Internet = (chip e sinal de celular) ou Wi-Fi. Sem internet nao envia mensagem; mensagens ficam na fila e chegam quando o destinatario tiver internet.

## Instalar um sistema proprio
1. Escreva seu codigo Lua numa EEPROM (num computador: `component.eeprom.set(codigo)`, ou comando `/nc eeprom`).
2. Segure o celular, com a EEPROM na outra mao, **agachado** e clique direito. O celular reinicia com o seu codigo.
3. Se o seu sistema falhar 2 vezes seguidas, o celular volta sozinho para o NeoOS. Agachado com a outra mao vazia tambem restaura o NeoOS.

O codigo roda como a EEPROM de um computador, com `component.gpu` (tela 144x256, texto 6x8) e `component.phone`. Eventos: `touch(addr,x,y,botao)`,
`key_down(addr,char,codigo)`, `phone_message(deId,texto)`, `phone_signal()`, `phone_wake()`, `phone_photo(total)` (foto nova salva).

## API `component.phone`
`id() sim() signal()->celular,wifi internet() time() weather() pos()->x,y,z,yaw,dim hasPin() checkPin(s) setPin(atual,nova) lock() locked()`
`send(id,texto)->ok,motivo inbox() clearInbox() contacts() addContact(nome,id) removeContact(id)`
`preview(x, y, w, h, selfie)` / `preview(false)` (previa da camera: pinte o retangulo com 0xFF00FF, essa cor vira transparente e o jogo mostra a imagem ali), `takePhoto(selfie) photoCount() photo(i[,escala]) deletePhoto(i)` (camera: `takePhoto` fecha a tela por um instante, fotografa o que o jogador ve (selfie = camera frontal) e devolve o resultado no sinal `phone_photo`; `photo` retorna largura, altura e bytes RGB, prontos para `gpu.blit`; escala 2 = dobro, -2 = metade; maximo 8 fotos de 60x108).
`get(chave) set(chave,valor) apps() appCode(nome) install(nome,codigo) uninstall(nome) installOS(codigo) resetOS() osInfo()`
Com senha definida, o servidor bloqueia tudo (exceto id, sim, signal, internet, time, hasPin, checkPin, locked, osInfo) ate `checkPin` acertar.

## Apps proprios (rodam dentro do NeoOS)
Grave numa EEPROM com **rotulo** `app:NomeDoApp` (letras e numeros, ate 16) e use o celular agachado com ela. O codigo recebe a `api` do NeoOS
(`api.box, api.txt, api.rbox, api.button, api.hit, api.toast, api.wrap, api.clip, api.C, api.W, api.H, api.home, api.header(titulo, voltar), api.row, api.field, api.mix, api.vgrad`) e retorna uma tabela:

```lua
local api = ...
local n = 0
return {
  draw = function()
    api.txt(10, 30, "Cliques: " .. n, api.C.fg)
    api.button(10, 50, 60, 16, "Mais", function() n = n + 1 end, api.C.accent, api.C.black)
  end,
  key = function(ch, code) end,
}
```
