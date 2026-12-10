#!/usr/bin/env python3
"""Desenha os icones 16x16 do NeoOS (pixel art) e injeta o bloco ICONS em src/main/resources/phone/neoos.lua.
Uso: python3 tools/gen_phone_icons.py"""
import math, os, re

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LUA = os.path.join(ROOT, "src/main/resources/phone/neoos.lua")


class G:
    def __init__(self):
        self.g = [["."] * 16 for _ in range(16)]

    def s(self, x, y, c):
        if 0 <= x < 16 and 0 <= y < 16:
            self.g[y][x] = c

    def rect(self, x0, y0, x1, y1, c):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.s(x, y, c)

    def disc(self, cx, cy, r, c):
        for y in range(16):
            for x in range(16):
                if math.hypot(x - cx, y - cy) <= r:
                    self.s(x, y, c)

    def line(self, x0, y0, x1, y1, c):
        n = max(abs(x1 - x0), abs(y1 - y0), 1)
        for i in range(n + 1):
            self.s(round(x0 + (x1 - x0) * i / n), round(y0 + (y1 - y0) * i / n), c)

    def base(self, c):             # quadrado arredondado
        self.rect(0, 0, 15, 15, c)
        for (x, y) in ((0, 0), (1, 0), (0, 1), (14, 0), (15, 0), (15, 1), (0, 14), (0, 15), (1, 15), (15, 14), (15, 15), (14, 15)):
            self.s(x, y, ".")

    def rows(self):
        return ["".join(r) for r in self.g]


icons = {}


def icon(name, pal, fn):
    g = G(); fn(g); icons[name] = (pal, g.rows())


def msg(g):
    g.base("a")
    g.rect(3, 3, 12, 9, "w"); g.rect(4, 2, 11, 10, "w")
    g.rect(4, 10, 6, 12, "w"); g.s(4, 13, "w")
    for x in (5, 8, 11): g.s(x, 6, "d")
def contacts(g):
    g.base("a"); g.disc(8, 5.5, 2.6, "w"); g.rect(3, 10, 12, 13, "w"); g.rect(4, 9, 11, 9, "w")
def store(g):
    g.base("a"); g.rect(3, 6, 12, 13, "w"); g.rect(4, 5, 11, 5, "w")
    g.line(5, 5, 6, 2, "w"); g.line(10, 5, 9, 2, "w"); g.line(6, 2, 9, 2, "w"); g.rect(6, 8, 9, 9, "d")
def settings(g):
    g.base("a"); g.disc(8, 8, 5, "w")
    for (x, y) in ((8, 2), (8, 13), (2, 8), (13, 8), (3, 3), (12, 3), (3, 12), (12, 12)): g.rect(x - 1 if x in (8,) else x, y, x if x not in (8,) else x + 1, y, "w")
    g.disc(8, 8, 2.2, "a")
def term(g):
    g.base("a"); g.line(3, 4, 7, 8, "w"); g.line(7, 8, 3, 12, "w"); g.rect(9, 11, 13, 12, "w")
def calc(g):
    g.base("a"); g.rect(3, 2, 12, 5, "w")
    for r in (7, 10, 13):
        for c in (3, 6, 9, 12): g.rect(c, r, c + 1, r + 1, "w")
def notes(g):
    g.base("a"); g.rect(4, 2, 11, 13, "w")
    for y in (5, 7, 9, 11): g.rect(5, y, 10, y, "d")
def clockf(g):
    g.base("a"); g.disc(8, 8, 6, "w"); g.disc(8, 8, 5, "d"); g.disc(8, 8, 4.6, "d")
    g.line(8, 8, 8, 4, "w"); g.line(8, 8, 11, 9, "w"); g.s(8, 8, "w")
def gps(g):
    g.base("a"); g.disc(8, 6, 4, "w"); g.rect(7, 9, 8, 12, "w"); g.s(7, 13, "w"); g.disc(8, 6, 1.6, "a")
def weather(g):
    g.base("a"); g.disc(10, 5, 3, "y"); g.rect(3, 8, 12, 11, "w"); g.disc(6, 8, 3, "w"); g.disc(10, 8, 2.5, "w")
def snake(g):
    g.base("a")
    for (x, y) in ((3, 11), (4, 11), (5, 11), (5, 10), (5, 9), (6, 9), (7, 9), (8, 9), (8, 8), (8, 7), (8, 6), (9, 6), (10, 6)):
        g.rect(x, y, x, y, "w")
    g.s(11, 6, "y"); g.s(11, 4, "r"); g.s(12, 4, "r")
def custom(g):
    g.base("a"); g.line(6, 4, 4, 8, "w"); g.line(4, 8, 6, 12, "w"); g.line(10, 4, 12, 8, "w"); g.line(12, 8, 10, 12, "w")
def camera(g):
    g.base("a"); g.rect(2, 5, 13, 12, "w"); g.rect(5, 3, 9, 4, "w")
    g.disc(8, 8.5, 3, "d"); g.disc(8, 8.5, 1.4, "a"); g.s(12, 6, "y")
def gallery(g):
    g.base("a"); g.rect(2, 3, 13, 12, "w"); g.rect(3, 4, 12, 11, "d"); g.disc(10, 6, 1.6, "y")
    g.line(3, 11, 6, 7, "g"); g.line(6, 7, 9, 11, "g"); g.rect(3, 11, 12, 11, "g")
    g.line(7, 11, 10, 8, "g"); g.line(10, 8, 12, 10, "g")
def logo(g):
    g.base("a")
    g.rect(3, 3, 4, 12, "w"); g.rect(11, 3, 12, 12, "w")
    for i in range(8): g.rect(4 + i, 4 + i, 5 + i, 4 + i, "w")
    g.rect(2, 13, 13, 13, "b")

icon("msg", {"a": 0x3DA5FF, "w": 0xFFFFFF, "d": 0x1D6FC4}, msg)
icon("contacts", {"a": 0x2FBF71, "w": 0xFFFFFF}, contacts)
icon("store", {"a": 0xFF9F1C, "w": 0xFFFFFF, "d": 0xC76F00}, store)
icon("settings", {"a": 0x8E6BFF, "w": 0xFFFFFF}, settings)
icon("term", {"a": 0x1F2933, "w": 0x4ADE80}, term)
icon("calc", {"a": 0xFF5C8A, "w": 0xFFFFFF}, calc)
icon("notes", {"a": 0xFFC83D, "w": 0xFFFFFF, "d": 0xC79A00}, notes)
icon("clock", {"a": 0x14B8A6, "w": 0xFFFFFF, "d": 0x0B6B5F}, clockf)
icon("gps", {"a": 0xEF4444, "w": 0xFFFFFF}, gps)
icon("weather", {"a": 0x4AA3FF, "w": 0xFFFFFF, "y": 0xFFD84A}, weather)
icon("snake", {"a": 0x14532D, "w": 0x4ADE80, "y": 0xFFD84A, "r": 0xFF5A5A}, snake)
icon("camera", {"a": 0xEC4899, "w": 0xFFFFFF, "d": 0x831843, "y": 0xFDE047}, camera)
icon("gallery", {"a": 0x0EA5E9, "w": 0xFFFFFF, "d": 0x0C4A6E, "y": 0xFDE047, "g": 0x34D399}, gallery)
icon("custom", {"a": 0x64748B, "w": 0xFFFFFF}, custom)
icon("logo", {"a": 0x2563EB, "w": 0xFFFFFF, "b": 0x38BDF8}, logo)

out = ["-- BEGIN ICONS", "local ICON = {"]
for name, (pal, rows) in icons.items():
    p = ", ".join(f"{k} = 0x{v:06X}" for k, v in pal.items())
    out.append(f"  {name} = {{pal = {{{p}}}, rows = {{")
    out.append("    " + ", ".join(f'"{r}"' for r in rows[:8]) + ",")
    out.append("    " + ", ".join(f'"{r}"' for r in rows[8:]) + "}},")
out.append("}")
out.append("-- END ICONS")
src = open(LUA).read()
src = re.sub(r"-- BEGIN ICONS.*?-- END ICONS", "\n".join(out), src, flags=re.S)
open(LUA, "w").write(src)
print("icones ok:", len(icons))
