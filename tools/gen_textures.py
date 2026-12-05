#!/usr/bin/env python3
"""Gera texturas 16x16 ORIGINAIS (sem copiar nada dos mods de referencia)."""
import zlib, struct, os
OUT = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/neocomputers/textures/block")

def png(path, px):
    raw = b"".join(b"\x00" + bytes(c for p in row for c in p) for row in px)
    def ch(t, d):
        c = struct.pack(">I", len(d)) + t + d
        return c + struct.pack(">I", zlib.crc32(t + d) & 0xffffffff)
    data = b"\x89PNG\r\n\x1a\n" + ch(b"IHDR", struct.pack(">IIBBBBB", 16, 16, 8, 6, 0, 0, 0)) \
        + ch(b"IDAT", zlib.compress(raw)) + ch(b"IEND", b"")
    open(path, "wb").write(data)

def grid(fn): return [[fn(x, y) for x in range(16)] for y in range(16)]
BEIGE=(196,190,172,255); DARK=(120,116,104,255); EDGE=(90,86,78,255); BLACK=(18,20,22,255)
def border(x,y): return x in (0,15) or y in (0,15)

def case_side(x,y): return EDGE if border(x,y) else (DARK if x%4==0 and 3<y<12 else BEIGE)
def case_front(x,y):
    if border(x,y): return EDGE
    if 3<=y<=5 and 3<=x<=12: return BLACK                    # baia de disco
    if y==11 and x in (3,4): return (60,220,90,255)          # LED
    if y==11 and x in (6,7): return (240,170,40,255)
    return BEIGE
def top(x,y): return EDGE if border(x,y) else BEIGE
def mon_front(x,y):
    if border(x,y) or x in (1,14) or y in (1,14): return EDGE
    return (20,48,28,255) if y%2 else (14,38,22,255)         # linhas de scan
def mon_side(x,y): return EDGE if border(x,y) else DARK
def key_top(x,y):
    if border(x,y): return EDGE
    return (60,62,66,255) if (x%3!=0 and y%3!=0) else (30,32,34,255)
def key_side(x,y): return EDGE if border(x,y) else (50,52,56,255)

os.makedirs(OUT, exist_ok=True)
for n,f in {
 "computer_case_side":case_side,"computer_case_front":case_front,"computer_case_top":top,
 "monitor_side":mon_side,"monitor_front":mon_front,"monitor_top":mon_side,
 "keyboard_top":key_top,"keyboard_side":key_side}.items():
    png(os.path.join(OUT,n+".png"), grid(f))
print("texturas ok")
