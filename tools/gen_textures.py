#!/usr/bin/env python3
"""Gera as texturas originais do NeoComputers (notebook gamer, impressora, roteador, cadeira, antena, placas, chip SIM...).
Uso: python3 tools/gen_textures.py   (precisa de Pillow). Tudo e desenhado por codigo: sem arquivos copiados."""
import math, os, random
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src/main/resources/assets/neocomputers/textures")


def save(im, sub, name):
    path = os.path.join(RES, sub, name + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    im.save(path)


class C:
    def __init__(self, w=16, h=16, bg=(0, 0, 0, 0)):
        self.im = Image.new("RGBA", (w, h), bg)
        self.px = self.im.load()
        self.w, self.h = w, h

    def set(self, x, y, c):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.px[x, y] = c if len(c) == 4 else c + (255,)

    def rect(self, x0, y0, x1, y1, c):  # inclusivo
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.set(x, y, c)

    def frame(self, x0, y0, x1, y1, c):
        for x in range(x0, x1 + 1):
            self.set(x, y0, c); self.set(x, y1, c)
        for y in range(y0, y1 + 1):
            self.set(x0, y, c); self.set(x1, y, c)

    def noise(self, base, amp, rnd, box=None):
        x0, y0, x1, y1 = box or (0, 0, self.w - 1, self.h - 1)
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                d = rnd.randint(-amp, amp)
                self.set(x, y, tuple(max(0, min(255, v + d)) for v in base[:3]))

    def disc(self, cx, cy, r, c):
        for y in range(self.h):
            for x in range(self.w):
                if math.hypot(x - cx, y - cy) <= r:
                    self.set(x, y, c)

    def line(self, x0, y0, x1, y1, c):
        n = max(abs(x1 - x0), abs(y1 - y0), 1)
        for i in range(n + 1):
            self.set(round(x0 + (x1 - x0) * i / n), round(y0 + (y1 - y0) * i / n), c)

    def save(self, sub, name):
        save(self.im, sub, name)


def hexc(h):
    return ((h >> 16) & 255, (h >> 8) & 255, h & 255)


GUN = (38, 41, 49)      # gunmetal
GUN2 = (50, 54, 64)
GUN3 = (28, 30, 36)
EDGE = (74, 79, 92)
RGB = [(255, 64, 96), (255, 160, 48), (255, 232, 64), (76, 255, 120), (64, 200, 255), (150, 90, 255)]
rnd = random.Random(2026)


def laptop():
    # tampa de cima/costas (logo + faixa RGB)
    c = C(); c.noise(GUN, 3, rnd); c.frame(0, 0, 15, 15, GUN3)
    c.rect(2, 12, 13, 12, (150, 90, 255)); c.rect(2, 13, 13, 13, (64, 200, 255))
    for (x, y) in ((6, 6), (7, 5), (8, 5), (9, 6), (9, 7), (8, 8), (7, 8), (6, 7), (7, 6), (8, 6), (7, 7), (8, 7)):
        c.set(x, y, (210, 220, 235))
    c.save("block", "lap_lid")
    # moldura da frente da tampa (tela e desenhada pelo renderer por cima)
    c = C(); c.rect(0, 0, 15, 15, (10, 11, 14)); c.frame(0, 0, 15, 15, GUN3)
    c.set(8, 0, (60, 200, 255)); c.save("block", "lap_bezel")
    # teclado/deck (RGB por tecla), touchpad e botoes
    c = C(); c.noise(GUN2, 2, rnd); c.frame(0, 0, 15, 15, GUN3)
    for ry, y in enumerate((1, 3, 5, 7)):
        for x in range(1, 15):
            col = RGB[(x + ry * 2) % len(RGB)]
            c.set(x, y, (30, 32, 38)); c.set(x, y + 1, tuple(int(v * 0.55) for v in col))
    c.rect(5, 10, 10, 14, (70, 76, 90)); c.frame(5, 10, 10, 14, (96, 104, 122))
    c.rect(1, 10, 3, 14, GUN3)           # alto-falante
    for y in (11, 13): c.rect(1, y, 3, y, (20, 22, 26))
    c.rect(12, 10, 14, 14, GUN3)
    for y in (11, 13): c.rect(12, y, 14, y, (20, 22, 26))
    c.save("block", "lap_deck")
    # lateral com portas e grade de ventilacao
    c = C(); c.noise(GUN, 2, rnd); c.frame(0, 0, 15, 15, GUN3)
    c.rect(2, 5, 4, 8, (10, 10, 12)); c.rect(7, 5, 9, 8, (10, 10, 12)); c.rect(11, 6, 13, 7, (60, 200, 255))
    c.save("block", "lap_side")
    # traseira: escapes + faixa RGB
    c = C(); c.noise(GUN3, 2, rnd)
    for x in range(1, 15, 2): c.rect(x, 3, x, 10, (12, 13, 16))
    c.rect(0, 12, 15, 13, (150, 90, 255)); c.save("block", "lap_rear")
    # frente do deck (labio com LED de energia)
    c = C(); c.noise(GUN, 2, rnd); c.rect(0, 0, 15, 15, GUN); c.frame(0, 0, 15, 15, GUN3)
    c.set(2, 7, (76, 255, 120)); c.set(4, 7, (64, 200, 255)); c.save("block", "lap_front")
    C(bg=GUN3 + (255,)).save("block", "lap_dark")


def printer():
    base = (206, 210, 218)
    # corpo: painel claro
    c = C(); c.noise(base, 2, rnd); c.frame(0, 0, 15, 15, (160, 166, 178)); c.save("block", "pr_body")
    c = C(); c.noise((70, 76, 88), 2, rnd); c.frame(0, 0, 15, 15, (44, 48, 58)); c.save("block", "pr_dark")
    # gavetas de papel (frente do bloco inferior)
    c = C(); c.noise(base, 2, rnd); c.frame(0, 0, 15, 15, (160, 166, 178))
    for y0 in (1, 8):
        c.frame(1, y0, 14, y0 + 5, (140, 146, 160)); c.rect(5, y0 + 2, 10, y0 + 3, (60, 66, 78))
        c.set(2, y0 + 1, (76, 255, 120) if y0 == 1 else (255, 176, 48))
    c.rect(1, 14, 14, 14, (120, 126, 140)); c.save("block", "pr_cabinet")
    # frente do bloco superior: saida de papel + LED
    c = C(); c.noise(base, 2, rnd); c.frame(0, 0, 15, 15, (160, 166, 178))
    c.rect(2, 8, 13, 11, (30, 33, 40)); c.rect(2, 12, 13, 12, (120, 126, 140))
    c.set(13, 3, (76, 255, 120)); c.set(11, 3, (64, 200, 255)); c.save("block", "pr_upper")
    # tampa do scanner (vidro)
    c = C(); c.noise((150, 156, 168), 2, rnd); c.frame(0, 0, 15, 15, (120, 126, 140))
    for y in range(2, 14):
        for x in range(2, 14):
            g = 96 + (x + y) % 3 * 5; c.set(x, y, (g, g + 38, g + 66))
    for i in range(3, 10): c.set(i, 11 - (i - 3), (196, 228, 244))
    c.save("block", "pr_scanner")
    # painel de controle
    c = C(); c.noise((38, 42, 52), 2, rnd); c.frame(0, 0, 15, 15, (24, 26, 32))
    c.rect(2, 3, 9, 8, (58, 130, 112)); c.rect(3, 4, 8, 4, (140, 220, 190))
    for x in (11, 13): c.rect(x, 3, x, 4, (190, 196, 210)); c.rect(x, 7, x, 8, (190, 196, 210))
    c.set(3, 11, (255, 176, 48)); c.set(5, 11, (76, 255, 120)); c.rect(8, 11, 13, 12, (190, 196, 210)); c.save("block", "pr_panel")
    # folha de papel
    c = C(); c.noise((240, 240, 236), 2, rnd)
    for y in (3, 6, 9, 12): c.rect(2, y, 13, y, (206, 206, 204))
    c.save("block", "pr_paper")
    # icone do item (impressora alta, vista de frente)
    c = C()
    c.rect(3, 1, 12, 5, (150, 156, 168)); c.rect(3, 2, 12, 4, (110, 150, 170)); c.rect(2, 5, 13, 8, (206, 210, 218))
    c.rect(4, 7, 11, 7, (30, 33, 40)); c.rect(3, 8, 12, 14, (206, 210, 218)); c.frame(3, 8, 12, 14, (140, 146, 160))
    c.rect(6, 10, 9, 10, (60, 66, 78)); c.rect(6, 13, 9, 13, (60, 66, 78)); c.set(11, 6, (76, 255, 120))
    c.save("item", "printer")


def router():
    c = C(); c.noise((34, 37, 45), 2, rnd); c.frame(0, 0, 15, 15, (22, 24, 30)); c.save("block", "rt_body")
    c = C(); c.noise((34, 37, 45), 2, rnd); c.frame(0, 0, 15, 15, (22, 24, 30))
    for i, x in enumerate((2, 4, 6, 8, 10, 12)):
        col = RGB[(i + 3) % len(RGB)]; c.rect(x, 6, x, 9, col)
    c.save("block", "rt_front")
    c = C(); c.noise((30, 33, 41), 2, rnd); c.frame(0, 0, 15, 15, (22, 24, 30))
    for k in range(0, 7):                       # formato hexagonal de ventilacao
        c.line(3 + k, 3, 3 + k, 12, (14, 15, 19)) if k % 2 == 0 else None
    c.rect(11, 11, 13, 12, (150, 90, 255)); c.set(12, 2, (255, 64, 96)); c.save("block", "rt_top")
    c = C(); c.noise((30, 33, 41), 2, rnd)
    for i, x in enumerate((2, 5, 8, 11)): c.rect(x, 5, x + 1, 9, (10, 10, 12)); c.rect(x, 11, x + 1, 12, (200, 170, 70))
    c.save("block", "rt_back")
    c = C(); c.rect(0, 0, 15, 15, (18, 19, 24)); c.rect(7, 0, 8, 15, (60, 66, 80)); c.save("block", "rt_antenna")
    c = C()   # icone do item
    c.rect(2, 11, 13, 13, (34, 37, 45)); c.rect(3, 12, 12, 12, (76, 255, 120))
    for x in (3, 6, 9, 12): c.line(x, 11, x + (-1 if x < 8 else 1), 2, (60, 66, 80))
    c.save("item", "router")


def chair():
    red, red2 = (214, 40, 60), (150, 24, 40)
    c = C(); c.noise(red, 4, rnd); c.frame(0, 0, 15, 15, red2)
    for x in range(2, 14, 4): c.rect(x, 1, x, 14, red2)
    c.save("block", "ch_fabric")
    c = C(); c.noise((26, 28, 34), 3, rnd); c.frame(0, 0, 15, 15, (16, 17, 21)); c.save("block", "ch_black")
    c = C(); c.noise((26, 28, 34), 3, rnd)
    for y in range(0, 16, 3): c.rect(1, y, 14, y, (40, 43, 52))      # costura
    c.rect(7, 2, 8, 13, red); c.save("block", "ch_back")
    c = C(); c.rect(0, 0, 15, 15, (140, 146, 160)); c.frame(0, 0, 15, 15, (96, 102, 116)); c.save("block", "ch_metal")
    c = C()   # icone
    c.rect(5, 1, 10, 7, (26, 28, 34)); c.rect(7, 2, 8, 6, red); c.rect(3, 7, 12, 9, red); c.rect(7, 9, 8, 12, (140, 146, 160))
    c.line(3, 13, 12, 13, (60, 66, 80)); c.set(3, 14, (26, 28, 34)); c.set(12, 14, (26, 28, 34)); c.set(7, 14, (26, 28, 34))
    c.save("item", "chair")


def antenna():
    c = C(); c.noise((120, 126, 140), 4, rnd); c.frame(0, 0, 15, 15, (84, 90, 104)); c.save("block", "an_base")
    c = C(bg=(0, 0, 0, 0))                                       # treliça (recortada)
    for y in range(0, 16, 4):
        c.line(1, y, 14, y + 4, (196, 200, 210)); c.line(14, y, 1, y + 4, (196, 200, 210))
    c.rect(0, 0, 1, 15, (160, 166, 180)); c.rect(14, 0, 15, 15, (160, 166, 180)); c.save("block", "an_lattice")
    c = C(); c.rect(0, 0, 15, 15, (232, 236, 242)); c.frame(0, 0, 15, 15, (170, 176, 190))
    for y in (3, 6, 9, 12): c.rect(3, y, 12, y, (200, 206, 216))
    c.save("block", "an_panel")
    c = C(); c.rect(0, 0, 15, 15, (255, 70, 70)); c.frame(0, 0, 15, 15, (190, 40, 40)); c.save("block", "an_beacon")
    c = C()   # icone
    c.rect(7, 4, 8, 14, (170, 176, 190)); c.rect(5, 14, 10, 14, (110, 116, 130))
    c.rect(4, 3, 5, 7, (232, 236, 242)); c.rect(10, 3, 11, 7, (232, 236, 242)); c.rect(7, 1, 8, 2, (255, 70, 70))
    for r in (3, 5): c.line(2, 8 - r // 3, 2, 8 + r // 3, (64, 200, 255)); c.line(13, 8 - r // 3, 13, 8 + r // 3, (64, 200, 255))
    c.save("item", "cell_antenna")


def boards():
    def pcb(base, accent):
        c = C(); c.rect(1, 2, 14, 13, base); c.frame(1, 2, 14, 13, tuple(int(v * 0.6) for v in base))
        for x in range(2, 14, 3): c.rect(x, 14, x, 15, (200, 170, 70))      # contatos dourados
        return c
    c = pcb((30, 120, 70), None)               # computacao: chip grande + 4 slots de RAM
    c.rect(3, 4, 7, 8, (20, 22, 26)); c.rect(4, 5, 6, 7, (90, 96, 110))
    for x in (9, 10, 11, 12): c.rect(x, 3, x, 10, (210, 214, 224)); c.set(x, 4, (60, 66, 78))
    c.save("item", "server_board_compute")
    c = pcb((24, 40, 96), None)                # grafica: ventoinha + chip
    c.disc(6.5, 7.5, 3.5, (20, 22, 26)); c.disc(6.5, 7.5, 1.5, (120, 126, 140)); c.rect(10, 4, 13, 9, (90, 96, 110))
    c.rect(10, 11, 13, 11, (255, 64, 96)); c.save("item", "server_board_graphics")
    c = pcb((20, 110, 120), None)              # enlace: portas de rede
    for x in (3, 7, 11): c.rect(x, 4, x + 2, 7, (20, 22, 26)); c.rect(x + 1, 5, x + 1, 6, (76, 255, 120))
    c.line(3, 10, 12, 10, (230, 230, 240)); c.line(3, 11, 12, 11, (150, 90, 255)); c.save("item", "server_board_link")
    # SIM
    c = C(); c.rect(4, 2, 12, 14, (214, 218, 226)); c.set(4, 2, (0, 0, 0, 0)); c.set(5, 2, (0, 0, 0, 0)); c.set(4, 3, (0, 0, 0, 0))
    c.frame(4, 2, 12, 14, (150, 156, 170)); c.rect(6, 6, 10, 11, (214, 170, 60)); c.frame(6, 6, 10, 11, (150, 110, 30))
    c.line(8, 6, 8, 11, (150, 110, 30)); c.line(6, 8, 10, 8, (150, 110, 30)); c.save("item", "sim_card")
    # silhueta das placas para a GUI
    s = C(); s.rect(2, 4, 13, 11, (110, 110, 110)); s.frame(2, 4, 13, 11, (70, 70, 70))
    for x in range(3, 13, 2): s.rect(x, 12, x, 14, (90, 90, 90))
    s.rect(4, 6, 6, 9, (80, 80, 80)); s.save("gui", "icon_board")


def phone():
    c = C()
    c.rect(4, 0, 11, 15, (22, 24, 30)); c.frame(4, 0, 11, 15, (60, 66, 80))
    c.rect(5, 2, 10, 13, (24, 70, 130)); c.rect(5, 2, 10, 5, (60, 120, 200)); c.rect(7, 8, 8, 9, (210, 230, 255))
    c.rect(6, 11, 9, 11, (255, 255, 255)); c.rect(7, 1, 8, 1, (70, 76, 90)); c.save("item", "phone")


if __name__ == "__main__":
    laptop(); printer(); router(); chair(); antenna(); boards(); phone()
    print("texturas ok")
