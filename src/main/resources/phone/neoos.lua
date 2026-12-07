-- NeoOS 1.0 - sistema do celular NeoComputers (Lua 5.2, roda na VM do mod)
-- Tela 144x256 pixels. Toque: signal "touch"(addr, x, y, botao). Teclado: "key_down"(addr, char, codigo).
local gpu, phone, modem = component.gpu, component.phone, component.modem
local W, H, CW, CH = 144, 256, 6, 8
local NL = string.char(10)

local C = {
  bg = 0x0E1621, bar = 0x080D14, fg = 0xE8EEF4, dim = 0x7F8C9B, accent = 0x3DA5FF,
  ok = 0x4ADE80, warn = 0xFFB347, card = 0x1B2733, danger = 0xFF5A5A, black = 0x000000,
}
local WALL = {0x0E1621, 0x24123F, 0x0F3A2A, 0x3A1A12}

local S = {app = "home", sub = nil, input = "", hits = {}, unread = 0, toast = nil, toastUntil = 0, to = ""}

-- ---------- utilidades ----------
local function box(x, y, w, h, c) gpu.fill(x, y, w, h, c) end
local function txt(x, y, s, c, bg) gpu.text(x, y, tostring(s), c or C.fg, bg) end
local function clip(s, n)
  s = tostring(s)
  if #s > n then return s:sub(1, n - 1) .. "~" end
  return s
end
local function toast(msg) S.toast = msg; S.toastUntil = computer.uptime() + 4 end
local function wrap(s, cols)
  local out = {}
  for line in (s .. NL):gmatch("(.-)" .. NL) do
    while #line > cols do
      out[#out + 1] = line:sub(1, cols)
      line = line:sub(cols + 1)
    end
    out[#out + 1] = line
  end
  return out
end
local function button(x, y, w, h, label, fn, bg, fg)
  box(x, y, w, h, bg or C.card)
  txt(x + math.floor((w - #label * CW) / 2), y + math.floor((h - CH) / 2), label, fg or C.fg)
  S.hits[#S.hits + 1] = {x = x, y = y, w = w, h = h, fn = fn}
end
local function typeKey(ch, code, onEnter, maxlen)
  if ch == 13 then onEnter() return true end
  if ch == 8 then S.input = S.input:sub(1, -2) return true end
  if ch and ch >= 32 and ch < 127 and #S.input < (maxlen or 120) then
    S.input = S.input .. string.char(ch)
    return true
  end
  return false
end
local function wallColor()
  local i = tonumber(phone.get("wall") or "1") or 1
  return WALL[i] or WALL[1]
end
local function clock()
  local t = phone.time()
  local h = math.floor(t / 1000 + 6) % 24
  local m = math.floor((t % 1000) * 60 / 1000)
  return string.format("%02d:%02d", h, m)
end
local function goto_app(id) S.app = id; S.sub = nil; S.input = "" end

-- relogio grande (fonte 3x5 ampliada)
local DIG = {["0"] = {7,5,5,5,7}, ["1"] = {2,6,2,2,7}, ["2"] = {7,1,7,4,7}, ["3"] = {7,1,7,1,7},
  ["4"] = {5,5,7,1,1}, ["5"] = {7,4,7,1,7}, ["6"] = {7,4,7,5,7}, ["7"] = {7,1,1,1,1},
  ["8"] = {7,5,7,5,7}, ["9"] = {7,5,7,1,7}, [":"] = {0,2,0,2,0}}
local function big(x, y, s, sc, color)
  for i = 1, #s do
    local g = DIG[s:sub(i, i)]
    if g then
      for r = 1, 5 do
        for b = 0, 2 do
          if math.floor(g[r] / (2 ^ (2 - b))) % 2 == 1 then
            gpu.fill(x + b * sc, y + (r - 1) * sc, sc, sc, color)
          end
        end
      end
    end
    x = x + 4 * sc
  end
end

-- ---------- apps ----------
local A = {}
local APPS = {
  {id = "msg", name = "Msgs", color = 0x3DA5FF, letter = "M"},
  {id = "contacts", name = "Contatos", color = 0x4ADE80, letter = "C"},
  {id = "term", name = "Terminal", color = 0x9AA5B1, letter = ">"},
  {id = "store", name = "Loja", color = 0xFFB347, letter = "L"},
  {id = "settings", name = "Config", color = 0xB28DFF, letter = "*"},
  {id = "calc", name = "Calc", color = 0xFF7AA2, letter = "=", store = true},
  {id = "notes", name = "Notas", color = 0xFFD84A, letter = "N", store = true},
}
local function installed(a) return (not a.store) or phone.get("app:" .. a.id) == "1" end

-- HOME
A.home = {}
function A.home.draw()
  local t = phone.time()
  local c = clock()
  big(math.floor((W - (#c * 4 - 1) * 4) / 2) + 1, 22, c, 4, C.fg)
  local d = "Dia " .. (math.floor(t / 24000) + 1)
  txt(math.floor((W - #d * CW) / 2) + 1, 48, d, C.dim)
  local bg = wallColor()
  local n = 0
  for _, a in ipairs(APPS) do
    if installed(a) then
      local col, row = n % 3, math.floor(n / 3)
      local x, y = 10 + col * 44, 68 + row * 50
      box(x, y, 32, 32, a.color)
      box(x, y, 2, 2, bg); box(x + 30, y, 2, 2, bg); box(x, y + 30, 2, 2, bg); box(x + 30, y + 30, 2, 2, bg)
      txt(x + 13, y + 12, a.letter, C.black, a.color)
      local label = clip(a.name, 7)
      txt(x + math.floor((32 - #label * CW) / 2), y + 35, label, C.fg)
      local id = a.id
      S.hits[#S.hits + 1] = {x = x, y = y, w = 32, h = 42, fn = function() goto_app(id) end}
      n = n + 1
    end
  end
  if S.unread > 0 then txt(4, H - 24, "Mensagens novas: " .. S.unread, C.warn) end
end

-- MENSAGENS
A.msg = {}
function A.msg.send()
  if #S.input > 0 and phone.send(S.to, S.input) then
    toast("Enviada para " .. clip(S.to, 12))
    S.sub = nil; S.input = ""
  else
    toast("Falha ao enviar")
  end
end
function A.msg.drawPick()
  txt(4, 16, "Para quem?", C.fg)
  local y, seen = 30, {}
  local me = phone.owner():lower()
  local function add(name, tag)
    local k = name:lower()
    if seen[k] or k == me or y > H - 34 then return end
    seen[k] = true
    button(3, y, W - 6, 16, clip(name .. tag, 22), function() S.sub = "compose"; S.to = name; S.input = "" end, C.card)
    y = y + 19
  end
  for _, n in ipairs(phone.contacts()) do add(n, "") end
  for _, n in ipairs(phone.players()) do add(n, " (on)") end
  button(3, H - 28, 60, 12, "Voltar", function() S.sub = nil end, C.card)
end
function A.msg.drawCompose()
  txt(4, 16, "Para: " .. clip(S.to, 16), C.accent)
  box(3, 30, W - 6, 80, C.card)
  local lines = wrap(S.input .. "_", 22)
  local first = math.max(1, #lines - 8)
  for i = first, #lines do txt(6, 32 + (i - first) * 8, lines[i], C.fg) end
  txt(4, 116, "Digite e aperte Enter", C.dim)
  button(3, H - 28, 60, 12, "Enviar", A.msg.send, C.ok, C.black)
  button(W - 63, H - 28, 60, 12, "Cancelar", function() S.sub = nil; S.input = "" end, C.card)
end
function A.msg.draw()
  S.unread = 0
  if S.sub == "compose" then return A.msg.drawCompose() end
  if S.sub == "pick" then return A.msg.drawPick() end
  txt(4, 16, "Mensagens", C.fg)
  button(W - 42, 14, 40, 12, "Nova", function() S.sub = "pick" end, C.accent, C.black)
  local inbox = phone.inbox()
  if #inbox == 0 then txt(4, 32, "Sem mensagens.", C.dim) end
  local y, shown = 30, 0
  for i = #inbox, 1, -1 do
    if shown >= 5 then break end
    local m = inbox[i]
    local lines = wrap(m.text, 22)
    box(3, y, W - 6, 36, C.card)
    txt(6, y + 2, clip(m.from, 20), C.accent)
    txt(6, y + 12, clip(lines[1] or "", 22), C.fg)
    txt(6, y + 22, clip(lines[2] or "", 22), C.fg)
    local from = m.from
    S.hits[#S.hits + 1] = {x = 3, y = y, w = W - 6, h = 36, fn = function() S.sub = "compose"; S.to = from; S.input = "" end}
    y = y + 39
    shown = shown + 1
  end
  if #inbox > 0 then button(3, H - 28, 60, 12, "Limpar", function() phone.clearInbox() end, C.card, C.danger) end
end
function A.msg.key(ch, code)
  if S.sub == "compose" then typeKey(ch, code, A.msg.send, 200) end
end

-- CONTATOS
A.contacts = {}
function A.contacts.draw()
  txt(4, 16, "Contatos", C.fg)
  local list = phone.contacts()
  local y = 30
  if #list == 0 then txt(4, y, "Nenhum contato.", C.dim) end
  for _, n in ipairs(list) do
    if y > H - 62 then break end
    button(3, y, W - 28, 16, clip(n, 20), function() S.app = "msg"; S.sub = "compose"; S.to = n; S.input = "" end, C.card)
    button(W - 22, y, 19, 16, "x", function() phone.removeContact(n) end, C.card, C.danger)
    y = y + 19
  end
  box(3, H - 44, W - 6, 14, C.card)
  local s = "+ " .. S.input .. "_"
  if #s > 22 then s = s:sub(-22) end
  txt(6, H - 41, s, C.fg)
  txt(4, H - 28, "Nome + Enter", C.dim)
end
function A.contacts.key(ch, code)
  typeKey(ch, code, function()
    if #S.input > 0 then
      if phone.addContact(S.input) then S.input = "" else toast("Nome invalido") end
    end
  end, 16)
end

-- TERMINAL
A.term = {lines = {}}
function A.term.out(s)
  for _, l in ipairs(wrap(tostring(s), 23)) do A.term.lines[#A.term.lines + 1] = l end
  while #A.term.lines > 100 do table.remove(A.term.lines, 1) end
end
local termEnv = setmetatable({
  phone = phone, modem = modem,
  print = function(...)
    local t = {}
    for i = 1, select("#", ...) do t[i] = tostring((select(i, ...))) end
    A.term.out(table.concat(t, " "))
  end,
}, {__index = _G})
local function showResult(ok, ...)
  if not ok then A.term.out("erro: " .. tostring((...))) return end
  local n = select("#", ...)
  if n == 0 then return end
  local t = {}
  for i = 1, n do t[i] = tostring((select(i, ...))) end
  A.term.out(table.concat(t, "  "))
end
function A.term.run(code)
  A.term.out("> " .. code)
  local f, err = load("return " .. code, "=lua", "t", termEnv)
  if not f then f, err = load(code, "=lua", "t", termEnv) end
  if not f then A.term.out("erro: " .. tostring(err)) return end
  showResult(pcall(f))
end
A.term.out("NeoOS terminal (Lua)")
A.term.out("Use: phone, modem, print")
function A.term.draw()
  local first = math.max(1, #A.term.lines - 25)
  local y = 15
  for i = first, #A.term.lines do txt(2, y, A.term.lines[i], 0xCFE8D8); y = y + 8 end
  box(1, H - 26, W, 14, C.card)
  local s = "> " .. S.input .. "_"
  if #s > 23 then s = s:sub(-23) end
  txt(3, H - 23, s, 0x55FF88)
end
function A.term.key(ch, code)
  typeKey(ch, code, function()
    local l = S.input
    S.input = ""
    if l ~= "" then A.term.run(l) end
  end, 200)
end

-- LOJA
A.store = {}
function A.store.draw()
  txt(4, 16, "Loja de apps", C.fg)
  local y = 32
  for _, a in ipairs(APPS) do
    if a.store then
      box(3, y, W - 6, 36, C.card)
      box(7, y + 4, 28, 28, a.color)
      txt(18, y + 12, a.letter, C.black, a.color)
      txt(40, y + 5, a.name, C.fg)
      local id, on = a.id, phone.get("app:" .. a.id) == "1"
      button(40, y + 18, 66, 14, on and "Remover" or "Instalar", function()
        phone.set("app:" .. id, on and "0" or "1")
        toast(on and "Removido" or "Instalado")
      end, on and C.card or C.accent, on and C.danger or C.black)
      y = y + 40
    end
  end
  txt(4, y + 4, "Mais apps em breve.", C.dim)
end

-- CONFIG
A.settings = {}
function A.settings.draw()
  txt(4, 16, "Configuracoes", C.fg)
  local y = 30
  local function row(k, v)
    txt(4, y, k, C.dim)
    txt(4, y + 9, clip(v, 23), C.fg)
    y = y + 21
  end
  row("Dono", phone.owner())
  row("Endereco", computer.address():sub(1, 13))
  row("Memoria", math.floor(computer.totalMemory() / 1024) .. " KB")
  row("Velocidade", "x" .. string.format("%.1f", computer.speed()))
  row("Ligado ha", math.floor(computer.uptime()) .. " s")
  txt(4, y, "Papel de parede", C.dim)
  y = y + 11
  local cur = tonumber(phone.get("wall") or "1") or 1
  for i = 1, #WALL do
    local x = 4 + (i - 1) * 26
    box(x, y, 22, 22, cur == i and C.accent or C.dim)
    box(x + 2, y + 2, 18, 18, WALL[i])
    S.hits[#S.hits + 1] = {x = x, y = y, w = 22, h = 22, fn = function() phone.set("wall", tostring(i)) end}
  end
  y = y + 30
  button(3, y, 66, 14, "Reiniciar", function() computer.shutdown(true) end, C.card, C.warn)
end

-- CALCULADORA
A.calc = {expr = "", res = ""}
local KEYS = {"7","8","9","/","4","5","6","*","1","2","3","-","0",".","=","+"}
function A.calc.press(k)
  if k == "=" then
    if A.calc.expr:match("^[%d%+%-%*/%. ]+$") then
      local f = load("return " .. A.calc.expr, "=calc", "t", {})
      if f then
        local ok, v = pcall(f)
        A.calc.res = ok and tostring(v) or "erro"
      else
        A.calc.res = "erro"
      end
    else
      A.calc.res = "erro"
    end
  elseif #A.calc.expr < 40 then
    A.calc.expr = A.calc.expr .. k
  end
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

-- NOTAS
A.notes = {text = nil}
function A.notes.draw()
  if A.notes.text == nil then A.notes.text = phone.get("note") or "" end
  txt(4, 16, "Notas", C.fg)
  box(3, 28, W - 6, 170, C.card)
  local lines = wrap(A.notes.text .. "_", 22)
  local first = math.max(1, #lines - 20)
  for i = first, #lines do txt(6, 31 + (i - first) * 8, lines[i], C.fg) end
  button(3, H - 28, 60, 12, "Salvar", function() phone.set("note", A.notes.text); toast("Nota salva") end, C.ok, C.black)
  button(W - 63, H - 28, 60, 12, "Limpar", function() A.notes.text = "" end, C.card, C.danger)
end
function A.notes.key(ch, code)
  if A.notes.text == nil then A.notes.text = "" end
  if ch == 13 then A.notes.text = A.notes.text .. NL
  elseif ch == 8 then A.notes.text = A.notes.text:sub(1, -2)
  elseif ch and ch >= 32 and ch < 127 and #A.notes.text < 1000 then A.notes.text = A.notes.text .. string.char(ch) end
end

-- ---------- tela ----------
local function chrome()
  box(1, 1, W, 12, C.bar)
  txt(4, 3, clock(), C.fg)
  txt(W - 6 * 5 - 4, 3, "NeoOS", C.dim)
  if S.unread > 0 then txt(52, 3, "*" .. S.unread, C.warn) end
  box(1, H - 11, W, 12, C.bar)
  box(math.floor(W / 2) - 12, H - 7, 24, 3, C.dim)
  S.hits[#S.hits + 1] = {x = 1, y = H - 11, w = W, h = 12, fn = function() goto_app("home") end}
  if S.toast and computer.uptime() < S.toastUntil then
    box(1, 13, W, 11, C.accent)
    txt(4, 15, clip(S.toast, 22), C.black, C.accent)
  end
end

local function redraw()
  S.hits = {}
  box(1, 1, W, H, S.app == "home" and wallColor() or C.bg)
  local app = A[S.app] or A.home
  local ok, err = pcall(app.draw)
  if not ok then toast("Erro: " .. tostring(err)) end
  chrome()
end

redraw()
while true do
  local ev, a, b, c, d = computer.pullSignal(5)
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
    local app = A[S.app]
    if app and app.key then
      local ok, err = pcall(app.key, b, c)
      if not ok then toast("Erro: " .. tostring(err)) end
    end
  elseif ev == "phone_message" then
    S.unread = S.unread + 1
    toast("Msg de " .. clip(a, 14))
  elseif ev == "modem_message" then
    A.term.out("[modem] " .. tostring(d))
  end
  redraw()
end
