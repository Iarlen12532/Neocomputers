#!/usr/bin/env python3
"""Converte os modelos de notebook (tools/laptop_models/*.json, formato antigo do Model Creator) para o formato do
Minecraft 1.21, desenha as texturas proprias de cada notebook e gera LaptopModel.java (posicao da tela de cada modelo).
Uso: python3 tools/gen_laptops.py   (precisa de Pillow)"""
import json, math, os, random
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "tools/laptop_models")
RES = os.path.join(ROOT, "src/main/resources/assets/neocomputers")
JAVA = os.path.join(ROOT, "src/main/java/com/neocomputers/core/block/LaptopModel.java")
NS = "neocomputers"
rnd = random.Random(1212)

# ------------------------------------------------------------------ texturas
def clamp(v): return max(0, min(255, int(v)))
def mul(c, f): return tuple(clamp(v * f) for v in c[:3])
def add(c, d): return tuple(clamp(v + d) for v in c[:3])

def new(c=(0, 0, 0)):
    return Image.new("RGBA", (16, 16), tuple(c) + (255,))

def flat(c, noise=0):
    im = new(c); px = im.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = add(c, rnd.randint(-noise, noise)) + (255,) if noise else tuple(c) + (255,)
    return im

def brushed(c, amp=6, noise=2):
    im = new(c); px = im.load()
    for y in range(16):
        off = rnd.randint(-amp, amp)
        for x in range(16):
            px[x, y] = add(c, off + rnd.randint(-noise, noise)) + (255,)
    return im

def carbon(c=(30, 31, 35)):
    im = new(c); px = im.load()
    for y in range(16):
        for x in range(16):
            a = ((x // 2) + (y // 2)) % 2
            d = 10 if a else -6
            d += 5 if (x % 2 == 0 and y % 2 == 0) else 0
            px[x, y] = add(c, d) + (255,)
    return im

def keycap(c, hi=1.28, lo=0.62):
    im = new(mul(c, 0.9)); px = im.load()
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            inner = 2 <= x <= 13 and 2 <= y <= 13
            col = mul(c, lo) if edge else (c if inner else mul(c, 0.85))
            if x == 1 and 1 <= y <= 14 or y == 1 and 1 <= x <= 14: col = mul(c, hi)
            px[x, y] = col + (255,)
    return im

def gloss(c):                     # quadrado de interface com brilho no topo
    im = new(c); px = im.load()
    for y in range(16):
        for x in range(16):
            k = 1.18 if y <= 2 else (0.82 if y >= 13 else 1.0)
            if x in (0, 15): k *= 0.88
            px[x, y] = mul(c, k) + (255,)
    return im

def vgrad(top, bot, sheen=False, scan=False):
    im = new(top); px = im.load()
    for y in range(16):
        t = y / 15
        for x in range(16):
            c = tuple(top[i] + (bot[i] - top[i]) * t for i in range(3))
            if sheen:
                d = (x - y) / 16.0
                if -0.18 < d < 0.1: c = tuple(v + 14 for v in c)
            if scan and y % 2 == 1: c = tuple(v * 0.82 for v in c)
            px[x, y] = tuple(clamp(v) for v in c) + (255,)
    return im

def screen(c1, c2, glow=None, scan=False):
    im = vgrad(c1, c2, sheen=True, scan=scan); px = im.load()
    if glow:
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - 11, y - 5)
                if d < 7:
                    k = (1 - d / 7) * 0.55
                    r, g, b, _ = px[x, y]
                    px[x, y] = (clamp(r + (glow[0] - r) * k), clamp(g + (glow[1] - g) * k), clamp(b + (glow[2] - b) * k), 255)
    return im

def rgbstrip():
    im = new((0, 0, 0)); px = im.load()
    for x in range(16):
        t = x / 15
        c = (int(70 + 185 * t), int(220 - 170 * t), 255)
        for y in range(16): px[x, y] = c + (255,)
    return im

def lens():
    im = new((8, 10, 18)); px = im.load()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d < 5: px[x, y] = (22, 30, 58, 255)
            if d < 2.2: px[x, y] = (60, 90, 150, 255)
    return im

def ball():
    im = new((18, 18, 20)); px = im.load()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 5, y - 5)
            px[x, y] = add((22, 22, 25), max(0, 60 - d * 7)) + (255,)
    return im

def mirror(c=(215, 218, 224)):
    im = new(c); px = im.load()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            px[x, y] = add(c, 28 - d * 2.4) + (255,)
    return im

M = {}
def build_materials():
    M["black"] = flat((22, 23, 27), 2)
    M["black_soft"] = flat((38, 39, 43), 2)
    M["glass"] = vgrad((10, 11, 14), (20, 22, 28))
    M["hinge"] = brushed((70, 73, 80), 8, 2)
    M["hinge_light"] = brushed((150, 154, 162), 8, 2)
    M["alu"] = brushed((200, 203, 209), 5, 2)
    M["alu_dark"] = brushed((120, 124, 132), 5, 2)
    M["alu_light"] = brushed((214, 217, 222), 4, 2)
    M["gm_body"] = brushed((46, 49, 60), 5, 2)
    M["carbon"] = carbon()
    M["basic_body"] = brushed((92, 96, 104), 4, 2)
    M["beige"] = flat((214, 205, 182), 3)
    M["beige_dk"] = flat((176, 167, 145), 3)
    M["bezel_gray"] = flat((112, 109, 100), 3)
    M["beige_btn"] = keycap((190, 182, 160))
    M["key_black"] = keycap((32, 33, 38))
    M["key_dark"] = keycap((44, 46, 54))
    M["key_chrome"] = keycap((58, 60, 66))
    M["key_light"] = keycap((226, 228, 232))
    M["key_silver"] = keycap((176, 180, 188))
    M["key_beige"] = keycap((204, 196, 172), 1.2, 0.7)
    M["key_beige_dk"] = keycap((160, 152, 130), 1.2, 0.7)
    M["key_white"] = keycap((236, 238, 244))
    M["pad_dark"] = vgrad((36, 38, 46), (28, 30, 36))
    M["pad_silver"] = vgrad((190, 193, 200), (172, 175, 183))
    M["pad_light"] = vgrad((226, 228, 232), (208, 210, 216))
    M["tid"] = keycap((70, 72, 78))
    M["lens"] = lens()
    M["ball"] = ball()
    M["mirror"] = mirror()
    M["rgb"] = rgbstrip()
    M["gm_logo"] = flat((255, 70, 70), 8)
    M["tp_gray"] = keycap((120, 122, 128))
    M["tp_red"] = gloss((205, 28, 28))
    M["term_green"] = gloss((80, 235, 120))
    M["ui_bar"] = vgrad((244, 246, 249), (226, 229, 235))
    M["ui_bar_dk"] = vgrad((196, 200, 208), (176, 180, 190))
    for n, c in {"red": (235, 87, 87), "org": (255, 159, 67), "yel": (254, 202, 87), "grn": (72, 207, 116),
                 "cya": (34, 211, 238), "blu": (59, 130, 246), "pur": (139, 92, 246), "mag": (236, 72, 153)}.items():
        M["ui_" + n] = gloss(c)
        M["neon_" + n] = keycap(c, 1.35, 0.55)
    M["scr_gaming"] = screen((18, 8, 40), (4, 2, 14), (170, 40, 220))
    M["scr_pro"] = screen((20, 40, 120), (8, 10, 40), (120, 90, 255))
    M["scr_ultra"] = screen((60, 22, 24), (12, 8, 18), (255, 150, 60))
    M["scr_business"] = screen((10, 40, 110), (4, 12, 40), (60, 150, 255))
    M["scr_chrome"] = screen((120, 180, 245), (220, 236, 252), (255, 255, 255))
    M["scr_retro"] = screen((6, 40, 18), (2, 16, 8), (60, 255, 110), scan=True)
    M["scr_basic"] = screen((14, 50, 66), (6, 16, 28), (80, 210, 220))

def save_materials():
    d = os.path.join(RES, "textures/block"); os.makedirs(d, exist_ok=True)
    for n, im in M.items():
        im.save(os.path.join(d, "lp_%s.png" % n))

# ------------------------------------------------------------------ modelos
C_MAP = {k: "ui_" + k[2:] for k in ("c_red", "c_org", "c_yel", "c_grn", "c_cya", "c_blu", "c_pur")}
COMMON = {**C_MAP, "bar": "ui_bar", "bar_dk": "ui_bar_dk", "dark": "black", "bezel": "glass", "hing": "hinge", "txt": "term_green"}
MODELS = {
    # id do bloco, arquivo, nome pt-BR, tela (largura, altura, memoria KB), texturas
    "gaming_laptop": dict(block="compact_computer", enum="GAMING", name_pt="Notebook Gamer", name_en="Gaming Laptop", mem=1024, w=640, h=400,
        map={**COMMON, "body": "gm_body", "key": "key_dark", "glow": "rgb", "pad": "pad_dark", "rim": "gm_body", "logo": "gm_logo", "white": "key_white",
             "c_red": "neon_red", "c_org": "neon_org", "c_yel": "neon_yel", "c_grn": "neon_grn", "c_cya": "neon_cya", "c_blu": "neon_blu",
             "c_pur": "neon_pur", "c_mag": "neon_mag", "screen": "scr_gaming", "hing": "hinge"}),
    "macbook_pro": dict(block="laptop_pro", enum="PRO", name_pt="Notebook Pro", name_en="Pro Laptop", mem=1024, w=480, h=300,
        map={**COMMON, "body": "alu", "key": "key_black", "tid": "tid", "rim": "alu_dark", "pad": "pad_silver", "hing": "hinge_light",
             "lens": "lens", "logo": "mirror", "screen": "scr_pro"}),
    "ultrabook_xps": dict(block="laptop_ultra", enum="ULTRA", name_pt="Ultrabook", name_en="Ultrabook", mem=1024, w=320, h=200,
        map={**COMMON, "body": "alu_light", "key": "key_black", "carbon": "carbon", "pwr": "key_silver", "rim": "alu", "pad": "pad_dark",
             "hing": "hinge", "logo": "alu_dark", "screen": "scr_ultra"}),
    "thinkpad": dict(block="laptop_business", enum="BUSINESS", name_pt="Notebook Executivo", name_en="Business Laptop", mem=512, w=320, h=200,
        map={**COMMON, "body": "black_soft", "key": "key_black", "gray": "tp_gray", "red": "tp_red", "pad": "pad_dark", "rim": "black_soft",
             "screen": "scr_business"}),
    "chromebook": dict(block="laptop_chrome", enum="CLOUD", name_pt="Notebook Nuvem", name_en="Cloud Laptop", mem=512, w=240, h=150,
        map={**COMMON, "body": "alu_light", "key": "key_chrome", "keyside": "key_chrome", "light": "key_light", "rim": "alu_dark", "pad": "pad_light",
             "screen": "scr_chrome"}),
    "retro_laptop": dict(block="laptop_retro", enum="RETRO", name_pt="Notebook Retro", name_en="Retro Laptop", mem=256, w=160, h=100,
        map={**COMMON, "body": "beige", "key": "key_beige", "mod": "key_beige_dk", "rim": "beige_dk", "ball": "ball", "btn": "beige_btn",
             "bezel": "bezel_gray", "screen": "scr_retro", "hing": "beige_dk"}),
    "basic_laptop": dict(block="laptop_basic", enum="BASIC", name_pt="Notebook Basico", name_en="Basic Laptop", mem=256, w=160, h=100,
        map={"0": "basic_body", "1": "black", "2": "key_dark"}, screen_mat="scr_basic"),
}
GLOW_NAMES = ("led", "rgb", "display", "logo_main", "logo_wing", "hud_")
PIVOT = (8.0, 0.5, 3.5)
ANGLE = -22.5

def w(path, data):
    f = os.path.join(RES, path); os.makedirs(os.path.dirname(f), exist_ok=True)
    with open(f, "w") as fh:
        json.dump(data, fh, indent=1); fh.write("\n")

def rot_pt(y, z):
    a = math.radians(ANGLE); dy, dz = y - PIVOT[1], z - PIVOT[2]
    return PIVOT[1] + dy * math.cos(a) - dz * math.sin(a), PIVOT[2] + dy * math.sin(a) + dz * math.cos(a)

def convert(fname, cfg):
    d = json.load(open(os.path.join(SRC, fname + ".json")))
    tmap = cfg["map"]
    used = {}
    elems = d["elements"]
    # janela de tela
    disp = None
    for e in elems:
        if e.get("name") in ("display", "screen_3"): disp = e
    for e in elems:
        glow = any(g in (e.get("name") or "") for g in GLOW_NAMES)
        for fn, face in e["faces"].items():
            key = face["texture"].lstrip("#")
            if fname == "basic_laptop" and e is disp:
                mat = cfg["screen_mat"]; tk = "scr"
            else:
                mat = tmap.get(key)
                tk = key
                if mat is None:
                    raise SystemExit("textura sem mapa: %s / %s" % (fname, key))
            used["t_" + tk] = mat
            face["texture"] = "#t_" + tk
            face["uv"] = [0, 0, 16, 16]
            if glow: face["neoforge_data"] = {"block_light": 15, "sky_light": 15}
    d["textures"] = {k: "%s:block/lp_%s" % (NS, v) for k, v in used.items()}
    first = next(iter(used.values()))
    d["textures"]["particle"] = "%s:block/lp_%s" % (NS, first)
    out = {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": d["textures"], "elements": elems, "display": d["display"]}
    # janela da tela: retangulo do 'display' e z do ultimo elemento por cima
    fx0, fy0, fz0 = disp["from"]; fx1, fy1, fz1 = disp["to"]
    zmax = fz1
    for e in elems:
        if "rotation" not in e or e["name"] in ("lid_back", "screen_1", "screen_2", "hinge", "hinge_center", "hinge_left", "hinge_right"): continue
        if e["from"][0] < fx1 and e["to"][0] > fx0 and e["from"][1] < fy1 and e["to"][1] > fy0 and e["from"][2] >= fz0 - 0.01:
            zmax = max(zmax, e["to"][2])
    # caixas de colisao (modelo olhando para o sul) -> giradas 180 para o padrao "norte" do ShapeUtil
    base = next(e for e in elems if e["name"] == "base")
    top = max(e["to"][1] for e in elems if "rotation" not in e)
    bx = [base["from"][0], 0.0, base["from"][2], base["to"][0], top, base["to"][2]]
    lid_pts = []
    for e in elems:
        r = e.get("rotation")
        if r and r["axis"] == "x" and r["angle"] == ANGLE:
            for y in (e["from"][1], e["to"][1]):
                for z in (e["from"][2], e["to"][2]):
                    lid_pts.append(rot_pt(y, z))
    ly0 = min(p[0] for p in lid_pts); ly1 = max(p[0] for p in lid_pts)
    lz0 = min(p[1] for p in lid_pts); lz1 = max(p[1] for p in lid_pts)
    lx0 = min(e["from"][0] for e in elems if e["name"] == "lid_back" or e["name"] == "screen_2")
    lx1 = max(e["to"][0] for e in elems if e["name"] == "lid_back" or e["name"] == "screen_2")
    lid = [lx0, max(0.0, ly0), lz0, lx1, ly1, lz1]
    def cl(v): return max(0.0, min(16.0, v))
    def flip(b): return [round(cl(16 - b[3]), 3), round(cl(b[1]), 3), round(cl(16 - b[5]), 3), round(cl(16 - b[0]), 3), round(cl(b[4]), 3), round(cl(16 - b[2]), 3)]
    return out, dict(x0=fx0, y0=fy0, x1=fx1, y1=fy1, z=round(zmax + 0.02, 3), boxes=[flip(bx), flip(lid)])

def hstate(name):
    v = {}
    for f, y in (("south", 0), ("west", 90), ("north", 180), ("east", 270)):
        v["facing=" + f] = {"model": "%s:block/%s" % (NS, name)} | ({"y": y} if y else {})
    return {"variants": v}

def main():
    build_materials(); save_materials()
    ent = []
    for fname, cfg in MODELS.items():
        model, scr = convert(fname, cfg)
        for tex in model["textures"].values():
            pass
        if fname == "basic_laptop":
            pass
        w("models/block/%s.json" % cfg["block"], model)
        w("blockstates/%s.json" % cfg["block"], hstate(cfg["block"]))
        w("models/item/%s.json" % cfg["block"], {"parent": "%s:block/%s" % (NS, cfg["block"])})
        bx = ", ".join("{%s}" % ", ".join("%sD" % b for b in box) for box in scr["boxes"])
        ent.append('    %s("%s", "%s", %d, %d, %d, %sf, %sf, %sf, %sf, %sf, new double[][] {%s})' % (
            cfg["enum"], cfg["block"], cfg["name_pt"], cfg["mem"], cfg["w"], cfg["h"], scr["x0"], scr["y0"], scr["x1"], scr["y1"], scr["z"], bx))
    src = '''package com.neocomputers.core.block;

/** GERADO por tools/gen_laptops.py - nao edite a mao. Um item por modelo de notebook: memoria, resolucao e posicao da tela. */
public enum LaptopModel {
%s;

    public static final float PIVOT_Y = %sf, PIVOT_Z = %sf, LID_ANGLE = %sf;

    public final String blockId, title;
    public final int memoryKb, maxW, maxH;
    /** Retangulo da tela na tampa (pixels do modelo, antes de inclinar) e o z da frente da tampa. */
    public final float sx0, sy0, sx1, sy1, sz;
    /** Caixas de colisao no padrao "norte" do ShapeUtil. */
    public final double[][] boxes;

    LaptopModel(String blockId, String title, int memoryKb, int maxW, int maxH, float sx0, float sy0, float sx1, float sy1, float sz, double[][] boxes) {
        this.blockId = blockId; this.title = title; this.memoryKb = memoryKb; this.maxW = maxW; this.maxH = maxH;
        this.sx0 = sx0; this.sy0 = sy0; this.sx1 = sx1; this.sy1 = sy1; this.sz = sz; this.boxes = boxes;
    }
}
''' % (",\n".join(ent), PIVOT[1], PIVOT[2], ANGLE)
    open(JAVA, "w").write(src)
    print("ok:", len(MODELS), "modelos,", len(M), "texturas")

main()
