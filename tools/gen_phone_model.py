#!/usr/bin/env python3
"""Gera o modelo 3D do celular (item): frente = tela, costas = modulo de cameras. Tudo desenhado por codigo.
Uso: python3 tools/gen_phone_model.py   (precisa de Pillow)"""
import json, math, os, random
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src/main/resources/assets/neocomputers")
NS = "neocomputers"
rnd = random.Random(77)

def rr_mask(w, h, r):
    m = Image.new("L", (w, h), 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, w - 1, h - 1), radius=r, fill=255)
    return m

def vgrad(w, h, top, bot):
    im = Image.new("RGBA", (w, h))
    px = im.load()
    for y in range(h):
        t = y / max(1, h - 1)
        c = tuple(int(top[i] + (bot[i] - top[i]) * t) for i in range(3)) + (255,)
        for x in range(w): px[x, y] = c
    return im

DIG = {"0": "111101101101111", "1": "010110010010111", "2": "111001111100111", "3": "111001111001111", "4": "101101111001001",
       "5": "111100111001111", "6": "111100111101111", "7": "111001001001001", "8": "111101111101111", "9": "111101111001111", ":": "000010000010000"}

def digits(d, s, x, y, c, sc=1):
    for ch in s:
        g = DIG[ch]
        for i in range(15):
            if g[i] == "1": d.rectangle((x + (i % 3) * sc, y + (i // 3) * sc, x + (i % 3) * sc + sc - 1, y + (i // 3) * sc + sc - 1), fill=c)
        x += 4 * sc

def front():
    W, H = 32, 64
    body = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    body.paste(Image.new("RGBA", (W, H), (8, 9, 12, 255)), (0, 0), rr_mask(W, H, 4))
    sw, sh = W - 4, H - 4
    scr = vgrad(sw, sh, (36, 68, 150), (8, 12, 30))
    d = ImageDraw.Draw(scr)
    for yy in range(sh):                              # brilho suave no canto
        for xx in range(sw):
            dd = math.hypot(xx - sw * 0.8, yy - sh * 0.25)
            if dd < 14:
                r, g, b, a = scr.getpixel((xx, yy)); k = (1 - dd / 14) * 0.35
                scr.putpixel((xx, yy), (int(r + (110 - r) * k), int(g + (160 - g) * k), int(b + (255 - b) * k), 255))
    d.rectangle((0, 0, sw - 1, 5), fill=(6, 8, 14, 150))                       # barra de status
    for i in range(3): d.rectangle((sw - 12 + i * 3, 4 - i, sw - 11 + i * 3, 4), fill=(235, 240, 250, 255))  # sinal
    d.rectangle((sw - 4, 2, sw - 2, 4), outline=(235, 240, 250, 255))                                             # bateria
    digits(d, "12", (sw - 14) // 2, 9, (255, 255, 255, 255), 2)                # relogio grande (hora / minuto)
    digits(d, "30", (sw - 14) // 2, 21, (120, 175, 255, 255), 2)
    cols = [(61, 165, 255), (47, 191, 113), (255, 159, 28), (142, 107, 255), (255, 92, 138), (255, 200, 61)]
    for i, c in enumerate(cols):                                                # icones de apps
        cx, cy = 2 + (i % 3) * 8, 34 + (i // 3) * 8
        rm = rr_mask(6, 6, 2); scr.paste(Image.new("RGBA", (6, 6), c + (255,)), (cx, cy), rm)
    dock = (22, 22, 30, 255)
    d.rounded_rectangle((1, sh - 11, sw - 2, sh - 3), radius=2, fill=(255, 255, 255, 40))
    for i in range(4):
        cx = 3 + i * 6
        scr.paste(Image.new("RGBA", (4, 5), cols[(i * 2) % 6] + (255,)), (cx, sh - 10), rr_mask(4, 5, 1))
    d.rectangle((sw // 2 - 4, sh - 2, sw // 2 + 3, sh - 2), fill=(235, 240, 250, 255))   # barra inferior
    d.ellipse((sw // 2 - 1, 1, sw // 2 + 1, 3), fill=(0, 0, 0, 255), outline=(40, 44, 56, 255))   # camera frontal (furo)
    body.paste(scr, (2, 2), rr_mask(sw, sh, 3))
    return body

def back():
    W, H = 16, 32
    g = vgrad(W, H, (74, 56, 150), (22, 16, 54))
    px = g.load()
    for y in range(H):
        for x in range(W):
            dd = (x - y * 0.5) / 16.0
            r, gg, b, a = px[x, y]
            if -0.1 < dd < 0.12: px[x, y] = (min(255, r + 22), min(255, gg + 22), min(255, b + 30), 255)
    d = ImageDraw.Draw(g)
    for yy in range(21, 27):                                                      # logo espelhado
        for xx in range(5, 11):
            if math.hypot(xx - 7.5, yy - 23.5) < 2.7: px[xx, yy] = (214, 220, 235, 255)
    out = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    out.paste(g, (0, 0), rr_mask(W, H, 2))
    return out

def frame():
    im = Image.new("RGBA", (16, 16)); px = im.load()
    for y in range(16):
        off = rnd.randint(-5, 5)
        for x in range(16):
            v = 168 + off + rnd.randint(-2, 2)
            px[x, y] = (v, v + 2, v + 8, 255)
    return im

def cam():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    body = Image.new("RGBA", (16, 16), (16, 17, 22, 255))
    im.paste(body, (0, 0), rr_mask(16, 16, 4))
    d = ImageDraw.Draw(im)
    def lens(cx, cy, r):
        d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=(150, 156, 170, 255))
        d.ellipse((cx - r + 1, cy - r + 1, cx + r - 1, cy + r - 1), fill=(10, 14, 28, 255))
        d.ellipse((cx - r + 2, cy - r + 2, cx + r - 2, cy + r - 2), fill=(28, 44, 96, 255))
        d.point((cx - 1, cy - 1), fill=(190, 210, 255, 255))
    lens(5, 5, 3); lens(5, 11, 3); lens(11, 8, 2)
    d.rectangle((10, 3, 12, 4), fill=(255, 236, 170, 255))                        # flash
    return im

def box(frm, to, faces):
    return {"from": frm, "to": to, "faces": {k: {"uv": [0, 0, 16, 16], "texture": "#" + v} for k, v in faces.items()}}

def main():
    d = os.path.join(RES, "textures/item"); os.makedirs(d, exist_ok=True)
    front().save(os.path.join(d, "phone_front.png"))
    back().save(os.path.join(d, "phone_back.png"))
    frame().save(os.path.join(d, "phone_frame.png"))
    cam().save(os.path.join(d, "phone_cam.png"))
    side = dict(east="frame", west="frame", up="frame", down="frame")
    els = [
        box([4.6, 1.2, 7.55], [11.4, 14.8, 8.45], dict(south="front", north="back", **side)),
        box([5.1, 11.0, 7.2], [8.9, 14.4, 7.55], dict(north="cam", south="frame", **side)),
        box([11.4, 9.2, 7.85], [11.62, 10.8, 8.2], {k: "frame" for k in ("north", "south", "east", "up", "down")}),
        box([11.4, 11.5, 7.85], [11.62, 13.1, 8.2], {k: "frame" for k in ("north", "south", "east", "up", "down")}),
    ]
    model = {
        "gui_light": "front",
        "textures": {"front": "%s:item/phone_front" % NS, "back": "%s:item/phone_back" % NS, "frame": "%s:item/phone_frame" % NS,
                     "cam": "%s:item/phone_cam" % NS, "particle": "%s:item/phone_frame" % NS},
        "elements": els,
        "display": {
            "gui": {"rotation": [8, -26, 0], "translation": [0, -0.5, 0], "scale": [1.05, 1.05, 1.05]},
            "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.6, 0.6, 0.6]},
            "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1.0, 1.0, 1.0]},
            "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 3, 1], "scale": [0.6, 0.6, 0.6]},
            "thirdperson_lefthand": {"rotation": [0, 0, 0], "translation": [0, 3, 1], "scale": [0.6, 0.6, 0.6]},
            "firstperson_righthand": {"rotation": [10, -18, -4], "translation": [1.5, 0.5, 1], "scale": [0.85, 0.85, 0.85]},
            "firstperson_lefthand": {"rotation": [10, 18, 4], "translation": [-1.5, 0.5, 1], "scale": [0.85, 0.85, 0.85]},
        },
    }
    f = os.path.join(RES, "models/item/phone.json"); os.makedirs(os.path.dirname(f), exist_ok=True)
    with open(f, "w") as fh: json.dump(model, fh, indent=1); fh.write("\n")
    print("ok")

main()
