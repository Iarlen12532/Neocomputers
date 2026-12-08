-- NeoOS 2.0 - sistema do celular NeoComputers (Lua 5.2, roda na VM do mod).
-- Tela 144x256 px. Sinais: touch(addr,x,y,botao), key_down(addr,char,codigo), phone_message(deId,texto),
-- phone_signal(), phone_wake(). Para criar o seu proprio sistema, veja docs/CELULAR.md.
local gpu, phone, modem = component.gpu, component.phone, component.modem
local W, H, CW, CH = 144, 256, 6, 8
local NL, SEP = string.char(10), string.char(30)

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
  custom = {pal = {a = 0x64748B, w = 0xFFFFFF}, rows = {
    "..aaaaaaaaaaaa..", ".aaaaaaaaaaaaaa.", "aaaaaaaaaaaaaaaa", "aaaaaaaaaaaaaaaa", "aaaaaawaaawaaaaa", "aaaaaawaaawaaaaa", "aaaaawaaaaawaaaa", "aaaawaaaaaaawaaa",
    "aaaawaaaaaaawaaa", "aaaawaaaaaaawaaa", "aaaaawaaaaawaaaa", "aaaaaawaaawaaaaa", "aaaaaawaaawaaaaa", "aaaaaaaaaaaaaaaa", ".aaaaaaaaaaaaaa.", "..aaaaaaaaaaaa.."}},
  logo = {pal = {a = 0x2563EB, w = 0xFFFFFF, b = 0x38BDF8}, rows = {
    "..aaaaaaaaaaaa..", ".aaaaaaaaaaaaaa.", "aaaaaaaaaaaaaaaa", "aaawwaaaaaawwaaa", "aaawwwaaaaawwaaa", "aaawwwwaaaawwaaa", "aaawwawwaaawwaaa", "aaawwaawwaawwaaa",
    "aaawwaaawwawwaaa", "aaawwaaaawwwwaaa", "aaawwaaaaawwwaaa", "aaawwaaaaaawwaaa", "aaawwaaaaaawwaaa", "aabbbbbbbbbbbbaa", ".aaaaaaaaaaaaaa.", "..aaaaaaaaaaaa.."}},
}
-- END ICONS

local C = {
  bg = 0x0E1621, bar = 0x080D14, fg = 0xE8EEF4, dim = 0x7F8C9B, accent = 0x3DA5FF,
  ok = 0x4ADE80, warn = 0xFFB347, card = 0x1B2733, card2 = 0x243447, danger = 0xFF5A5A, black = 0x000000,
}
local WALLS = {{0x1E3A6E, 0x0A0F1C}, {0x4B2A7A, 0x120A26}, {0x137A62, 0x06231D}, {0x8A3A22, 0x1E0D08},
  {0x2A6FB5, 0x7BC6FF}, {0x2B2B2B, 0x000000}}

local S = {app = "home", sub = nil, input = "", hits = {}, unread = 0, toast = nil, toastUntil = 0,
  locked = true, pin = "", pinMsg = nil, page = 1, thread = nil, tmp = nil}

-- ---------- utilidades ----------
local function box(x, y, w, h, c) if w > 0 and h > 0 then gpu.fill(x, y, w, h, c) end end
local function txt(x, y, s, c, bg) gpu.text(x, y, tostring(s), c or C.fg, bg) end
local function rbox(x, y, w, h, c, r)
  r = r or 2
  box(x + r, y, w - 2 * r, h, c); box(x, y + r, w, h - 2 * r, c)
end
local function clip(s, n)
  s = tostring(s)
  if #s > n then return s:sub(1, n - 1) .. "~" end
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
local function button(x, y, w, h, label, fn, bg, fg)
  rbox(x, y, w, h, bg or C.card, 2)
  txt(x + math.floor((w - #label * CW) / 2), y + math.floor((h - CH) / 2), label, fg or C.fg)
  S.hits[#S.hits + 1] = {x = x, y = y, w = w, h = h, fn = fn}
end
local function hit(x, y, w, h, fn) S.hits[#S.hits + 1] = {x = x, y = y, w = w, h = h, fn = fn} end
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

-- icones em pixel art (16x16) ampliados, desenhados em faixas
local function drawIcon(name, x, y, sc)
  local ic = ICON[name] or ICON.custom
  if not ic then return end
  for r, row in ipairs(ic.rows) do
    local i = 1
    while i <= #row do
      local ch = row:sub(i, i)
      if ch ~= "." then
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

local function wallIndex() return tonumber(phone.get("wall") or "1") or 1 end
local function wallpaper(y0, h)
  local w = WALLS[wallIndex()] or WALLS[1]
  local bands = 16
  local a, b = w[1], w[2]
  for i = 0, bands - 1 do
    local t = i / (bands - 1)
    local function mix(sh)
      local ca, cb = math.floor(a / sh) % 256, math.floor(b / sh) % 256
      return math.floor(ca + (cb - ca) * t)
    end
    local col = mix(65536) * 65536 + mix(256) * 256 + mix(1)
    local by = y0 + math.floor(h * i / bands)
    box(1, by, W, math.ceil(h / bands) + 1, col)
  end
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
  box(1, 1, W, 12, onWall and C.bar or C.bar)
  local clk = clock()
  txt(4, 3, clk, C.fg)
  local cell, wifi, sim = netInfo()
  -- barras de celular
  for i = 1, 4 do
    local bh = 2 + i * 2
    box(W - 62 + i * 4, 11 - bh, 3, bh, (sim and i <= cell) and C.fg or C.card2)
  end
  if not sim then txt(W - 62, 3, "x", C.danger) end
  -- wi-fi
  local wc = wifi > 0 and C.accent or C.card2
  box(W - 40, 4, 9, 2, (wifi >= 3) and wc or C.card2)
  box(W - 38, 6, 5, 2, (wifi >= 2) and wc or C.card2)
  box(W - 36, 8, 1, 2, (wifi >= 1) and wc or C.card2)
  if S.unread > 0 then txt(46, 3, "*" .. S.unread, C.warn) end
  txt(W - 28, 3, "Neo", C.dim)
end

-- ---------- apps (cadastro) ----------
local BUILTIN = {
  {id = "msg", name = "Mensagens", icon = "msg"},
  {id = "contacts", name = "Contatos", icon = "contacts"},
  {id = "store", name = "Loja", icon = "store"},
  {id = "settings", name = "Config", icon = "settings"},
  {id = "term", name = "Terminal", icon = "term", optional = true},
  {id = "calc", name = "Calc", icon = "calc", optional = true},
  {id = "notes", name = "Notas", icon = "notes", optional = true},
  {id = "clock", name = "Relogio", icon = "clock", optional = true},
  {id = "gps", name = "GPS", icon = "gps", optional = true},
  {id = "weather", name = "Clima", icon = "weather", optional = true},
  {id = "snake", name = "Cobra", icon = "snake", optional = true},
}
local function installed(a) return (not a.optional) or phone.get("app:" .. a.id) == "1" end
local function appList()
  local list = {}
  for _, a in ipairs(BUILTIN) do if installed(a) then list[#list + 1] = a end end
  for _, name in ipairs(phone.apps() or {}) do
    list[#list + 1] = {id = "x:" .. name, name = name, icon = "custom", custom = true}
  end
  return list
end

local A = {}

-- API para apps do usuario (e referencia para quem cria sistema proprio)
local API = {W = W, H = H, CW = CW, CH = CH, C = C, box = box, txt = txt, rbox = rbox, clip = clip, wrap = wrap,
  button = button, hit = hit, toast = toast, big = big, typeKey = typeKey, icon = drawIcon,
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
      txt(4, 20, "Erro no app:", C.danger)
      for i, l in ipairs(wrap(tostring(err), 22)) do txt(4, 30 + i * 8, l, C.fg) end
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
  wallpaper(1, H)
  drawIcon("logo", 4, 16, 1)
  local c, day = clock()
  bigCentered(36, c, 5, C.fg)
  local d = "Dia " .. day
  txt(math.floor((W - #d * CW) / 2) + 1, 72, d, C.fg)
  if phone.hasPin() then
    txt(math.floor((W - 14 * CW) / 2) + 1, 92, "Digite a senha", C.dim)
    local dots = string.rep("*", #S.pin)
    txt(math.floor((W - #dots * CW) / 2) + 1, 104, dots, C.fg)
    if S.pinMsg then txt(math.floor((W - #S.pinMsg * CW) / 2) + 1, 116, S.pinMsg, C.danger) end
    local keys = {"1","2","3","4","5","6","7","8","9","<","0","OK"}
    for i, k in ipairs(keys) do
      local col, row = (i - 1) % 3, math.floor((i - 1) / 3)
      local fn
      if k == "<" then fn = function() S.pin = S.pin:sub(1, -2) end
      elseif k == "OK" then fn = tryUnlock
      else fn = function() if #S.pin < 12 then S.pin = S.pin .. k end end end
      button(18 + col * 36, 128 + row * 28, 32, 24, k, fn, C.card, k == "OK" and C.ok or C.fg)
    end
  else
    txt(math.floor((W - 20 * CW) / 2) + 1, 150, "Toque para desbloquear", C.fg)
    hit(1, 20, W, H - 40, function() S.locked = false; S.app = "home" end)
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
  wallpaper(1, H)
  local c, day = clock()
  bigCentered(18, c, 3, C.fg)
  local list = appList()
  local perPage = 9
  local pages = math.max(1, math.ceil(#list / perPage))
  if S.page > pages then S.page = pages end
  local first = (S.page - 1) * perPage
  for i = 1, perPage do
    local a = list[first + i]
    if a then
      local col, row = (i - 1) % 3, math.floor((i - 1) / 3)
      local x, y = 10 + col * 44, 52 + row * 54
      drawIcon(a.icon, x, y, 2)
      local label = clip(a.name, 7)
      txt(x + math.floor((32 - #label * CW) / 2), y + 35, label, C.fg)
      if a.id == "msg" and S.unread > 0 then
        box(x + 24, y - 3, 12, 10, C.danger)
        txt(x + 26, y - 2, math.min(S.unread, 9), C.fg, C.danger)
      end
      local id = a.id
      hit(x, y, 32, 44, function()
        if id == "msg" then S.unread = 0 end
        goto_app(id)
      end)
    end
  end
  if pages > 1 then
    button(8, 214, 20, 14, "<", function() S.page = math.max(1, S.page - 1) end, C.card, C.fg)
    button(W - 28, 214, 20, 14, ">", function() S.page = math.min(pages, S.page + 1) end, C.card, C.fg)
    local p = S.page .. "/" .. pages
    txt(math.floor((W - #p * CW) / 2) + 1, 217, p, C.fg)
  end
end

-- ---------- CONTATOS ----------
A.contacts = {}
local function contactName(id)
  for _, c in ipairs(phone.contacts() or {}) do if c.id == id then return c.name end end
  return nil
end
function A.contacts.draw()
  if S.sub == "add1" or S.sub == "add2" then
    txt(4, 18, S.sub == "add1" and "Nome do contato:" or "ID (7 digitos):", C.fg)
    box(3, 30, W - 6, 14, C.card)
    txt(6, 33, clip(S.input .. "_", 22), C.fg)
    button(3, 50, 66, 14, "OK", function() A.contacts.next() end, C.ok, C.black)
    button(75, 50, 66, 14, "Cancelar", function() S.sub = nil; S.input = "" end, C.card, C.danger)
    return
  end
  if S.sub == "opts" then
    local c = S.tmp
    txt(4, 18, c.name, C.fg); txt(4, 28, "ID " .. c.id, C.dim)
    button(3, 44, W - 6, 18, "Enviar mensagem", function() S.thread = c.id; goto_app("msg"); S.sub = "thread" end, C.accent, C.black)
    button(3, 68, W - 6, 18, "Remover", function() phone.removeContact(c.id); S.sub = nil end, C.card, C.danger)
    button(3, 92, W - 6, 18, "Voltar", function() S.sub = nil end)
    return
  end
  txt(4, 16, "Meu ID: " .. phone.id(), C.accent)
  local list = phone.contacts() or {}
  if #list == 0 then txt(4, 34, "Sem contatos.", C.dim) end
  for i = 1, math.min(#list, 12) do
    local c = list[i]
    local y = 28 + (i - 1) * 16
    box(3, y, W - 6, 14, C.card)
    txt(6, y + 3, clip(c.name, 10) .. " " .. c.id, C.fg)
    hit(3, y, W - 6, 14, function() S.tmp = c; S.sub = "opts" end)
  end
  button(3, H - 30, W - 6, 14, "+ Novo contato", function() S.sub = "add1"; S.input = ""; S.tmp = {} end, C.ok, C.black)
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
function A.msg.draw()
  if S.sub == "new" then
    txt(4, 18, "ID do destinatario:", C.fg)
    box(3, 30, W - 6, 14, C.card)
    txt(6, 33, S.input .. "_", C.fg)
    button(3, 50, 66, 14, "Abrir", function() A.msg.open() end, C.ok, C.black)
    button(75, 50, 66, 14, "Voltar", function() S.sub = nil; S.input = "" end, C.card, C.danger)
    local cs = phone.contacts() or {}
    for i = 1, math.min(#cs, 8) do
      local y = 72 + (i - 1) * 16
      box(3, y, W - 6, 14, C.card)
      txt(6, y + 3, clip(cs[i].name, 10) .. " " .. cs[i].id, C.fg)
      local id = cs[i].id
      hit(3, y, W - 6, 14, function() S.thread = id; S.sub = "thread"; S.input = "" end)
    end
    return
  end
  if S.sub == "thread" and S.thread then
    local id = S.thread
    box(1, 13, W, 14, C.card)
    txt(4, 16, clip(contactName(id) or id, 22), C.fg)
    button(W - 24, 14, 22, 12, "<", function() S.sub = nil; S.input = "" end, C.card2, C.fg)
    local msgs = thread(id)
    local y = H - 62
    for i = #msgs, 1, -1 do
      local m = msgs[i]
      local lines = wrap(m.text, 17)
      local hgt = #lines * 8 + 6
      y = y - hgt - 3
      if y < 30 then break end
      local bx = m.me and (W - 112) or 4
      rbox(bx, y, 108, hgt, m.me and 0x1F6F4A or C.card2, 3)
      for k, l in ipairs(lines) do txt(bx + 4, y + 3 + (k - 1) * 8, l, C.fg) end
    end
    if #msgs == 0 then txt(6, 40, "Nenhuma mensagem.", C.dim) end
    box(3, H - 56, W - 6, 26, C.card)
    local lines = wrap(S.input .. "_", 22)
    local first = math.max(1, #lines - 2)
    for i = first, #lines do txt(6, H - 54 + (i - first) * 8, lines[i], C.fg) end
    button(W - 50, H - 28, 47, 14, "Enviar", function() sendTo(id, S.input) end, C.accent, C.black)
    return
  end
  txt(4, 16, "Conversas", C.fg)
  local ids = convIds()
  if #ids == 0 then txt(4, 32, "Nenhuma conversa.", C.dim) end
  for i = 1, math.min(#ids, 12) do
    local id = ids[i]
    local y = 28 + (i - 1) * 16
    box(3, y, W - 6, 14, C.card)
    txt(6, y + 3, clip(contactName(id) or id, 22), C.fg)
    hit(3, y, W - 6, 14, function() S.thread = id; S.sub = "thread"; S.input = "" end)
  end
  button(3, H - 30, W - 6, 14, "+ Nova conversa", function() S.sub = "new"; S.input = "" end, C.ok, C.black)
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
  txt(4, 16, "Loja de apps", C.fg)
  local y = 30
  for _, a in ipairs(BUILTIN) do
    if a.optional then
      drawIcon(a.icon, 4, y, 1)
      txt(24, y + 4, a.name, C.fg)
      local on = installed(a)
      local id = a.id
      button(W - 52, y + 1, 48, 14, on and "Remover" or "Instalar", function()
        phone.set("app:" .. id, on and "0" or "1")
      end, on and C.card or C.ok, on and C.danger or C.black)
      y = y + 18
    end
  end
  local mine = phone.apps() or {}
  if #mine > 0 then
    txt(4, y + 2, "Seus apps", C.dim); y = y + 14
    for _, name in ipairs(mine) do
      txt(6, y + 3, clip(name, 12), C.fg)
      button(W - 52, y, 48, 14, "Remover", function() phone.uninstall(name); A["x:" .. name] = nil end, C.card, C.danger)
      y = y + 18
    end
  end
  for i, l in ipairs(wrap("Apps proprios: grave Lua numa EEPROM com rotulo app:Nome e use o celular agachado.", 23)) do
    txt(4, H - 48 + (i - 1) * 8, l, C.dim)
  end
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
    local cell, wifi, sim, net = netInfo()
    txt(4, 16, "Rede", C.fg)
    local rows = {
      "ID: " .. phone.id(),
      "Chip SIM: " .. (sim and "sim" or "nao"),
      "Celular: " .. (sim and (cell > 0 and (cell .. "/4") or "sem sinal") or "sem chip"),
      "Wi-Fi: " .. (wifi > 0 and (wifi .. "/3") or "sem sinal"),
      "Internet: " .. (net and "conectado" or "offline"),
    }
    for i, r in ipairs(rows) do txt(6, 30 + (i - 1) * 12, r, i == 5 and (net and C.ok or C.danger) or C.fg) end
    for i, l in ipairs(wrap("Celular: precisa de chip SIM e de uma antena num ponto alto. Wi-Fi: fique perto de um roteador.", 22)) do
      txt(4, 100 + (i - 1) * 8, l, C.dim)
    end
    button(3, H - 30, 60, 14, "Voltar", function() S.sub = nil end)
  elseif sub == "pin_old" or sub == "pin_new" then
    txt(4, 16, "Senha", C.fg)
    local msg = sub == "pin_old" and "Senha atual (vazio se nao tem):" or "Nova senha (4-12), vazio remove:"
    for i, l in ipairs(wrap(msg, 22)) do txt(4, 30 + (i - 1) * 8, l, C.dim) end
    box(3, 52, W - 6, 14, C.card)
    txt(6, 55, string.rep("*", #S.input) .. "_", C.fg)
    button(3, 72, 66, 14, "OK", setPinFlow, C.ok, C.black)
    button(75, 72, 66, 14, "Cancelar", function() S.sub = nil; S.input = "" end, C.card, C.danger)
  elseif sub == "wall" then
    txt(4, 16, "Papel de parede", C.fg)
    local cur = wallIndex()
    for i, w in ipairs(WALLS) do
      local col, row = (i - 1) % 3, math.floor((i - 1) / 3)
      local x, y = 6 + col * 46, 32 + row * 56
      box(x - 2, y - 2, 40, 48, cur == i and C.accent or C.card)
      for k = 0, 7 do
        local t = k / 7
        local function mix(sh) local ca, cb = math.floor(w[1] / sh) % 256, math.floor(w[2] / sh) % 256; return math.floor(ca + (cb - ca) * t) end
        box(x, y + k * 5, 36, 5, mix(65536) * 65536 + mix(256) * 256 + mix(1))
      end
      hit(x - 2, y - 2, 40, 48, function() phone.set("wall", tostring(i)) end)
    end
    button(3, H - 30, 60, 14, "Voltar", function() S.sub = nil end)
  elseif sub == "sys" then
    txt(4, 16, "Sistema", C.fg)
    txt(6, 30, "Em uso: " .. phone.osInfo(), phone.osInfo() == "NeoOS" and C.ok or C.warn)
    local info = "Crie seu proprio sistema: grave o codigo Lua numa EEPROM e use o celular agachado com ela na outra mao. Se falhar 2 vezes, volta o NeoOS."
    for i, l in ipairs(wrap(info, 22)) do txt(4, 46 + (i - 1) * 8, l, C.dim) end
    button(3, 130, W - 6, 16, "Restaurar NeoOS", function() phone.resetOS() end, C.card, C.danger)
    button(3, H - 30, 60, 14, "Voltar", function() S.sub = nil end)
  elseif sub == "about" then
    txt(4, 16, "Sobre", C.fg)
    drawIcon("logo", 4, 28, 2)
    txt(42, 34, "NeoOS 2.0", C.fg)
    txt(42, 44, "NeoComputers", C.dim)
    txt(6, 70, "RAM: " .. math.floor(computer.totalMemory() / 1024) .. " KB", C.fg)
    txt(6, 82, "Ligado: " .. math.floor(computer.uptime()) .. " s", C.fg)
    txt(6, 94, "ID: " .. phone.id(), C.accent)
    button(3, H - 30, 60, 14, "Voltar", function() S.sub = nil end)
  else
    txt(4, 16, "Configuracoes", C.fg)
    local items = {{"Rede e chip", "net"}, {"Senha", "pin_old"}, {"Papel de parede", "wall"}, {"Sistema", "sys"}, {"Sobre", "about"}}
    for i, it in ipairs(items) do
      local y = 30 + (i - 1) * 22
      button(3, y, W - 6, 18, it[1], function() S.sub = it[2]; S.input = ""; S.tmp = nil end, C.card, C.fg)
    end
    button(3, 150, W - 6, 18, "Reiniciar celular", function() computer.shutdown(true) end, C.card, C.warn)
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
  local first = math.max(1, #A.term.lines - 24)
  for i = first, #A.term.lines do txt(3, 16 + (i - first) * 8, A.term.lines[i], C.fg) end
  box(1, H - 36, W, 12, C.card)
  txt(3, H - 34, clip("> " .. S.input .. "_", 23), C.ok)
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
  box(3, 16, W - 6, 28, C.card)
  local e = A.calc.expr .. "_"
  if #e > 22 then e = e:sub(-22) end
  txt(6, 20, e, C.fg)
  txt(6, 32, clip(A.calc.res, 22), C.ok)
  for i, k in ipairs(KEYS) do
    local col, row = (i - 1) % 4, math.floor((i - 1) / 4)
    local num = k:match("%d") ~= nil or k == "."
    button(3 + col * 35, 50 + row * 28, 33, 26, k, function() A.calc.press(k) end, num and C.card or 0x274566)
  end
  button(3, 162, 68, 26, "C", function() A.calc.expr = ""; A.calc.res = "" end, C.card, C.danger)
  button(73, 162, 68, 26, "<", function() A.calc.expr = A.calc.expr:sub(1, -2) end, C.card)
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
  txt(4, 16, "Notas", C.fg)
  box(3, 28, W - 6, 170, C.card)
  local lines = wrap(A.notes.text .. "_", 22)
  local first = math.max(1, #lines - 20)
  for i = first, #lines do txt(6, 31 + (i - first) * 8, lines[i], C.fg) end
  button(3, H - 32, 60, 14, "Salvar", function() phone.set("note", A.notes.text); toast("Nota salva") end, C.ok, C.black)
  button(W - 63, H - 32, 60, 14, "Limpar", function() A.notes.text = "" end, C.card, C.danger)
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
  local c, day = clock()
  bigCentered(30, c, 6, C.fg)
  local d = "Dia " .. day
  txt(math.floor((W - #d * CW) / 2) + 1, 70, d, C.dim)
  local el = A.clock.acc + (A.clock.running and (computer.uptime() - A.clock.start) or 0)
  txt(6, 100, "Cronometro", C.fg)
  txt(6, 114, string.format("%02d:%04.1f", math.floor(el / 60), el % 60), C.accent)
  button(3, 134, 66, 18, A.clock.running and "Parar" or "Iniciar", function()
    if A.clock.running then A.clock.acc = A.clock.acc + (computer.uptime() - A.clock.start); A.clock.running = false
    else A.clock.start = computer.uptime(); A.clock.running = true end
  end, C.ok, C.black)
  button(75, 134, 66, 18, "Zerar", function() A.clock.acc = 0; A.clock.start = computer.uptime() end, C.card, C.danger)
end

-- ---------- GPS ----------
A.gps = {}
function A.gps.draw()
  local x, y, z, yaw, dim = phone.pos()
  txt(4, 16, "GPS", C.fg)
  txt(6, 32, string.format("X %d", math.floor(x)), C.fg)
  txt(6, 44, string.format("Y %d", math.floor(y)), C.fg)
  txt(6, 56, string.format("Z %d", math.floor(z)), C.fg)
  txt(6, 72, clip(dim or "", 22), C.dim)
  local a = ((yaw % 360) + 360) % 360
  local dirs = {{"S", 0}, {"O", 90}, {"N", 180}, {"L", 270}}
  local name = "N"
  local best = 999
  for _, d in ipairs(dirs) do
    local diff = math.abs(((a - d[2] + 540) % 360) - 180)
    if diff < best then best = diff; name = d[1] end
  end
  rbox(42, 94, 60, 60, C.card, 6)
  txt(68, 98, "N", C.danger); txt(68, 142, "S", C.dim); txt(46, 120, "O", C.dim); txt(92, 120, "L", C.dim)
  local rad = math.rad(a)
  local px, py = 72 + math.floor(-math.sin(rad) * 18 + 0.5), 124 - math.floor(math.cos(rad) * -18 + 0.5)
  box(px - 2, py - 2, 5, 5, C.accent)
  txt(6, 164, "Olhando para " .. name, C.ok)
  local sp = (phone.signal())
  if x ~= x then txt(6, 180, "sem posicao", C.danger) end
end

-- ---------- CLIMA ----------
A.weather = {}
function A.weather.draw()
  local w = phone.weather()
  local t = phone.time() % 24000
  local night = t >= 13000
  txt(4, 16, "Clima", C.fg)
  rbox(12, 30, 120, 70, night and 0x14203A or (w == 0 and 0x2A6FB5 or 0x44505E), 6)
  if w == 0 then
    if night then box(60, 46, 20, 20, 0xE8EEF4); box(66, 42, 14, 14, 0x14203A)
    else box(58, 42, 28, 28, 0xFFD84A); box(54, 52, 36, 8, 0xFFD84A); box(64, 38, 16, 36, 0xFFD84A) end
  else
    rbox(40, 50, 64, 24, 0xC8D2DC, 8); rbox(52, 40, 40, 20, 0xC8D2DC, 8)
    if w == 1 then for i = 0, 4 do box(46 + i * 12, 78 + (i % 2) * 4, 2, 8, C.accent) end
    else
      for i = 0, 4 do box(46 + i * 12, 78 + (i % 2) * 4, 2, 8, C.accent) end
      box(70, 66, 6, 3, 0xFFE066); box(66, 69, 8, 3, 0xFFE066); box(68, 72, 6, 6, 0xFFE066)
    end
  end
  local names = {[0] = "Limpo", [1] = "Chuva", [2] = "Tempestade"}
  txt(6, 108, names[w] or "?", C.fg)
  txt(6, 120, night and "Noite" or "Dia", C.dim)
  txt(6, 132, w == 0 and "Bom para sair." or "Melhor ficar abrigado.", C.dim)
end

-- ---------- COBRA ----------
A.snake = {}
local G, CELL, OX, OY = 15, 8, 12, 30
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
  txt(4, 16, "Cobra  Pontos: " .. s.score, C.fg)
  box(OX - 2, OY - 2, G * CELL + 4, G * CELL + 4, C.card2)
  box(OX, OY, G * CELL, G * CELL, 0x0B1A12)
  box(OX + s.food[1] * CELL + 1, OY + s.food[2] * CELL + 1, CELL - 2, CELL - 2, C.danger)
  for i, b in ipairs(s.body) do
    box(OX + b[1] * CELL + 1, OY + b[2] * CELL + 1, CELL - 2, CELL - 2, i == 1 and 0x9CFF9C or C.ok)
  end
  if s.dead then
    rbox(24, 80, 96, 34, C.bar, 3)
    txt(36, 86, "Fim de jogo", C.danger)
    button(40, 98, 64, 12, "Jogar", function() snakeReset() end, C.ok, C.black)
  end
  button(52, 158, 40, 20, "^", function() A.snake.turn(0, -1) end)
  button(8, 180, 40, 20, "<", function() A.snake.turn(-1, 0) end)
  button(96, 180, 40, 20, ">", function() A.snake.turn(1, 0) end)
  button(52, 202, 40, 20, "v", function() A.snake.turn(0, 1) end)
end
function A.snake.key(ch, code)
  if ch == 119 then A.snake.turn(0, -1) elseif ch == 115 then A.snake.turn(0, 1)
  elseif ch == 97 then A.snake.turn(-1, 0) elseif ch == 100 then A.snake.turn(1, 0) end
end

-- ---------- tela ----------
local function chrome()
  statusBar(S.app == "home")
  if not S.locked then
    box(1, H - 11, W, 12, C.bar)
    box(math.floor(W / 2) - 12, H - 7, 24, 3, C.dim)
    hit(1, H - 11, W, 12, function() goto_app("home") end)
  end
  if S.toast and computer.uptime() < S.toastUntil then
    box(1, 13, W, 11, C.accent)
    txt(4, 15, clip(S.toast, 22), C.black, C.accent)
  end
end

local function redraw()
  S.hits = {}
  local app
  if S.locked then app = A.lock else app = currentApp() end
  if S.locked or S.app == "home" then wallpaper(1, H) else box(1, 1, W, H, C.bg) end
  local ok, err = pcall(app.draw or function() end)
  if not ok then toast("Erro: " .. tostring(err)) end
  chrome()
end

-- abertura: logo do NeoOS
box(1, 1, W, H, 0x05080D)
drawIcon("logo", 40, 88, 4)
txt(math.floor((W - 5 * CW) / 2) + 1, 160, "NeoOS", C.fg)
txt(math.floor((W - 3 * CW) / 2) + 1, 172, "2.0", C.dim)
computer.pullSignal(1.2)

S.locked = true
redraw()
while true do
  local timeout = 5
  if S.app == "snake" and not S.locked then timeout = 0.25 elseif S.app == "clock" and A.clock.running then timeout = 0.2 end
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
  elseif ev == "phone_wake" then
    S.locked = true; S.pin = ""; S.pinMsg = nil; S.app = "home"; S.sub = nil
  elseif ev == nil then
    if S.app == "snake" and not S.locked then A.snake.step() end
  end
  redraw()
end
