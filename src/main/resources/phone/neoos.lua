-- NeoOS 3.0 - sistema do celular NeoComputers (Lua 5.2, roda na VM do mod).
-- Tela 144x256 px. Sinais: touch(addr,x,y,botao), key_down(addr,char,codigo), phone_message(deId,texto),
-- phone_signal(), phone_wake(), phone_photo(total). Para criar o seu proprio sistema, veja docs/CELULAR.md.
local gpu, phone, modem = component.gpu, component.phone, component.modem
local W, H, CW, CH = 144, 256, 6, 8
local NL, SEP = string.char(10), string.char(30)

local C = {
  bg = 0x0B1020, bar = 0x070B16, fg = 0xF2F5FA, dim = 0x8B96AD, accent = 0x4C9AFF,
  ok = 0x34D399, warn = 0xFBBF24, card = 0x151C2F, card2 = 0x1F2944, danger = 0xF87171,
  black = 0x000000, accent2 = 0x8B5CF6, line = 0x2A3550, white = 0xFFFFFF, mine = 0x2563EB,
}
local WALLS = {{0x1E3A6E, 0x0A0F1C}, {0x4B2A7A, 0x120A26}, {0x137A62, 0x06231D}, {0x8A3A22, 0x1E0D08},
  {0x2A6FB5, 0x7BC6FF}, {0x2B2B2B, 0x000000}}
local AVC = {0x3B82F6, 0x10B981, 0xF59E0B, 0x8B5CF6, 0xEC4899, 0x14B8A6}

local S = {app = "home", sub = nil, input = "", hits = {}, unread = 0, toast = nil, toastUntil = 0,
  locked = true, pin = "", pinMsg = nil, page = 1, thread = nil, tmp = nil,
  photo = 1, cam = {selfie = false, busyUntil = 0}}
local A = {}

-- ---------- utilidades ----------
local function box(x, y, w, h, c) if w > 0 and h > 0 then gpu.fill(x, y, w, h, c) end end
local function txt(x, y, s, c, bg) gpu.text(x, y, tostring(s), c or C.fg, bg) end
local function mix(a, b, t)
  local function ch(sh)
    local ca, cb = math.floor(a / sh) % 256, math.floor(b / sh) % 256
    return math.floor(ca + (cb - ca) * t + 0.5)
  end
  return ch(65536) * 65536 + ch(256) * 256 + ch(1)
end
-- retangulo arredondado (r = raio); com r = metade do lado vira circulo
local function rbox(x, y, w, h, c, r)
  r = r or 3
  local mr = math.min(math.floor(w / 2), math.floor(h / 2))
  if r > mr then r = mr end
  if r <= 0 then box(x, y, w, h, c) return end
  box(x, y + r, w, h - 2 * r, c)
  for i = 0, r - 1 do
    local dy = r - i - 0.5
    local ins = math.ceil(r - math.sqrt(r * r - dy * dy) - 0.001)
    box(x + ins, y + i, w - 2 * ins, 1, c)
    box(x + ins, y + h - 1 - i, w - 2 * ins, 1, c)
  end
end
local function vgrad(x, y, w, h, c1, c2, bands)
  bands = bands or 12
  for i = 0, bands - 1 do
    local y0 = y + math.floor(h * i / bands)
    local y1 = y + math.floor(h * (i + 1) / bands)
    box(x, y0, w, y1 - y0, mix(c1, c2, i / math.max(1, bands - 1)))
  end
end
local function clip(s, n)
  s = tostring(s)
  if #s > n then return s:sub(1, math.max(1, n - 1)) .. "~" end
  return s
end
local function toast(msg) S.toast = msg; S.toastUntil = computer.uptime() + 4 end
local function wrap(s, cols)
  local out = {}
  for line in (s .. NL):gmatch("(.-)" .. NL) do
    while #line > cols do out[#out + 1] = line:sub(1, cols); line = line:sub(cols + 1) end
    out[#out + 1] = line
  end
  return out
end
local function hit(x, y, w, h, fn) S.hits[#S.hits + 1] = {x = x, y = y, w = w, h = h, fn = fn} end
local function button(x, y, w, h, label, fn, bg, fg)
  rbox(x, y, w, h, bg or C.card2, 4)
  txt(x + math.floor((w - #label * CW) / 2), y + math.floor((h - CH) / 2), label, fg or C.fg)
  hit(x, y, w, h, fn)
end
local function typeKey(ch, onEnter, maxlen, digits)
  if ch == 13 then onEnter() return true end
  if ch == 8 then S.input = S.input:sub(1, -2) return true end
  if ch and ch >= 32 and ch < 127 and #S.input < (maxlen or 120) then
    if digits and (ch < 48 or ch > 57) then return false end
    S.input = S.input .. string.char(ch)
    return true
  end
  return false
end
local function split(s, sep)
  local out = {}
  if s == nil or s == "" then return out end
  for part in (s .. sep):gmatch("(.-)" .. sep) do out[#out + 1] = part end
  return out
end
local function goto_app(id) S.app = id; S.sub = nil; S.input = ""; S.tmp = nil end
local function center(y, s, c, w0)
  txt(math.floor(((w0 or W) - #s * CW) / 2) + 1, y, s, c)
end

-- icones em pixel art (16x16): 'a' = cor do azulejo, o resto e o desenho. Desenhados sobre um azulejo arredondado.

-- BEGIN ICONS
local ICON = {
  msg = {pal = {a = 0x3DA5FF, w = 0xFFFFFF, d = 0x1D6FC4}, rows = {
    "..aaaaaaaaaaaa..", ".aaaaaaaaaaaaaa.", "aaaawwwwwwwwaaaa", "aaawwwwwwwwwwaaa", "aaawwwwwwwwwwaaa", "aaawwwwwwwwwwaaa", "aaawwdwwdwwdwaaa", "aaawwwwwwwwwwaaa",
    "aaawwwwwwwwwwaaa", "aaawwwwwwwwwwaaa", "aaaawwwwwwwwaaaa", "aaaawwwaaaaaaaaa", "aaaawwwaaaaaaaaa", "aaaawaaaaaaaaaaa", ".aaaaaaaaaaaaaa.", "..aaaaaaaaaaaa.."}},
  contacts = {pal = {a = 0x2FBF71, w = 0xFFFFFF}, rows = {
    "..aaaaaaaaaaaa..", ".aaaaaaaaaaaaaa.", "aaaaaaaaaaaaaaaa", "aaaaaaaawaaaaaaa", "aaaaaawwwwwaaaaa", "aaaaaawwwwwaaaaa", "aaaaaawwwwwaaaaa", "aaaaaawwwwwaaaaa",
    "aaaaaaaawaaaaaaa", "aaaawwwwwwwwaaaa", "aaawwwwwwwwwwaaa", "aaawwwwwwwwwwaaa", "aaawwwwwwwwwwaaa", "aaawwwwwwwwwwaaa", ".aaaaaaaaaaaaaa.", "..aaaaaaaaaaaa.."}},
  store = {pal = {a = 0xFF9F1C, w = 0xFFFFFF, d = 0xC76F00}, rows = {
    "..aaaaaaaaaaaa..", ".aaaaaaaaaaaaaa.", "aaaaaawwwwaaaaaa", "aaaaaawaawaaaaaa", "aaaaawaaaawaaaaa", "aaaawwwwwwwwaaaa", "aaawwwwwwwwwwaaa", "aaawwwwwwwwwwaaa",
    "aaawwwddddwwwaaa", "aaawwwddddwwwaaa", "aaawwwwwwwwwwaaa", "aaawwwwwwwwwwaaa", "aaawwwwwwwwwwaaa", "aaawwwwwwwwwwaaa", ".aaaaaaaaaaaaaa.", "..aaaaaaaaaaaa.."}},
  settings = {pal = {a = 0x8E6BFF, w = 0xFFFFFF}, rows = {
    "..aaaaaaaaaaaa..", ".aaaaaaaaaaaaaa.", "aaaaaaawwwaaaaaa", "aaawaaaawaaawaaa", "aaaaawwwwwwwaaaa", "aaaawwwwwwwwwaaa", "aaaawwwwawwwwaaa", "aaaawwwaaawwwaaa",
    "aawwwwaaaaawwwaa", "aaaawwwaaawwwaaa", "aaaawwwwawwwwaaa", "aaaawwwwwwwwwaaa", "aaawawwwwwwwwaaa", "aaaaaaawwwaaaaaa", ".aaaaaaaaaaaaaa.", "..aaaaaaaaaaaa.."}},
  term = {pal = {a = 0x1F2933, w = 0x4ADE80}, rows = {
    "..aaaaaaaaaaaa..", ".aaaaaaaaaaaaaa.", "aaaaaaaaaaaaaaaa", "aaaaaaaaaaaaaaaa", "aaawaaaaaaaaaaaa", "aaaawaaaaaaaaaaa", "aaaaawaaaaaaaaaa", "aaaaaawaaaaaaaaa",
    "aaaaaaawaaaaaaaa", "aaaaaawaaaaaaaaa", "aaaaawaaaaaaaaaa", "aaaawaaaawwwwwaa", "aaawaaaaawwwwwaa", "aaaaaaaaaaaaaaaa", ".aaaaaaaaaaaaaa.", "..aaaaaaaaaaaa.."}},
  calc = {pal = {a = 0xFF5C8A, w = 0xFFFFFF}, rows = {
    "..aaaaaaaaaaaa..", ".aaaaaaaaaaaaaa.", "aaawwwwwwwwwwaaa", "aaawwwwwwwwwwaaa", "aaawwwwwwwwwwaaa", "aaawwwwwwwwwwaaa", "aaaaaaaaaaaaaaaa", "aaawwawwawwawwaa",
    "aaawwawwawwawwaa", "aaaaaaaaaaaaaaaa", "aaawwawwawwawwaa", "aaawwawwawwawwaa", "aaaaaaaaaaaaaaaa", "aaawwawwawwawwaa", ".aawwawwawwawwa.", "..aaaaaaaaaaaa.."}},
  notes = {pal = {a = 0xFFC83D, w = 0xFFFFFF, d = 0xC79A00}, rows = {
    "..aaaaaaaaaaaa..", ".aaaaaaaaaaaaaa.", "aaaawwwwwwwwaaaa", "aaaawwwwwwwwaaaa", "aaaawwwwwwwwaaaa", "aaaawddddddwaaaa", "aaaawwwwwwwwaaaa", "aaaawddddddwaaaa",
    "aaaawwwwwwwwaaaa", "aaaawddddddwaaaa", "aaaawwwwwwwwaaaa", "aaaawddddddwaaaa", "aaaawwwwwwwwaaaa", "aaaawwwwwwwwaaaa", ".aaaaaaaaaaaaaa.", "..aaaaaaaaaaaa.."}},
  clock = {pal = {a = 0x14B8A6, w = 0xFFFFFF, d = 0x0B6B5F}, rows = {
    "..aaaaaaaaaaaa..", ".aaaaaaaaaaaaaa.", "aaaaaaaawaaaaaaa", "aaaaawwwdwwwaaaa", "aaaawdddwdddwaaa", "aaawddddwddddwaa", "aaawddddwddddwaa", "aaawddddwddddwaa",
    "aawdddddwwddddwa", "aaawddddddwwdwaa", "aaawdddddddddwaa", "aaawdddddddddwaa", "aaaawdddddddwaaa", "aaaaawwwdwwwaaaa", ".aaaaaaawaaaaaa.", "..aaaaaaaaaaaa.."}},
  gps = {pal = {a = 0xEF4444, w = 0xFFFFFF}, rows = {
    "..aaaaaaaaaaaa..", ".aaaaaaaaaaaaaa.", "aaaaaaaawaaaaaaa", "aaaaaawwwwwaaaaa", "aaaaawwwwwwwaaaa", "aaaaawwaaawwaaaa", "aaaawwwaaawwwaaa", "aaaaawwaaawwaaaa",
    "aaaaawwwwwwwaaaa", "aaaaaawwwwwaaaaa", "aaaaaaawwaaaaaaa", "aaaaaaawwaaaaaaa", "aaaaaaawwaaaaaaa", "aaaaaaawaaaaaaaa", ".aaaaaaaaaaaaaa.", "..aaaaaaaaaaaa.."}},
  weather = {pal = {a = 0x4AA3FF, w = 0xFFFFFF, y = 0xFFD84A}, rows = {
    "..aaaaaaaaaaaa..", ".aaaaaaaaaaaaaa.", "aaaaaaaaaayaaaaa", "aaaaaaaayyyyyaaa", "aaaaaaaayyyyyaaa", "aaaaaawyyyyyyyaa", "aaaawwwwwwwwyaaa", "aaaawwwwwwwwwaaa",
    "aaawwwwwwwwwwaaa", "aaawwwwwwwwwwaaa", "aaawwwwwwwwwwaaa", "aaawwwwwwwwwwaaa", "aaaaaaaaaaaaaaaa", "aaaaaaaaaaaaaaaa", ".aaaaaaaaaaaaaa.", "..aaaaaaaaaaaa.."}},
  snake = {pal = {a = 0x14532D, w = 0x4ADE80, y = 0xFFD84A, r = 0xFF5A5A}, rows = {
    "..aaaaaaaaaaaa..", ".aaaaaaaaaaaaaa.", "aaaaaaaaaaaaaaaa", "aaaaaaaaaaaaaaaa", "aaaaaaaaaaarraaa", "aaaaaaaaaaaaaaaa", "aaaaaaaawwwyaaaa", "aaaaaaaawaaaaaaa",
    "aaaaaaaawaaaaaaa", "aaaaawwwwaaaaaaa", "aaaaawaaaaaaaaaa", "aaawwwaaaaaaaaaa", "aaaaaaaaaaaaaaaa", "aaaaaaaaaaaaaaaa", ".aaaaaaaaaaaaaa.", "..aaaaaaaaaaaa.."}},
  camera = {pal = {a = 0xEC4899, w = 0xFFFFFF, d = 0x831843, y = 0xFDE047}, rows = {
    "..aaaaaaaaaaaa..", ".aaaaaaaaaaaaaa.", "aaaaaaaaaaaaaaaa", "aaaaawwwwwaaaaaa", "aaaaawwwwwaaaaaa", "aawwwwwwwwwwwwaa", "aawwwwwdddwwywaa", "aawwwwdddddwwwaa",
    "aawwwwdaaadwwwaa", "aawwwwdaaadwwwaa", "aawwwwdddddwwwaa", "aawwwwwdddwwwwaa", "aawwwwwwwwwwwwaa", "aaaaaaaaaaaaaaaa", ".aaaaaaaaaaaaaa.", "..aaaaaaaaaaaa.."}},
  gallery = {pal = {a = 0x0EA5E9, w = 0xFFFFFF, d = 0x0C4A6E, y = 0xFDE047, g = 0x34D399}, rows = {
    "..aaaaaaaaaaaa..", ".aaaaaaaaaaaaaa.", "aaaaaaaaaaaaaaaa", "aawwwwwwwwwwwwaa", "aawddddddddddwaa", "aawddddddyyydwaa", "aawddddddyyydwaa", "aawdddgddyyydwaa",
    "aawddgdgddgddwaa", "aawdgdddggdgdwaa", "aawdgdddgdddgwaa", "aawggggggggggwaa", "aawwwwwwwwwwwwaa", "aaaaaaaaaaaaaaaa", ".aaaaaaaaaaaaaa.", "..aaaaaaaaaaaa.."}},
  custom = {pal = {a = 0x64748B, w = 0xFFFFFF}, rows = {
    "..aaaaaaaaaaaa..", ".aaaaaaaaaaaaaa.", "aaaaaaaaaaaaaaaa", "aaaaaaaaaaaaaaaa", "aaaaaawaaawaaaaa", "aaaaaawaaawaaaaa", "aaaaawaaaaawaaaa", "aaaawaaaaaaawaaa",
    "aaaawaaaaaaawaaa", "aaaawaaaaaaawaaa", "aaaaawaaaaawaaaa", "aaaaaawaaawaaaaa", "aaaaaawaaawaaaaa", "aaaaaaaaaaaaaaaa", ".aaaaaaaaaaaaaa.", "..aaaaaaaaaaaa.."}},
  logo = {pal = {a = 0x2563EB, w = 0xFFFFFF, b = 0x38BDF8}, rows = {
    "..aaaaaaaaaaaa..", ".aaaaaaaaaaaaaa.", "aaaaaaaaaaaaaaaa", "aaawwaaaaaawwaaa", "aaawwwaaaaawwaaa", "aaawwwwaaaawwaaa", "aaawwawwaaawwaaa", "aaawwaawwaawwaaa",
    "aaawwaaawwawwaaa", "aaawwaaaawwwwaaa", "aaawwaaaaawwwaaa", "aaawwaaaaaawwaaa", "aaawwaaaaaawwaaa", "aabbbbbbbbbbbbaa", ".aaaaaaaaaaaaaa.", "..aaaaaaaaaaaa.."}},
}
-- END ICONS

-- desenha o icone sobre um azulejo arredondado com brilho (sc = escala; 2 = 32x32 px)
local function drawIcon(name, x, y, sc)
  local ic = ICON[name] or ICON.custom
  sc = sc or 1
  local size = 16 * sc
  local base = ic.pal.a
  rbox(x, y, size, size, mix(base, 0x000000, 0.18), math.floor(size * 0.3))
  rbox(x, y, size, size - math.max(1, math.floor(sc)), base, math.floor(size * 0.3))
  rbox(x + sc, y + sc, size - 2 * sc, math.floor(size * 0.42), mix(base, 0xFFFFFF, 0.14), math.max(1, math.floor(size * 0.22)))
  for r, row in ipairs(ic.rows) do
    local i = 1
    while i <= #row do
      local ch = row:sub(i, i)
      if ch ~= "." and ch ~= "a" and ic.pal[ch] then
        local j = i
        while j < #row and row:sub(j + 1, j + 1) == ch do j = j + 1 end
        gpu.fill(x + (i - 1) * sc, y + (r - 1) * sc, (j - i + 1) * sc, sc, ic.pal[ch])
        i = j + 1
      else
        i = i + 1
      end
    end
  end
end

local wallCache = 1
local function wallIndex()
  local ok, v = pcall(phone.get, "wall")
  if ok then wallCache = tonumber(v or "1") or 1 end
  return wallCache
end
local function wallpaper(y0, h)
  local w = WALLS[wallIndex()] or WALLS[1]
  vgrad(1, y0, W, h, w[1], w[2], 24)
  -- brilho suave no canto superior direito
  rbox(W - 78, y0 - 22, 100, 100, mix(w[1], 0xFFFFFF, 0.07), 50)
  rbox(W - 60, y0 - 8, 64, 64, mix(w[1], 0xFFFFFF, 0.07), 32)
end

local function clock()
  local t = phone.time()
  local h = math.floor(t / 1000 + 6) % 24
  local m = math.floor((t % 1000) * 60 / 1000)
  return string.format("%02d:%02d", h, m), math.floor(t / 24000) + 1
end

-- digitos grandes (fonte 3x5 ampliada)
local DIG = {["0"] = {7,5,5,5,7}, ["1"] = {2,6,2,2,7}, ["2"] = {7,1,7,4,7}, ["3"] = {7,1,7,1,7},
  ["4"] = {5,5,7,1,1}, ["5"] = {7,4,7,1,7}, ["6"] = {7,4,7,5,7}, ["7"] = {7,1,1,1,1},
  ["8"] = {7,5,7,5,7}, ["9"] = {7,5,7,1,7}, [":"] = {0,2,0,2,0}}
local function big(x, y, s, sc, color)
  for i = 1, #s do
    local g = DIG[s:sub(i, i)]
    if g then
      for r = 1, 5 do
        for b = 0, 2 do
          if math.floor(g[r] / (2 ^ (2 - b))) % 2 == 1 then gpu.fill(x + b * sc, y + (r - 1) * sc, sc, sc, color) end
        end
      end
    end
    x = x + 4 * sc
  end
end
local function bigCentered(y, s, sc, color)
  big(math.floor((W - (#s * 4 - 1) * sc) / 2) + 1, y, s, sc, color)
end

-- ---------- rede ----------
local function netInfo()
  local cell, wifi = phone.signal()
  return cell or 0, wifi or 0, phone.sim(), phone.internet()
end

local function statusBar(onWall)
  if not onWall then box(1, 1, W, 12, C.bar) end
  txt(5, 3, (clock()), C.fg)
  local cell, wifi, sim = netInfo()
  for i = 1, 4 do                                   -- barras de celular
    local bh = 1 + i * 2
    box(W - 64 + i * 4, 10 - bh, 3, bh, (sim and i <= cell) and C.fg or mix(C.dim, C.bar, 0.6))
  end
  if not sim then txt(W - 62, 3, "x", C.danger) end
  local wc = wifi > 0 and C.fg or mix(C.dim, C.bar, 0.6)           -- wi-fi
  box(W - 42, 3, 9, 2, (wifi >= 3) and wc or mix(C.dim, C.bar, 0.6))
  box(W - 40, 6, 5, 2, (wifi >= 2) and wc or mix(C.dim, C.bar, 0.6))
  box(W - 38, 9, 1, 1, (wifi >= 1) and wc or mix(C.dim, C.bar, 0.6))
  rbox(W - 24, 3, 16, 7, C.fg, 2)                    -- bateria
  box(W - 8, 5, 2, 3, C.fg)
  rbox(W - 23, 4, 14, 5, C.ok, 1)
  if S.unread > 0 then
    rbox(46, 2, 8 + #tostring(S.unread) * CW, 9, C.danger, 4)
    txt(50, 3, S.unread, C.white)
  end
end

-- ---------- apps (cadastro) ----------
local BUILTIN = {
  {id = "msg", name = "Mensagens", label = "Msgs", icon = "msg"},
  {id = "contacts", name = "Contatos", label = "Contato", icon = "contacts"},
  {id = "camera", name = "Camera", icon = "camera"},
  {id = "gallery", name = "Fotos", icon = "gallery"},
  {id = "store", name = "Loja", icon = "store"},
  {id = "settings", name = "Config", icon = "settings"},
  {id = "term", name = "Terminal", label = "Termnl", icon = "term", optional = true},
  {id = "calc", name = "Calc", icon = "calc", optional = true},
  {id = "notes", name = "Notas", icon = "notes", optional = true},
  {id = "clock", name = "Relogio", label = "Relogio", icon = "clock", optional = true},
  {id = "gps", name = "GPS", icon = "gps", optional = true},
  {id = "weather", name = "Clima", icon = "weather", optional = true},
  {id = "snake", name = "Cobra", icon = "snake", optional = true},
}
local function installed(a)
  if not a.optional then return true end
  local ok, v = pcall(phone.get, "app:" .. a.id)
  return ok and v == "1"
end
local function appList()
  local list = {}
  for _, a in ipairs(BUILTIN) do if installed(a) then list[#list + 1] = a end end
  local okA, mineApps = pcall(phone.apps)
  for _, name in ipairs(okA and mineApps or {}) do
    list[#list + 1] = {id = "x:" .. name, name = name, icon = "custom", custom = true}
  end
  return list
end

-- ---------- componentes de interface ----------
local function header(title, back)
  box(1, 13, W, 18, C.bg)
  box(1, 30, W, 1, C.line)
  if back then button(3, 14, 16, 15, "<", back, C.card, C.fg) end
  txt(back and 24 or 6, 18, clip(title, back and 19 or 22), C.fg)
end
local function avatarColor(id) return AVC[(tonumber(tostring(id):sub(-1)) or 0) % 6 + 1] end
local function avatar(x, y, d, id, name)
  rbox(x, y, d, d, avatarColor(id), math.floor(d / 2))
  local ch = (name and #name > 0) and name:sub(1, 1):upper() or "#"
  txt(x + math.floor((d - CW) / 2) + 1, y + math.floor((d - CH) / 2), ch, C.white)
end
local function row(y, title, sub, fn, opt)
  opt = opt or {}
  rbox(4, y, W - 8, 24, C.card, 4)
  local tx = 10
  if opt.icon then drawIcon(opt.icon, 8, y + 4, 1); tx = 30 end
  if opt.avatarId then avatar(8, y + 4, 16, opt.avatarId, opt.avatarName); tx = 30 end
  local cols = math.floor((W - tx - 16) / CW)
  if sub then
    txt(tx, y + 4, clip(title, cols), C.fg)
    txt(tx, y + 13, clip(sub, cols), opt.subColor or C.dim)
  else
    txt(tx, y + 8, clip(title, cols), C.fg)
  end
  if fn then txt(W - 14, y + 8, ">", C.dim); hit(4, y, W - 8, 24, fn) end
end
local function field(x, y, w, text, mask)
  rbox(x, y, w, 16, C.card, 4)
  box(x + 4, y + 15, w - 8, 1, C.accent)
  local s = (mask and string.rep("*", #text) or text) .. "_"
  local cols = math.floor((w - 10) / CW)
  if #s > cols then s = s:sub(-cols) end
  txt(x + 5, y + 4, s, C.fg)
end
local function fab(label, fn)                       -- botao redondo flutuante
  rbox(W - 34, H - 40, 26, 26, C.accent, 13)
  txt(W - 34 + math.floor((26 - #label * CW) / 2) + 1, H - 40 + 9, label, C.black)
  hit(W - 34, H - 40, 26, 26, fn)
end
local function section(y, label) txt(8, y, label, C.dim) end

-- API para apps do usuario (e referencia para quem cria sistema proprio)
local API = {W = W, H = H, CW = CW, CH = CH, C = C, box = box, txt = txt, rbox = rbox, clip = clip, wrap = wrap,
  button = button, hit = hit, toast = toast, big = big, typeKey = typeKey, icon = drawIcon,
  header = header, row = row, field = field, mix = mix, vgrad = vgrad,
  home = function() goto_app("home") end, state = S}

local function loadCustom(name)
  local id = "x:" .. name
  if A[id] then return A[id] end
  local code = phone.appCode(name)
  local env = setmetatable({api = API, phone = phone, gpu = gpu, computer = computer}, {__index = _G})
  local f, err = load(code or "", "=" .. name, "t", env)
  local app
  if f then
    local ok, res = pcall(f, API)
    if ok and type(res) == "table" then app = res else err = ok and "o app deve retornar uma tabela" or res end
  end
  if not app then
    app = {draw = function()
      header(name, function() goto_app("home") end)
      txt(6, 38, "Erro no app:", C.danger)
      for i, l in ipairs(wrap(tostring(err), 22)) do txt(6, 40 + i * 8, l, C.fg) end
    end}
  end
  A[id] = app
  return app
end
local function currentApp()
  if A[S.app] then return A[S.app] end
  if S.app:sub(1, 2) == "x:" then return loadCustom(S.app:sub(3)) end
  return A.home
end
local function back() S.sub = nil; S.input = ""; S.tmp = nil end
local function homeBack() goto_app("home") end

-- ---------- TELA DE BLOQUEIO ----------
A.lock = {}
local function tryUnlock()
  if phone.checkPin(S.pin) then
    S.locked = false; S.pin = ""; S.pinMsg = nil; S.app = "home"
  else
    S.pin = ""; S.pinMsg = "Senha incorreta"
  end
end
function A.lock.draw()
  local c, day = clock()
  bigCentered(26, c, 6, C.fg)
  center(62, "Dia " .. day, mix(C.fg, 0x000000, 0.25))
  if phone.hasPin() then
    center(84, S.pinMsg or "Digite a senha", S.pinMsg and C.danger or C.dim)
    local n = math.max(4, #S.pin)
    local x0 = math.floor((W - (n * 10 - 4)) / 2) + 1
    for i = 1, n do
      if i <= #S.pin then rbox(x0 + (i - 1) * 10, 98, 6, 6, C.fg, 3)
      else rbox(x0 + (i - 1) * 10, 98, 6, 6, mix(C.fg, 0x000000, 0.65), 3) end
    end
    local keys = {"1","2","3","4","5","6","7","8","9","<","0","OK"}
    for i, k in ipairs(keys) do
      local col, row = (i - 1) % 3, math.floor((i - 1) / 3)
      local fn
      if k == "<" then fn = function() S.pin = S.pin:sub(1, -2) end
      elseif k == "OK" then fn = tryUnlock
      else fn = function() if #S.pin < 12 then S.pin = S.pin .. k end end end
      local bg = mix(C.bar, 0xFFFFFF, 0.14)
      if k == "OK" then bg = C.accent end
      button(11 + col * 42, 118 + row * 28, 38, 24, k, fn, bg, k == "OK" and C.black or C.fg)
    end
  else
    center(176, "Toque para abrir", C.fg)
    rbox(math.floor(W / 2) - 24, H - 22, 48, 3, mix(C.fg, 0x000000, 0.2), 1)
    hit(1, 20, W, H - 20, function() S.locked = false; S.app = "home" end)
  end
end
function A.lock.key(ch, code)
  if phone.hasPin() then
    if ch == 13 then tryUnlock()
    elseif ch == 8 then S.pin = S.pin:sub(1, -2)
    elseif ch and ch >= 48 and ch <= 57 and #S.pin < 12 then S.pin = S.pin .. string.char(ch) end
  elseif ch == 13 or ch == 32 then S.locked = false; S.app = "home" end
end

-- ---------- HOME ----------
A.home = {}
function A.home.draw()
  local c, day = clock()
  bigCentered(16, c, 4, C.fg)
  local w = phone.weather()
  local names = {[0] = "Limpo", [1] = "Chuva", [2] = "Tempestade"}
  center(40, "Dia " .. day .. "  " .. (names[w] or ""), mix(C.fg, 0x000000, 0.25))
  local list = appList()
  local perPage = 9
  local pages = math.max(1, math.ceil(#list / perPage))
  if S.page > pages then S.page = pages end
  local first = (S.page - 1) * perPage
  for i = 1, perPage do
    local a = list[first + i]
    if a then
      local col, row = (i - 1) % 3, math.floor((i - 1) / 3)
      local x, y = 10 + col * 44, 58 + row * 52
      drawIcon(a.icon, x, y, 2)
      local label = clip(a.label or a.name, 7)
      txt(x + math.floor((32 - #label * CW) / 2) + 1, y + 36, label, C.fg)
      if a.id == "msg" and S.unread > 0 then
        rbox(x + 22, y - 4, 14, 12, C.danger, 6)
        txt(x + 26, y - 2, math.min(S.unread, 9), C.white)
      end
      local id = a.id
      hit(x - 2, y - 2, 36, 50, function()
        if id == "msg" then S.unread = 0 end
        goto_app(id)
      end)
    end
  end
  if pages > 1 then
    for p = 1, pages do
      rbox(math.floor(W / 2) - pages * 5 + (p - 1) * 10 + 2, 218, 6, 6, p == S.page and C.fg or mix(C.fg, 0x000000, 0.6), 3)
    end
    button(6, 212, 22, 16, "<", function() S.page = math.max(1, S.page - 1) end, mix(C.bar, 0xFFFFFF, 0.14), C.fg)
    button(W - 28, 212, 22, 16, ">", function() S.page = math.min(pages, S.page + 1) end, mix(C.bar, 0xFFFFFF, 0.14), C.fg)
  end
end

-- ---------- CONTATOS ----------
A.contacts = {}
local function contactName(id)
  if S.locked then return nil end
  local okC, cl = pcall(phone.contacts)
  for _, c in ipairs(okC and cl or {}) do if c.id == id then return c.name end end
  return nil
end
function A.contacts.draw()
  if S.sub == "add1" or S.sub == "add2" then
    header("Novo contato", back)
    center(46, S.sub == "add1" and "Passo 1 de 2" or "Passo 2 de 2", C.dim)
    txt(8, 62, S.sub == "add1" and "Nome do contato" or "ID (7 digitos)", C.fg)
    field(6, 74, W - 12, S.input)
    button(6, 100, 64, 18, "Continuar", function() A.contacts.next() end, C.accent, C.black)
    button(74, 100, 64, 18, "Cancelar", back, C.card, C.danger)
    return
  end
  if S.sub == "opts" then
    local c = S.tmp
    header("Contato", back)
    avatar(W / 2 - 20, 42, 40, c.id, c.name)
    center(90, clip(c.name, 22), C.fg)
    center(102, "ID " .. c.id, C.dim)
    button(8, 124, W - 16, 22, "Enviar mensagem", function() S.thread = c.id; goto_app("msg"); S.sub = "thread" end, C.accent, C.black)
    button(8, 152, W - 16, 22, "Remover contato", function() phone.removeContact(c.id); back() end, C.card, C.danger)
    return
  end
  header("Contatos", homeBack)
  rbox(4, 36, W - 8, 18, C.card, 4)
  txt(10, 41, "Meu ID", C.dim); txt(58, 41, phone.id(), C.accent)
  local list = phone.contacts() or {}
  if #list == 0 then
    center(110, "Nenhum contato ainda", C.dim)
    center(122, "Toque em + para criar", C.dim)
  end
  for i = 1, math.min(#list, 6) do
    local c = list[i]
    row(60 + (i - 1) * 27, c.name, c.id, function() S.tmp = c; S.sub = "opts" end, {avatarId = c.id, avatarName = c.name})
  end
  fab("+", function() S.sub = "add1"; S.input = ""; S.tmp = {} end)
end
function A.contacts.next()
  if S.sub == "add1" then
    if #S.input == 0 then return end
    S.tmp = {name = S.input}; S.input = ""; S.sub = "add2"
  elseif S.sub == "add2" then
    if phone.addContact(S.tmp.name, S.input) then toast("Contato salvo") else toast("ID invalido") end
    S.sub = nil; S.input = ""
  end
end
function A.contacts.key(ch, code)
  if S.sub == "add1" then typeKey(ch, A.contacts.next, 16)
  elseif S.sub == "add2" then typeKey(ch, A.contacts.next, 7, true) end
end

-- ---------- MENSAGENS (por ID) ----------
A.msg = {}
local function convIds()
  local ids, seen = {}, {}
  for _, id in ipairs(split(phone.get("convs"), ",")) do
    if id ~= "" and not seen[id] then seen[id] = true; ids[#ids + 1] = id end
  end
  for _, m in ipairs(phone.inbox() or {}) do
    if not seen[m.from] then seen[m.from] = true; ids[#ids + 1] = m.from end
  end
  return ids
end
local function rememberConv(id)
  local ids = split(phone.get("convs"), ",")
  for _, x in ipairs(ids) do if x == id then return end end
  ids[#ids + 1] = id
  while #ids > 20 do table.remove(ids, 1) end
  phone.set("convs", table.concat(ids, ","))
end
local function thread(id)
  local msgs = {}
  for _, m in ipairs(phone.inbox() or {}) do
    if m.from == id then msgs[#msgs + 1] = {me = false, text = m.text, t = tonumber(m.t) or 0} end
  end
  for _, line in ipairs(split(phone.get("out:" .. id), SEP)) do
    local t, text = line:match("^(%d+)|(.*)$")
    if t then msgs[#msgs + 1] = {me = true, text = text, t = tonumber(t)} end
  end
  table.sort(msgs, function(a, b) return a.t < b.t end)
  return msgs
end
local function sendTo(id, text)
  if #text == 0 then return end
  local ok, why = phone.send(id, text)
  if not ok then toast(why or "falhou") return end
  local lines = split(phone.get("out:" .. id), SEP)
  lines[#lines + 1] = string.format("%d|%s", math.floor(phone.time()), text)
  while #lines > 12 do table.remove(lines, 1) end
  phone.set("out:" .. id, table.concat(lines, SEP))
  rememberConv(id)
  S.input = ""
end
local function lastLine(id)
  local msgs = thread(id)
  local m = msgs[#msgs]
  if not m then return "Sem mensagens" end
  return (m.me and "Voce: " or "") .. m.text
end
function A.msg.draw()
  if S.sub == "new" then
    header("Nova conversa", back)
    txt(8, 40, "ID do destinatario", C.fg)
    field(6, 52, W - 12, S.input)
    button(6, 74, W - 12, 18, "Abrir conversa", function() A.msg.open() end, C.accent, C.black)
    local cs = phone.contacts() or {}
    if #cs > 0 then section(102, "CONTATOS") end
    for i = 1, math.min(#cs, 4) do
      local id = cs[i].id
      row(114 + (i - 1) * 27, cs[i].name, id, function() S.thread = id; S.sub = "thread"; S.input = "" end,
        {avatarId = id, avatarName = cs[i].name})
    end
    return
  end
  if S.sub == "thread" and S.thread then
    local id = S.thread
    local nm = contactName(id)
    box(1, 13, W, 20, C.card)
    button(3, 15, 16, 16, "<", function() S.sub = nil; S.input = "" end, C.card2, C.fg)
    avatar(23, 15, 16, id, nm)
    txt(43, 17, clip(nm or id, 16), C.fg)
    if nm then txt(43, 25, id, C.dim) end
    local msgs = thread(id)
    local y = H - 52
    for i = #msgs, 1, -1 do
      local m = msgs[i]
      local lines = wrap(m.text, 15)
      local hgt = #lines * 8 + 8
      y = y - hgt - 4
      if y < 36 then break end
      local bx = m.me and (W - 108) or 4
      rbox(bx, y, 104, hgt, m.me and C.mine or C.card2, 5)
      for k, l in ipairs(lines) do txt(bx + 6, y + 4 + (k - 1) * 8, l, C.fg) end
    end
    if #msgs == 0 then center(110, "Diga ola!", C.dim) end
    box(1, H - 48, W, 36, C.bar)
    rbox(4, H - 46, W - 44, 30, C.card, 6)
    local lines = wrap(S.input .. "_", 16)
    local first = math.max(1, #lines - 2)
    for i = first, #lines do txt(10, H - 43 + (i - first) * 8, lines[i], C.fg) end
    rbox(W - 36, H - 46, 32, 30, C.accent, 6)
    txt(W - 36 + 13, H - 34, ">", C.black)
    hit(W - 36, H - 46, 32, 30, function() sendTo(id, S.input) end)
    return
  end
  header("Mensagens", homeBack)
  local ids = convIds()
  if #ids == 0 then
    center(110, "Nenhuma conversa", C.dim)
    center(122, "Toque em + para comecar", C.dim)
  end
  for i = 1, math.min(#ids, 6) do
    local id = ids[i]
    local nm = contactName(id)
    row(36 + (i - 1) * 27, nm or id, clip(lastLine(id), 17), function() S.thread = id; S.sub = "thread"; S.input = "" end,
      {avatarId = id, avatarName = nm})
  end
  fab("+", function() S.sub = "new"; S.input = "" end)
end
function A.msg.open()
  if #S.input == 7 then S.thread = S.input; S.sub = "thread"; S.input = "" else toast("O ID tem 7 digitos") end
end
function A.msg.key(ch, code)
  if S.sub == "new" then typeKey(ch, A.msg.open, 7, true)
  elseif S.sub == "thread" and S.thread then typeKey(ch, function() sendTo(S.thread, S.input) end, 200) end
end

-- ---------- LOJA ----------
A.store = {}
function A.store.draw()
  header("Loja de apps", homeBack)
  local y = 36
  for _, a in ipairs(BUILTIN) do
    if a.optional then
      local on = installed(a)
      local id = a.id
      rbox(4, y, W - 8, 24, C.card, 4)
      drawIcon(a.icon, 8, y + 4, 1)
      txt(30, y + 8, clip(a.name, 8), C.fg)
      button(W - 62, y + 4, 54, 16, on and "Remover" or "Instalar", function()
        phone.set("app:" .. id, on and "0" or "1")
      end, on and C.card2 or C.ok, on and C.danger or C.black)
      y = y + 27
      if y > H - 60 then break end
    end
  end
  local mine = phone.apps() or {}
  if #mine > 0 and y < H - 70 then
    section(y + 2, "SEUS APPS"); y = y + 14
    for _, name in ipairs(mine) do
      if y > H - 56 then break end
      rbox(4, y, W - 8, 24, C.card, 4)
      drawIcon("custom", 8, y + 4, 1)
      txt(30, y + 8, clip(name, 8), C.fg)
      button(W - 62, y + 4, 54, 16, "Remover", function() phone.uninstall(name); A["x:" .. name] = nil end, C.card2, C.danger)
      y = y + 27
    end
  end
  for i, l in ipairs(wrap("Apps proprios: grave Lua numa EEPROM com rotulo app:Nome e use o celular agachado.", 23)) do
    txt(6, H - 54 + (i - 1) * 8, l, C.dim)
  end
end

-- ---------- CAMERA ----------
A.camera = {}
local function bracket(x, y, dx, dy, c)                -- cantos do visor
  box(dx > 0 and x or x - 9, y, 10, 2, c)
  box(dx > 0 and x or x - 1, dy > 0 and y or y - 9, 2, 10, c)
end
function A.camera.draw()
  header(S.cam.selfie and "Camera frontal" or "Camera", homeBack)
  -- visor: a cor magenta pura e transparente no quadro do celular; o jogo mostra a previa ao vivo ali
  rbox(4, 36, W - 8, 160, 0xFF00FF, 6)
  S.want = {x = 4, y = 36, w = W - 8, h = 160, selfie = S.cam.selfie}
  local c1 = C.fg
  bracket(12, 44, 1, 1, c1); bracket(W - 12, 44, -1, 1, c1)
  bracket(12, 188, 1, -1, c1); bracket(W - 12, 188, -1, -1, c1)
  box(W / 2 - 5, 115, 11, 1, c1); box(W / 2, 110, 1, 11, c1)
  local hint = S.cam.selfie and "Selfie: arraste p/ mirar" or "Arraste p/ mirar"
  txt(math.floor((W - #hint * CW) / 2) + 1, 176, hint, C.fg, 0x000000)
  local n = phone.photoCount()
  local cnt = n .. "/8"
  txt(W - 8 - #cnt * CW, 40, cnt, C.fg, 0x000000)
  -- controles
  button(8, 208, 40, 26, S.cam.selfie and "Tras." or "Frente", function() S.cam.selfie = not S.cam.selfie end, C.card2, C.fg)
  rbox(W / 2 - 15, 205, 30, 30, C.fg, 15)
  rbox(W / 2 - 12, 208, 24, 24, S.cam.busyUntil > computer.uptime() and C.dim or C.accent, 12)
  hit(W / 2 - 15, 205, 30, 30, function()
    if S.cam.busyUntil > computer.uptime() then return end
    if phone.takePhoto(S.cam.selfie) then S.cam.busyUntil = computer.uptime() + 4
    else toast("Camera indisponivel") end
  end)
  button(W - 48, 208, 40, 26, "Fotos", function() goto_app("gallery") end, C.card2, C.fg)
end
function A.camera.key(ch, code)
  if ch == 32 or ch == 13 then
    if S.cam.busyUntil <= computer.uptime() and phone.takePhoto(S.cam.selfie) then S.cam.busyUntil = computer.uptime() + 4 end
  end
end

-- ---------- GALERIA ----------
A.gallery = {}
function A.gallery.draw()
  local n = phone.photoCount()
  if S.sub == "view" and n > 0 then
    if S.photo > n then S.photo = n end
    if S.photo < 1 then S.photo = 1 end
    local w, h, data = phone.photo(S.photo, 2)
    if w then
      rbox(10, 13, w + 4, h + 4, C.card, 4)
      gpu.blit(12, 15, w, h, data)
    end
    local bg = mix(C.bar, 0xFFFFFF, 0.2)
    button(4, 232, 22, 13, "<", function() if S.photo > 1 then S.photo = S.photo - 1 end end, bg, C.fg)
    button(30, 232, 40, 13, "Sair", function() S.sub = nil end, bg, C.fg)
    button(74, 232, 40, 13, "Del", function() phone.deletePhoto(S.photo); if S.photo > 1 then S.photo = S.photo - 1 end end, bg, C.danger)
    button(118, 232, 22, 13, ">", function() if S.photo < n then S.photo = S.photo + 1 end end, bg, C.fg)
    return
  end
  S.sub = nil
  header("Fotos", homeBack)
  if n == 0 then
    center(104, "Nenhuma foto ainda", C.dim)
    center(116, "Abra a Camera", C.dim)
    button(30, 136, 84, 18, "Abrir camera", function() goto_app("camera") end, C.accent, C.black)
    return
  end
  for i = 1, n do
    local col, rw = (i - 1) % 4, math.floor((i - 1) / 4)
    local x, y = 4 + col * 35, 36 + rw * 60
    local w, h, data = phone.photo(i, -2)
    rbox(x - 1, y - 1, 32, 56, C.card, 3)
    if w then gpu.blit(x, y, w, h, data) end
    hit(x - 1, y - 1, 32, 56, function() S.photo = i; S.sub = "view" end)
  end
  section(H - 34, n .. " de 8 fotos")
end

-- ---------- CONFIGURACOES ----------
A.settings = {}
local function setPinFlow()
  if S.sub == "pin_old" then
    S.tmp = {old = S.input}; S.input = ""; S.sub = "pin_new"
  elseif S.sub == "pin_new" then
    local old = S.tmp and S.tmp.old or ""
    local ok = phone.setPin(old, S.input)
    toast(ok and (S.input == "" and "Senha removida" or "Senha alterada") or "Falhou (4 a 12 digitos, senha atual certa)")
    S.sub = nil; S.input = ""
  end
end
function A.settings.draw()
  local sub = S.sub
  if sub == "net" then
    header("Rede e chip", back)
    local cell, wifi, sim, net = netInfo()
    local rows = {
      {"ID", phone.id(), C.accent},
      {"Chip SIM", sim and "inserido" or "nao", sim and C.ok or C.danger},
      {"Celular", sim and (cell > 0 and (cell .. "/4") or "sem sinal") or "sem chip", (sim and cell > 0) and C.ok or C.danger},
      {"Wi-Fi", wifi > 0 and (wifi .. "/3") or "sem sinal", wifi > 0 and C.ok or C.danger},
      {"Internet", net and "conectado" or "offline", net and C.ok or C.danger},
    }
    for i, r in ipairs(rows) do
      local y = 36 + (i - 1) * 24
      rbox(4, y, W - 8, 21, C.card, 4)
      txt(10, y + 7, r[1], C.dim)
      txt(W - 10 - #r[2] * CW, y + 7, r[2], r[3])
    end
    for i, l in ipairs(wrap("Celular: chip SIM e antena em ponto alto. Wi-Fi: perto de um roteador.", 22)) do
      txt(6, 164 + (i - 1) * 8, l, C.dim)
    end
  elseif sub == "pin_old" or sub == "pin_new" then
    header("Senha", back)
    local msg = sub == "pin_old" and "Senha atual (vazio se nao tem)" or "Nova senha (4-12), vazio remove"
    for i, l in ipairs(wrap(msg, 22)) do txt(8, 42 + (i - 1) * 8, l, C.dim) end
    field(6, 70, W - 12, S.input, true)
    button(6, 96, 64, 18, "Confirmar", setPinFlow, C.accent, C.black)
    button(74, 96, 64, 18, "Cancelar", back, C.card, C.danger)
  elseif sub == "wall" then
    header("Papel de parede", back)
    local cur = wallIndex()
    for i, w in ipairs(WALLS) do
      local col, rw = (i - 1) % 3, math.floor((i - 1) / 3)
      local x, y = 6 + col * 46, 40 + rw * 74
      rbox(x - 2, y - 2, 42, 68, cur == i and C.accent or C.card, 5)
      vgrad(x, y, 38, 64, w[1], w[2], 8)
      hit(x - 2, y - 2, 42, 68, function() phone.set("wall", tostring(i)) end)
    end
  elseif sub == "sys" then
    header("Sistema", back)
    local os = phone.osInfo()
    rbox(4, 36, W - 8, 24, C.card, 4)
    txt(10, 44, "Em uso", C.dim); txt(W - 10 - #os * CW, 44, os, os == "NeoOS" and C.ok or C.warn)
    local info = "Crie seu proprio sistema: grave o codigo Lua numa EEPROM e use o celular agachado com ela na outra mao. Se falhar 2 vezes, volta o NeoOS."
    for i, l in ipairs(wrap(info, 22)) do txt(8, 72 + (i - 1) * 8, l, C.dim) end
    button(6, 140, W - 12, 20, "Restaurar NeoOS", function() phone.resetOS() end, C.card, C.danger)
  elseif sub == "about" then
    header("Sobre", back)
    drawIcon("logo", W / 2 - 16, 44, 2)
    center(86, "NeoOS 3.0", C.fg)
    center(98, "NeoComputers", C.dim)
    local rows = {
      {"RAM", math.floor(computer.totalMemory() / 1024) .. " KB"},
      {"Ligado", math.floor(computer.uptime()) .. " s"},
      {"ID", phone.id()},
      {"Fotos", phone.photoCount() .. " / 8"},
    }
    for i, r in ipairs(rows) do
      local y = 118 + (i - 1) * 22
      rbox(4, y, W - 8, 19, C.card, 4)
      txt(10, y + 6, r[1], C.dim); txt(W - 10 - #r[2] * CW, y + 6, r[2], C.fg)
    end
  else
    header("Configuracoes", homeBack)
    local items = {
      {"Rede e chip", "net", "msg"}, {"Senha", "pin_old", "gps"}, {"Papel de parede", "wall", "weather"},
      {"Sistema", "sys", "term"}, {"Sobre", "about", "logo"},
    }
    for i, it in ipairs(items) do
      row(36 + (i - 1) * 27, it[1], nil, function() S.sub = it[2]; S.input = ""; S.tmp = nil end, {icon = it[3]})
    end
    button(6, 36 + 5 * 27 + 6, W - 12, 20, "Reiniciar celular", function() computer.shutdown(true) end, C.card, C.warn)
  end
end
function A.settings.key(ch, code)
  if S.sub == "pin_old" or S.sub == "pin_new" then typeKey(ch, setPinFlow, 12, true) end
end

-- ---------- TERMINAL ----------
A.term = {lines = {"NeoOS Lua. Digite 'help'."}}
function A.term.out(s) for _, l in ipairs(wrap(tostring(s), 23)) do A.term.lines[#A.term.lines + 1] = l end
  while #A.term.lines > 60 do table.remove(A.term.lines, 1) end end
function A.term.run()
  local s = S.input; S.input = ""
  A.term.out("> " .. s)
  if s == "help" then
    A.term.out("Exemplos: 1+2*3 ; phone.id() ; phone.signal()")
  elseif s ~= "" then
    local f = load("return " .. s, "=term", "t", _G) or load(s, "=term", "t", _G)
    if f then
      local ok, v = pcall(f)
      A.term.out(ok and tostring(v) or ("erro: " .. tostring(v)))
    else
      A.term.out("erro de sintaxe")
    end
  end
end
function A.term.draw()
  header("Terminal", homeBack)
  box(1, 31, W, H - 44, 0x05080D)
  local first = math.max(1, #A.term.lines - 24)
  for i = first, #A.term.lines do
    local l = A.term.lines[i]
    txt(4, 35 + (i - first) * 8, l, l:sub(1, 1) == ">" and C.ok or C.fg)
  end
  rbox(4, H - 34, W - 8, 16, C.card, 4)
  txt(8, H - 30, clip("> " .. S.input .. "_", 22), C.ok)
end
function A.term.key(ch, code) typeKey(ch, A.term.run, 120) end

-- ---------- CALCULADORA ----------
A.calc = {expr = "", res = ""}
local KEYS = {"7","8","9","/","4","5","6","*","1","2","3","-","0",".","=","+"}
function A.calc.press(k)
  if k == "=" then
    if A.calc.expr:match("^[%d%+%-%*/%. ]+$") then
      local f = load("return " .. A.calc.expr, "=calc", "t", {})
      if f then
        local ok, v = pcall(f)
        A.calc.res = ok and tostring(v) or "erro"
      else A.calc.res = "erro" end
    else A.calc.res = "erro" end
  elseif #A.calc.expr < 40 then A.calc.expr = A.calc.expr .. k end
end
function A.calc.draw()
  header("Calculadora", homeBack)
  rbox(4, 36, W - 8, 40, C.card, 6)
  local e = A.calc.expr .. "_"
  if #e > 22 then e = e:sub(-22) end
  txt(W - 10 - #e * CW, 42, e, C.dim)
  local res = clip(A.calc.res, 22)
  txt(W - 10 - #res * CW, 58, res, C.ok)
  for i, k in ipairs(KEYS) do
    local col, rw2 = (i - 1) % 4, math.floor((i - 1) / 4)
    local op = k:match("%d") == nil and k ~= "."
    local bg = op and C.accent2 or C.card
    if k == "=" then bg = C.accent end
    button(4 + col * 35, 84 + rw2 * 32, 33, 29, k, function() A.calc.press(k) end, bg, (k == "=") and C.black or C.fg)
  end
  button(4, 84 + 4 * 32, 68, 26, "C", function() A.calc.expr = ""; A.calc.res = "" end, C.card, C.danger)
  button(76, 84 + 4 * 32, 64, 26, "<", function() A.calc.expr = A.calc.expr:sub(1, -2) end, C.card, C.fg)
end
function A.calc.key(ch, code)
  if ch == 13 then A.calc.press("=")
  elseif ch == 8 then A.calc.expr = A.calc.expr:sub(1, -2)
  elseif ch and ch >= 32 and ch < 127 then
    local k = string.char(ch)
    if k:match("[%d%+%-%*/%.]") then A.calc.press(k) end
  end
end

-- ---------- NOTAS ----------
A.notes = {text = nil}
function A.notes.draw()
  if A.notes.text == nil then A.notes.text = phone.get("note") or "" end
  header("Notas", homeBack)
  rbox(4, 36, W - 8, H - 84, mix(C.warn, C.bg, 0.86), 6)
  local lines = wrap(A.notes.text .. "_", 21)
  local first = math.max(1, #lines - 20)
  for i = first, #lines do txt(10, 42 + (i - first) * 8, lines[i], C.fg) end
  button(6, H - 42, 64, 20, "Salvar", function() phone.set("note", A.notes.text); toast("Nota salva") end, C.ok, C.black)
  button(74, H - 42, 64, 20, "Limpar", function() A.notes.text = "" end, C.card, C.danger)
end
function A.notes.key(ch, code)
  if A.notes.text == nil then A.notes.text = "" end
  if ch == 13 then A.notes.text = A.notes.text .. NL
  elseif ch == 8 then A.notes.text = A.notes.text:sub(1, -2)
  elseif ch and ch >= 32 and ch < 127 and #A.notes.text < 1000 then A.notes.text = A.notes.text .. string.char(ch) end
end

-- ---------- RELOGIO / CRONOMETRO ----------
A.clock = {running = false, start = 0, acc = 0}
function A.clock.draw()
  header("Relogio", homeBack)
  local c, day = clock()
  rbox(4, 38, W - 8, 74, C.card, 8)
  bigCentered(52, c, 6, C.fg)
  center(94, "Dia " .. day, C.dim)
  local el = A.clock.acc + (A.clock.running and (computer.uptime() - A.clock.start) or 0)
  rbox(4, 120, W - 8, 52, C.card, 8)
  txt(12, 126, "CRONOMETRO", C.dim)
  local t = string.format("%02d:%04.1f", math.floor(el / 60), el % 60)
  gpu.text(math.floor((W - #t * CW) / 2) + 1, 144, t, A.clock.running and C.ok or C.accent)
  button(6, 182, 64, 22, A.clock.running and "Parar" or "Iniciar", function()
    if A.clock.running then A.clock.acc = A.clock.acc + (computer.uptime() - A.clock.start); A.clock.running = false
    else A.clock.start = computer.uptime(); A.clock.running = true end
  end, A.clock.running and C.warn or C.ok, C.black)
  button(74, 182, 64, 22, "Zerar", function() A.clock.acc = 0; A.clock.start = computer.uptime() end, C.card, C.danger)
end

-- ---------- GPS ----------
A.gps = {}
function A.gps.draw()
  header("GPS", homeBack)
  local x, y, z, yaw, dim = phone.pos()
  rbox(4, 36, W - 8, 52, C.card, 6)
  txt(12, 42, string.format("X %d", math.floor(x)), C.fg)
  txt(12, 54, string.format("Y %d", math.floor(y)), C.fg)
  txt(12, 66, string.format("Z %d", math.floor(z)), C.fg)
  txt(W - 10 - #clip(dim or "", 9) * CW, 42, clip(dim or "", 9), C.dim)
  local a = ((yaw % 360) + 360) % 360
  local dirs = {{"S", 0}, {"O", 90}, {"N", 180}, {"L", 270}}
  local name = "N"
  local best = 999
  for _, d in ipairs(dirs) do
    local diff = math.abs(((a - d[2] + 540) % 360) - 180)
    if diff < best then best = diff; name = d[1] end
  end
  rbox(32, 98, 80, 80, C.card, 40)
  rbox(36, 102, 72, 72, C.bg, 36)
  txt(69, 104, "N", C.danger); txt(69, 164, "S", C.dim); txt(40, 134, "O", C.dim); txt(98, 134, "L", C.dim)
  local rad = math.rad(a)
  local px, py = 72 + math.floor(-math.sin(rad) * 22 + 0.5), 138 - math.floor(math.cos(rad) * -22 + 0.5)
  rbox(px - 3, py - 3, 7, 7, C.accent, 3)
  center(190, "Olhando para " .. name, C.ok)
  if x ~= x then center(206, "sem posicao", C.danger) end
end

-- ---------- CLIMA ----------
A.weather = {}
function A.weather.draw()
  header("Clima", homeBack)
  local w = phone.weather()
  local t = phone.time() % 24000
  local night = t >= 13000
  local bg1, bg2 = 0x2A6FB5, 0x7BC6FF
  if night then bg1, bg2 = 0x0B1630, 0x1E3A6E end
  if w ~= 0 then bg1, bg2 = 0x39434F, 0x6B7886 end
  rbox(4, 36, W - 8, 100, bg2, 8)
  vgrad(8, 38, W - 16, 48, bg1, bg2, 8)
  if w == 0 then
    if night then rbox(60, 56, 24, 24, 0xE8EEF4, 12); rbox(68, 52, 20, 20, bg1, 10)
    else rbox(58, 52, 30, 30, 0xFFD84A, 15) end
  else
    rbox(38, 66, 68, 28, 0xD6DEE6, 12); rbox(52, 54, 44, 28, 0xD6DEE6, 14)
    for i = 0, 4 do box(46 + i * 12, 100 + (i % 2) * 5, 2, 9, C.accent) end
    if w == 2 then
      box(70, 90, 6, 3, 0xFFE066); box(66, 93, 8, 3, 0xFFE066); box(68, 96, 6, 6, 0xFFE066)
    end
  end
  local names = {[0] = "Limpo", [1] = "Chuva", [2] = "Tempestade"}
  center(112, names[w] or "?", C.white)
  rbox(4, 144, W - 8, 24, C.card, 4)
  txt(10, 152, "Periodo", C.dim); txt(W - 10 - (night and 5 or 3) * CW, 152, night and "Noite" or "Dia", C.fg)
  for i, l in ipairs(wrap(w == 0 and "Bom para sair." or "Melhor ficar abrigado.", 22)) do txt(8, 178 + (i - 1) * 8, l, C.dim) end
end

-- ---------- COBRA ----------
A.snake = {}
local G, CELL, OX, OY = 15, 8, 12, 46
local function snakeReset()
  local s = A.snake
  s.body = {{7, 7}, {6, 7}, {5, 7}}
  s.dir = {1, 0}; s.next = {1, 0}; s.dead = false; s.score = 0
  s.food = {11, 7}
end
local function snakeFood()
  local s = A.snake
  for _ = 1, 100 do
    local fx, fy = math.random(0, G - 1), math.random(0, G - 1)
    local free = true
    for _, b in ipairs(s.body) do if b[1] == fx and b[2] == fy then free = false end end
    if free then s.food = {fx, fy} return end
  end
end
function A.snake.step()
  local s = A.snake
  if not s.body then snakeReset() end
  if s.dead then return end
  s.dir = s.next
  local h = s.body[1]
  local nx, ny = h[1] + s.dir[1], h[2] + s.dir[2]
  if nx < 0 or ny < 0 or nx >= G or ny >= G then s.dead = true return end
  for _, b in ipairs(s.body) do if b[1] == nx and b[2] == ny then s.dead = true return end end
  table.insert(s.body, 1, {nx, ny})
  if nx == s.food[1] and ny == s.food[2] then s.score = s.score + 1; snakeFood() else table.remove(s.body) end
end
function A.snake.turn(dx, dy)
  local s = A.snake
  if s.dir and (s.dir[1] == -dx and s.dir[2] == -dy) then return end
  s.next = {dx, dy}
end
function A.snake.draw()
  local s = A.snake
  if not s.body then snakeReset() end
  header("Cobra  " .. s.score .. " pts", homeBack)
  rbox(OX - 4, OY - 4, G * CELL + 8, G * CELL + 8, C.card2, 6)
  box(OX, OY, G * CELL, G * CELL, 0x0B1A12)
  rbox(OX + s.food[1] * CELL + 1, OY + s.food[2] * CELL + 1, CELL - 2, CELL - 2, C.danger, 3)
  for i, b in ipairs(s.body) do
    rbox(OX + b[1] * CELL + 1, OY + b[2] * CELL + 1, CELL - 2, CELL - 2, i == 1 and 0x9CFF9C or C.ok, 2)
  end
  if s.dead then
    rbox(22, 90, 100, 44, C.bar, 6)
    center(98, "Fim de jogo", C.danger)
    button(40, 112, 64, 16, "Jogar", function() snakeReset() end, C.ok, C.black)
  end
  button(52, 176, 40, 22, "^", function() A.snake.turn(0, -1) end, C.card, C.fg)
  button(8, 200, 40, 22, "<", function() A.snake.turn(-1, 0) end, C.card, C.fg)
  button(96, 200, 40, 22, ">", function() A.snake.turn(1, 0) end, C.card, C.fg)
  button(52, 224, 40, 20, "v", function() A.snake.turn(0, 1) end, C.card, C.fg)
end
function A.snake.key(ch, code)
  if ch == 119 then A.snake.turn(0, -1) elseif ch == 115 then A.snake.turn(0, 1)
  elseif ch == 97 then A.snake.turn(-1, 0) elseif ch == 100 then A.snake.turn(1, 0) end
end

-- ---------- moldura do sistema ----------
local function chrome()
  statusBar(S.locked or S.app == "home")
  if not S.locked then
    if S.app ~= "home" then box(1, H - 11, W, 12, C.bar) end
    rbox(math.floor(W / 2) - 16, H - 7, 32, 3, mix(C.fg, 0x000000, 0.35), 1)
    hit(1, H - 11, W, 12, function() if S.app == "home" then S.page = 1 else goto_app("home") end end)
  end
  if S.toast and computer.uptime() < S.toastUntil then
    rbox(8, 15, W - 16, 14, C.accent, 6)
    center(18, clip(S.toast, 21), C.black)
  end
end

local function syncPreview()
  local w = S.want
  local key = "off"
  if w and not S.locked then key = w.x .. "," .. w.y .. "," .. w.w .. "," .. w.h .. "," .. tostring(w.selfie) end
  if key ~= S.sentPrev then
    S.sentPrev = key
    pcall(function()
      if key == "off" then phone.preview(false) else phone.preview(w.x, w.y, w.w, w.h, w.selfie) end
    end)
  end
end

local function redraw()
  S.hits = {}
  S.want = nil
  local app
  if S.locked then app = A.lock else app = currentApp() end
  local okW = pcall(function()
    if S.locked or S.app == "home" then wallpaper(1, H) else box(1, 1, W, H, C.bg) end
  end)
  if not okW then box(1, 1, W, H, C.bg) end
  local ok, err = pcall(app.draw or function() end)
  if not ok then toast("Erro: " .. tostring(err)) end
  local okC, errC = pcall(chrome)
  if not okC then toast("Erro: " .. tostring(errC)) end
  syncPreview()
end

-- abertura: logo do NeoOS com barra de progresso
vgrad(1, 1, W, H, 0x101A33, 0x05080D, 16)
drawIcon("logo", 56, 92, 2)
center(138, "NeoOS", C.fg)
center(150, "3.0", C.dim)
rbox(36, 190, 72, 4, mix(C.fg, 0x000000, 0.8), 2)
for i = 1, 6 do
  rbox(36, 190, math.floor(72 * i / 6), 4, C.accent, 2)
  computer.pullSignal(0.2)
end

S.locked = true
wallIndex()
redraw()
while true do
  local timeout = 5
  if S.app == "snake" and not S.locked then timeout = 0.25
  elseif S.app == "clock" and A.clock.running then timeout = 0.2
  elseif S.cam.busyUntil > computer.uptime() then timeout = 1 end
  local ev, a, b, c, d = computer.pullSignal(timeout)
  if ev == "touch" then
    for i = #S.hits, 1, -1 do
      local h = S.hits[i]
      if b >= h.x and b < h.x + h.w and c >= h.y and c < h.y + h.h then
        local ok, err = pcall(h.fn)
        if not ok then toast("Erro: " .. tostring(err)) end
        break
      end
    end
  elseif ev == "key_down" then
    local app = S.locked and A.lock or currentApp()
    if app and app.key then
      local ok, err = pcall(app.key, b, c)
      if not ok then toast("Erro: " .. tostring(err)) end
    end
  elseif ev == "phone_message" then
    S.unread = S.unread + 1
    toast("Msg de " .. clip(contactName(a) or a, 14))
  elseif ev == "phone_photo" then
    S.cam.busyUntil = 0
    S.photo = tonumber(a) or 1
    toast("Foto salva")
  elseif ev == "phone_wake" then
    S.locked = true; S.pin = ""; S.pinMsg = nil; S.app = "home"; S.sub = nil
  elseif ev == nil then
    if S.app == "snake" and not S.locked then A.snake.step() end
  end
  local okR, errR = pcall(redraw)
  if not okR then toast("Erro: " .. tostring(errR)) end
end
