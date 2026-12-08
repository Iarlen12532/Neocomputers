#!/usr/bin/env python3
"""Gera modelos/blockstates JSON estaticos (notebook gamer, impressora alta, cadeira gamer, roteador, antena,
servidor e refrigerador). Todos os desenhos sao originais deste projeto; o corpo do rack (server.json) vem do
Create: Datacenter (MIT) via a porta feita em 5b. Uso: python3 tools/gen_models.py"""
import json, os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src/main/resources/assets/neocomputers")
NS = "neocomputers"


def w(path, data):
    f = os.path.join(RES, path)
    os.makedirs(os.path.dirname(f), exist_ok=True)
    with open(f, "w") as fh:
        json.dump(data, fh, indent=1)
        fh.write("\n")


def box(frm, to, tx, rot=None, only=None):
    faces = {}
    for d in ("north", "south", "east", "west", "up", "down"):
        if only and d not in only:
            continue
        t = tx if isinstance(tx, str) else tx.get(d, tx.get("all"))
        if t:
            faces[d] = {"texture": "#" + t}
    e = {"from": list(frm), "to": list(to), "faces": faces}
    if rot:
        e["rotation"] = {"origin": list(rot[0]), "axis": rot[1], "angle": rot[2]}
    return e


def model(textures, elements, **extra):
    d = {"parent": "minecraft:block/block", "ambientocclusion": False,
         "textures": {k: (f"{NS}:block/{v}" if ":" not in v else v) for k, v in textures.items()}, "elements": elements}
    d.update(extra)
    return d


def hstate(name):
    v = {}
    for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        v[f"facing={f}"] = {"model": f"{NS}:block/{name}"} | ({"y": y} if y else {})
    return {"variants": v}


def item_of(name, gen=None):
    if gen:
        w(f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:{gen}"}})
    else:
        w(f"models/item/{name}.json", {"parent": f"{NS}:block/{name}"})


# ------------------------------------------------------------------ servidor e refrigerador
v = {}
for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
    for o in ("false", "true"):
        v[f"facing={f},open={o}"] = {"model": f"{NS}:block/server"} | ({"y": y} if y else {})
w("blockstates/server.json", {"variants": v})
w("models/item/server.json", {"parent": f"{NS}:block/server_closed"})
w("blockstates/cooler.json", {"variants": {"": {"model": f"{NS}:block/cooler"}}})
w("models/block/cooler.json", {"parent": "minecraft:block/cube_bottom_top",
  "textures": {"top": f"{NS}:block/cooler_top", "bottom": f"{NS}:block/cooler_top", "side": f"{NS}:block/cooler_side"}})
item_of("cooler")
item_of("data_cable", "block/data_cable")

# ------------------------------------------------------------------ notebook gamer (frente = norte; tela inclinada 22,5 graus)
t = {"deck": "lap_deck", "front": "lap_front", "rear": "lap_rear", "side": "lap_side", "dark": "lap_dark",
     "bezel": "lap_bezel", "lid": "lap_lid", "particle": "lap_dark"}
els = [
    box((1, 0.3, 1.5), (15, 1.4, 10.6), {"up": "deck", "north": "front", "east": "side", "west": "side", "all": "dark"}),
    box((1.4, 0, 2), (3, 0.3, 3.6), "dark"), box((13, 0, 2), (14.6, 0.3, 3.6), "dark"),
    box((1.4, 0, 8.6), (3, 0.3, 10.2), "dark"), box((13, 0, 8.6), (14.6, 0.3, 10.2), "dark"),
    box((2, 0.4, 10.6), (14, 1.9, 11.7), {"south": "rear", "all": "dark"}),
    box((1, 1.4, 10.6), (15, 11.8, 11.4), {"north": "bezel", "south": "lid", "all": "dark"}, ((8, 1.4, 10.6), "x", 22.5)),
]
w("models/block/compact_computer.json", model(t, els))
w("blockstates/compact_computer.json", hstate("compact_computer"))
item_of("compact_computer")

# ------------------------------------------------------------------ impressora multifuncional (2 blocos de altura)
t = {"body": "pr_body", "dark": "pr_dark", "cab": "pr_cabinet", "upf": "pr_upper", "scan": "pr_scanner",
     "panel": "pr_panel", "paper": "pr_paper", "particle": "pr_body"}
low = [
    box((1, 1, 2), (15, 16, 14), {"north": "cab", "down": "dark", "all": "body"}),
    box((1.4, 0, 2.4), (3.4, 1, 4.4), "dark"), box((12.6, 0, 2.4), (14.6, 1, 4.4), "dark"),
    box((1.4, 0, 11.6), (3.4, 1, 13.6), "dark"), box((12.6, 0, 11.6), (14.6, 1, 13.6), "dark"),
]
up = [
    box((1, 0, 2), (15, 8, 14), {"north": "upf", "all": "body"}),
    box((0.6, 8, 1.6), (15.4, 10, 14.4), {"up": "scan", "all": "body"}),
    box((2, 8.2, 14.4), (14, 9.8, 15), "dark"),
    box((8, 8.2, 0.2), (15.2, 9.6, 2.8), {"up": "panel", "all": "dark"}, ((11.6, 8.2, 1.5), "x", -22.5)),
    box((3, 2.6, 0.3), (13, 3.2, 2), "dark"),
    box((4, 3.2, 0.5), (12, 3.4, 2), {"up": "paper", "all": "paper"}),
]
w("models/block/printer_lower.json", model(t, low))
w("models/block/printer_upper.json", model(t, up))
pv = {}
for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
    for half in ("lower", "upper"):
        pv[f"facing={f},half={half}"] = {"model": f"{NS}:block/printer_{half}"} | ({"y": y} if y else {})
w("blockstates/printer.json", {"variants": pv})
item_of("printer", "item/printer")

# ------------------------------------------------------------------ cadeira gamer
t = {"fab": "ch_fabric", "blk": "ch_black", "bak": "ch_back", "met": "ch_metal", "particle": "ch_black"}
els = [
    box((1, 1.4, 7.3), (15, 2.6, 8.7), "met", ((8, 1.4, 8), "y", 45)),
    box((1, 1.4, 7.3), (15, 2.6, 8.7), "met", ((8, 1.4, 8), "y", -45)),
    box((2.3, 0, 2.3), (3.9, 1.4, 3.9), "blk"), box((12.1, 0, 2.3), (13.7, 1.4, 3.9), "blk"),
    box((2.3, 0, 12.1), (3.9, 1.4, 13.7), "blk"), box((12.1, 0, 12.1), (13.7, 1.4, 13.7), "blk"),
    box((7.2, 2.6, 7.2), (8.8, 6, 8.8), "met"), box((6.4, 5.4, 6.4), (9.6, 6.4, 9.6), "blk"),
    box((3.5, 6.4, 3), (12.5, 7.4, 13), "blk"),
    box((3, 7.4, 2.6), (13, 9, 13.4), {"up": "fab", "north": "fab", "all": "blk"}),
    box((3, 9, 2.6), (4.4, 9.9, 13.4), "blk"), box((11.6, 9, 2.6), (13, 9.9, 13.4), "blk"),
    box((3.4, 9, 12.4), (12.6, 14.6, 13.8), {"north": "bak", "all": "blk"}),
    box((2.6, 10, 12.2), (3.4, 14, 13.6), "fab"), box((12.6, 10, 12.2), (13.4, 14, 13.6), "fab"),
    box((5, 14.6, 12.6), (11, 16, 13.8), {"north": "fab", "all": "blk"}),
    box((2, 9, 5), (3, 11.5, 6), "met"), box((13, 9, 5), (14, 11.5, 6), "met"),
    box((1.4, 11.5, 4), (3.4, 12.3, 11), "blk"), box((12.6, 11.5, 4), (14.6, 12.3, 11), "blk"),
]
w("models/block/chair.json", model(t, els))
w("blockstates/chair.json", hstate("chair"))
item_of("chair")

# ------------------------------------------------------------------ roteador gamer (frente = norte, 4 antenas atras)
t = {"body": "rt_body", "front": "rt_front", "top": "rt_top", "back": "rt_back", "ant": "rt_antenna", "particle": "rt_body"}
els = [
    box((2, 0.6, 4), (14, 3, 12), {"north": "front", "up": "top", "south": "back", "all": "body"}),
    box((4, 3, 5), (12, 4.2, 11), {"up": "top", "all": "body"}),
    box((2.4, 0, 4.4), (4.4, 0.6, 6.4), "ant"), box((11.6, 0, 4.4), (13.6, 0.6, 6.4), "ant"),
    box((2.4, 0, 9.6), (4.4, 0.6, 11.6), "ant"), box((11.6, 0, 9.6), (13.6, 0.6, 11.6), "ant"),
]
for (cx, cz, ang) in ((3.4, 6.2, 22.5), (3.4, 10.0, 22.5), (12.6, 6.2, -22.5), (12.6, 10.0, -22.5)):
    els.append(box((cx - 0.9, 3, cz - 0.9), (cx + 0.9, 4.2, cz + 0.9), "ant"))
    els.append(box((cx - 0.45, 4.2, cz - 0.45), (cx + 0.45, 13.4, cz + 0.45), "ant", ((cx, 4.2, cz), "z", ang)))
w("models/block/router.json", model(t, els))
w("blockstates/router.json", hstate("router"))
item_of("router")

# ------------------------------------------------------------------ antena de celular (mastro de treliça com 4 paineis)
t = {"base": "an_base", "lat": "an_lattice", "pan": "an_panel", "bea": "an_beacon", "particle": "an_base"}
els = [
    box((2, 0, 2), (14, 1.5, 14), "base"),
    box((7, 1.5, 7), (9, 14.4, 9), "base"),
    box((5.2, 1.5, 5.2), (10.8, 12.5, 10.8), {"north": "lat", "south": "lat", "east": "lat", "west": "lat"}),
    box((6.4, 9, 3.4), (9.6, 15.6, 4.4), {"north": "pan", "all": "base"}),
    box((11.6, 9, 6.4), (12.6, 15.6, 9.6), {"east": "pan", "all": "base"}),
    box((6.4, 9, 11.6), (9.6, 15.6, 12.6), {"south": "pan", "all": "base"}),
    box((3.4, 9, 6.4), (4.4, 15.6, 9.6), {"west": "pan", "all": "base"}),
    box((7, 14.4, 7), (9, 16, 9), "bea"),
]
m = model(t, els)
m["render_type"] = "minecraft:cutout"
w("models/block/cell_antenna.json", m)
w("blockstates/cell_antenna.json", {"variants": {"": {"model": f"{NS}:block/cell_antenna"}}})
item_of("cell_antenna")
print("modelos ok")
