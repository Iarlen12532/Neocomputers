# NeoComputers (NeoForge 1.21.1, Java 21)

Fase 3: monitor com pixels 24-bit, API gráfica em Lua, teclado e interface do gabinete.

## Como usar
1. Coloque o **gabinete** e um **monitor encostado nele** (qualquer lado).
2. Clique direito no gabinete: abre a interface com o botão **Ligar/Desligar** e **Tela / Teclado**.
3. Clique direito no monitor (ou "Tela / Teclado") abre a tela cheia: digite Lua e Enter. ESC fecha.
   O monitor no mundo mostra a imagem em tempo real.
4. Comandos antigos continuam: `/nc lua ...`, `/nc send ...`, `/nc eeprom <código>`, `/nc reset`.

## API Lua da GPU (coordenadas 1-based, cores 0xRRGGBB)
    local gpu = component.gpu
    gpu.getResolution() / gpu.setResolution(w,h) / gpu.maxResolution()
    gpu.set(x,y,cor)  gpu.get(x,y)  gpu.fill(x,y,w,h,cor)  gpu.clear(cor)
    gpu.rect(x,y,w,h,cor)  gpu.line(x1,y1,x2,y2,cor)
    gpu.text(x,y,"texto",fg[,bg])             -- fonte 6x8
    gpu.blit(x,y,w,h,dadosRGB[,transparente]) -- imagem/sprite: string com 3 bytes por pixel
    gpu.copy(x,y,w,h,dx,dy)
Sinais: `key_down(endereco, char, codigo, jogador)` e `touch(endereco, x, y, botao, jogador)`.

## Limitações conhecidas
- LuaJ = Lua 5.2 (não 5.3); limite de RAM por máquina ainda não aplicado.
- Frame completo (zlib) a cada ~0,15 s quando muda; sem dirty-rects ainda.
- Interface do gabinete ainda sem slots de CPU/RAM (vêm com os componentes/energia).
