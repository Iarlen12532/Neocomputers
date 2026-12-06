package com.neocomputers.vm;

/** Programa padrao da EEPROM: terminal grafico com REPL Lua (sem barras invertidas aqui!). */
public final class DefaultBios {
    public static final String CODE = """
local gpu = component.gpu
local lines, input = {}, ""
local NL = string.char(10)
local cols, rows = 40, 20
if gpu then
  local w, h = gpu.getResolution()
  cols, rows = math.floor(w / 6), math.floor(h / 8)
end

local function redraw()
  if not gpu then return end
  gpu.clear(0x0A0F14)
  local first = math.max(1, #lines - (rows - 2) + 1)
  local y = 1
  for i = first, #lines do
    gpu.text(1, y, lines[i], 0xDCE6F0)
    y = y + 8
  end
  gpu.text(1, y, "> " .. input .. "_", 0x55FF88)
end

local function out(s)
  s = tostring(s)
  local pos = 1
  while true do
    local i = s:find(NL, pos, true)
    local l = s:sub(pos, (i or (#s + 1)) - 1)
    while #l > cols do
      lines[#lines + 1] = l:sub(1, cols)
      l = l:sub(cols + 1)
    end
    lines[#lines + 1] = l
    if not i then break end
    pos = i + 1
  end
  while #lines > 200 do table.remove(lines, 1) end
  redraw()
end
print = out

local function show(ok, ...)
  if not ok then out("erro: " .. tostring((...))) return end
  local n = select("#", ...)
  if n == 0 then return end
  local t = {}
  for i = 1, n do t[i] = tostring((select(i, ...))) end
  out(table.concat(t, "  "))
end

local function run(code)
  local f, err = load("return " .. code, "=lua")
  if not f then f, err = load(code, "=lua") end
  if not f then out("erro: " .. tostring(err)) return end
  show(pcall(f))
end

out("NeoComputers  -  Lua em " .. cols .. "x" .. rows)
out("Endereco: " .. computer.address():sub(1, 8))
out("Digite codigo Lua e aperte Enter.")

while true do
  local ev, a, b = computer.pullSignal()
  if ev == "key_down" then
    local ch = b
    if ch == 13 then
      local line = input
      input = ""
      out("> " .. line)
      if line ~= "" then run(line) end
    elseif ch == 8 then
      input = input:sub(1, -2)
      redraw()
    elseif ch and ch >= 32 and ch < 127 then
      input = input .. string.char(ch)
      redraw()
    end
  elseif ev == "lua" then
    run(b)
  elseif ev == "chat" then
    out(tostring(a) .. ": " .. tostring(b))
  end
end
""";

    private DefaultBios() {}
}
