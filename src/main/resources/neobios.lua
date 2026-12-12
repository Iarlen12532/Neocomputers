-- NeoBIOS 1.0 - firmware padrao do NeoComputers (Lua 5.2).
-- Sem sistema pre-instalado: monta os discos, roda /init.lua se existir; senao abre o NeoShell (terminal Lua).
-- Programas do OpenComputers: require("component"/"filesystem"/"term"/"event"/"internet"/"serialization"/...) funcionam.
local gpu = component.gpu
local NL = string.char(10)
local unpack = table.unpack or unpack
local VERSION = "NeoShell 1.0"

-- ---------------------------------------------------------------- texto (UTF-8 simples)
local function ulen(s)
  local n = 0
  for i = 1, #s do local b = s:byte(i); if b < 128 or b >= 192 then n = n + 1 end end
  return n
end
local function uchars(s)                       -- lista de caracteres (cada um pode ter 1-4 bytes)
  local t, i, n = {}, 1, #s
  while i <= n do
    local b = s:byte(i)
    local l = 1
    if b >= 240 then l = 4 elseif b >= 224 then l = 3 elseif b >= 192 then l = 2 end
    t[#t + 1] = s:sub(i, i + l - 1)
    i = i + l
  end
  return t
end
local function usub(s, i, j)
  local c = uchars(s)
  local n = #c
  i = i or 1; j = j or n
  if i < 0 then i = n + i + 1 end
  if j < 0 then j = n + j + 1 end
  if i < 1 then i = 1 end
  if j > n then j = n end
  if i > j then return "" end
  return table.concat(c, "", i, j)
end
local function utf8char(cp)
  if cp < 128 then return string.char(cp) end
  if cp < 2048 then return string.char(192 + math.floor(cp / 64), 128 + cp % 64) end
  if cp < 65536 then return string.char(224 + math.floor(cp / 4096), 128 + math.floor(cp / 64) % 64, 128 + cp % 64) end
  return string.char(240 + math.floor(cp / 262144), 128 + math.floor(cp / 4096) % 64, 128 + math.floor(cp / 64) % 64, 128 + cp % 64)
end
utf8 = utf8 or {char = function(...) local t = {} for i, v in ipairs({...}) do t[i] = utf8char(v) end return table.concat(t) end,
  len = function(s) return ulen(s) end, charpattern = "[%z\1-\127\194-\244][\128-\191]*"}
unicode = {
  len = ulen, sub = usub, upper = string.upper, lower = string.lower, reverse = function(s) return table.concat(uchars(s)):reverse() end,
  char = function(...) local t = {} for i, v in ipairs({...}) do t[i] = utf8char(v) end return table.concat(t) end,
  isWide = function() return false end, charWidth = function() return 1 end, wlen = ulen,
  wtrunc = function(s, n) return usub(s, 1, n - 1) end,
}
function checkArg(n, v, ...)
  local t = type(v)
  for _, w in ipairs({...}) do if t == w then return end end
  error(string.format("bad argument #%d (%s expected, got %s)", n, table.concat({...}, " or "), t), 3)
end

-- ---------------------------------------------------------------- terminal em grade de celulas (6x8 px)
local CW, CH = 6, 8
local DEF_FG, DEF_BG = 0xDCE6F0, 0x0B0F14
local T = {cols = 40, rows = 20, cx = 1, cy = 1, fg = DEF_FG, bg = DEF_BG, chars = {}, fgs = {}, bgs = {}, dirty = {},
  cursor = true, curRow = nil}

local function blankRow(y)
  local c, f, b = {}, {}, {}
  for x = 1, T.cols do c[x] = " "; f[x] = DEF_FG; b[x] = DEF_BG end
  T.chars[y], T.fgs[y], T.bgs[y] = c, f, b
  T.dirty[y] = true
end
local function tinit()
  local w, h = 320, 200
  if gpu then w, h = gpu.getResolution() end
  T.cols, T.rows = math.max(10, math.floor(w / CW)), math.max(5, math.floor(h / CH))
  for y = 1, T.rows do blankRow(y) end
  T.cx, T.cy = 1, 1
  T.fg, T.bg = DEF_FG, DEF_BG
  if gpu then gpu.clear(DEF_BG) end
end

local function flush()
  if not gpu then return end
  if T.curRow and T.curRow <= T.rows then T.dirty[T.curRow] = true end
  for y = 1, T.rows do
    if T.dirty[y] then
      T.dirty[y] = false
      local py = (y - 1) * CH + 1
      local cs, fs, bs = T.chars[y], T.fgs[y], T.bgs[y]
      local x = 1
      while x <= T.cols do
        local f, b = fs[x], bs[x]
        local x2 = x
        while x2 < T.cols and fs[x2 + 1] == f and bs[x2 + 1] == b do x2 = x2 + 1 end
        gpu.fill((x - 1) * CW + 1, py, (x2 - x + 1) * CW, CH, b)
        local s = table.concat(cs, "", x, x2)
        if s:find("%S") then gpu.text((x - 1) * CW + 1, py, s, f) end
        x = x2 + 1
      end
    end
  end
  if T.cursor and T.cy >= 1 and T.cy <= T.rows then
    local cx = math.min(T.cx, T.cols)
    gpu.fill((cx - 1) * CW + 1, T.cy * CH - 1, CW, 2, DEF_FG)
    T.curRow = T.cy
  else
    T.curRow = nil
  end
end

local function scrollUp(n)
  n = n or 1
  for _ = 1, n do
    table.remove(T.chars, 1); table.remove(T.fgs, 1); table.remove(T.bgs, 1)
    T.chars[T.rows], T.fgs[T.rows], T.bgs[T.rows] = nil, nil, nil
    blankRow(T.rows)
  end
  for y = 1, T.rows do T.dirty[y] = true end
end
local function newline()
  T.cx = 1
  T.cy = T.cy + 1
  if T.cy > T.rows then scrollUp(1); T.cy = T.rows end
end
local function put(ch)
  if ch == NL then newline() return end
  if ch == "\r" then T.cx = 1 return end
  if ch == "\t" then
    local n = 8 - ((T.cx - 1) % 8)
    for _ = 1, n do put(" ") end
    return
  end
  if T.cx > T.cols then newline() end
  T.chars[T.cy][T.cx] = ch
  T.fgs[T.cy][T.cx] = T.fg
  T.bgs[T.cy][T.cx] = T.bg
  T.dirty[T.cy] = true
  T.cx = T.cx + 1
end
local function twrite(s, fg)
  local old = T.fg
  if fg then T.fg = fg end
  for _, ch in ipairs(uchars(tostring(s))) do put(ch) end
  T.fg = old
end
local function tclear()
  for y = 1, T.rows do blankRow(y) end
  T.cx, T.cy = 1, 1
end

-- ---------------------------------------------------------------- gpu estilo OpenComputers (sobre o gpu de pixels)
local ocgpu = {address = "gpu-oc", type = "gpu"}
function ocgpu.getResolution() return T.cols, T.rows end
function ocgpu.maxResolution() return T.cols, T.rows end
function ocgpu.setResolution() return false end
function ocgpu.getViewport() return T.cols, T.rows end
function ocgpu.setViewport() return false end
function ocgpu.getDepth() return 8 end
function ocgpu.maxDepth() return 8 end
function ocgpu.setDepth() return "OneBit" end
function ocgpu.bind() return true end
function ocgpu.getScreen() return "screen-oc" end
function ocgpu.setForeground(c) local o = T.fg; T.fg = c; return o, false end
function ocgpu.setBackground(c) local o = T.bg; T.bg = c; return o, false end
function ocgpu.getForeground() return T.fg, false end
function ocgpu.getBackground() return T.bg, false end
function ocgpu.getPaletteColor(i) return 0 end
function ocgpu.setPaletteColor() return 0 end
function ocgpu.get(x, y)
  if x < 1 or y < 1 or x > T.cols or y > T.rows then return nil, "index out of bounds" end
  return T.chars[y][x], T.fgs[y][x], T.bgs[y][x]
end
function ocgpu.set(x, y, s, vertical)
  local i = 0
  for _, ch in ipairs(uchars(tostring(s))) do
    local px, py = x, y
    if vertical then py = y + i else px = x + i end
    if px >= 1 and py >= 1 and px <= T.cols and py <= T.rows then
      T.chars[py][px] = ch; T.fgs[py][px] = T.fg; T.bgs[py][px] = T.bg; T.dirty[py] = true
    end
    i = i + 1
  end
  return true
end
function ocgpu.fill(x, y, w, h, ch)
  ch = (ch and ch ~= "") and ch:sub(1, 1) or " "
  for yy = math.max(1, y), math.min(T.rows, y + h - 1) do
    for xx = math.max(1, x), math.min(T.cols, x + w - 1) do
      T.chars[yy][xx] = ch; T.fgs[yy][xx] = T.fg; T.bgs[yy][xx] = T.bg
    end
    T.dirty[yy] = true
  end
  return true
end
function ocgpu.copy(x, y, w, h, tx, ty)
  local buf = {}
  for yy = 0, h - 1 do
    for xx = 0, w - 1 do
      local sx, sy = x + xx, y + yy
      if sx >= 1 and sy >= 1 and sx <= T.cols and sy <= T.rows then
        buf[#buf + 1] = {xx, yy, T.chars[sy][sx], T.fgs[sy][sx], T.bgs[sy][sx]}
      end
    end
  end
  for _, c in ipairs(buf) do
    local dx, dy = x + tx + c[1], y + ty + c[2]
    if dx >= 1 and dy >= 1 and dx <= T.cols and dy <= T.rows then
      T.chars[dy][dx] = c[3]; T.fgs[dy][dx] = c[4]; T.bgs[dy][dx] = c[5]; T.dirty[dy] = true
    end
  end
  return true
end

-- ---------------------------------------------------------------- entrada de eventos
local hooks = {}                                 -- event.listen
local function pull(timeout)
  flush()
  local e = {computer.pullSignal(timeout)}
  if e[1] ~= nil then
    for _, h in ipairs(hooks) do
      if h.name == e[1] or h.name == nil then pcall(h.fn, unpack(e)) end
    end
  end
  return unpack(e)
end
local function sleep(t)
  local deadline = computer.uptime() + (t or 0)
  repeat
    local left = deadline - computer.uptime()
    pull(left > 0 and left or 0)
  until computer.uptime() >= deadline
end

-- ---------------------------------------------------------------- caminhos
local cwd = "/"
local function canonical(path)
  if path:sub(1, 1) ~= "/" then path = cwd .. "/" .. path end
  local parts = {}
  for seg in path:gmatch("[^/]+") do
    if seg == ".." then parts[#parts] = nil
    elseif seg ~= "." then parts[#parts + 1] = seg end
  end
  return "/" .. table.concat(parts, "/")
end
local function pathName(p) return p:match("([^/]*)/*$") end
local function pathDir(p)
  local d = p:match("^(.*)/[^/]*/*$")
  if d == nil or d == "" then return p:sub(1, 1) == "/" and "/" or "" end
  return d
end
local function concat(a, b, ...)
  local r = a
  if b then r = (a:gsub("/+$", "")) .. "/" .. (b:gsub("^/+", "")) end
  local rest = {...}
  for _, x in ipairs(rest) do r = (r:gsub("/+$", "")) .. "/" .. (x:gsub("^/+", "")) end
  return r
end

-- ---------------------------------------------------------------- discos montados
local mounts = {}                                -- {path, addr, p(proxy), label}
local bootAddr
local tmpAddr = computer.tmpAddress and computer.tmpAddress() or nil
local function eeprom() return component.eeprom end

local function listDisks()
  local disks = {}
  for addr in pairs(component.list("filesystem")) do
    if addr ~= tmpAddr then disks[#disks + 1] = addr end
  end
  table.sort(disks)
  return disks
end

local function mountAll()
  mounts = {}
  local disks = listDisks()
  local chosen
  local e = eeprom()
  local want = e and e.getData() or ""
  for _, a in ipairs(disks) do if a == want then chosen = a end end
  if not chosen then
    for _, a in ipairs(disks) do
      local p = component.proxy(a)
      if p and p.exists("/init.lua") then chosen = a break end
    end
  end
  chosen = chosen or disks[1]
  bootAddr = chosen
  if chosen then
    mounts[#mounts + 1] = {path = "/", addr = chosen, p = component.proxy(chosen)}
  end
  if tmpAddr then
    local tp = component.proxy(tmpAddr)
    if tp then mounts[#mounts + 1] = {path = chosen and "/tmp" or "/", addr = tmpAddr, p = tp} end
    if not chosen then
      mounts[#mounts + 1] = {path = "/tmp", addr = tmpAddr, p = tp}
    end
  end
  for _, a in ipairs(disks) do
    if a ~= chosen then
      mounts[#mounts + 1] = {path = "/mnt/" .. a:sub(1, 3), addr = a, p = component.proxy(a)}
    end
  end
end

local function resolve(path)
  path = canonical(path)
  local best
  for _, m in ipairs(mounts) do
    if m.path == "/" or path == m.path or path:sub(1, #m.path + 1) == m.path .. "/" then
      if not best or #m.path > #best.path then best = m end
    end
  end
  if not best then return nil, nil, path end
  local rel = path:sub(#best.path + 1)
  if rel == "" then rel = "/" end
  if best.path == "/" then rel = path end
  return best.p, rel, path, best
end

local fs = {}
function fs.exists(path)
  local p, rel, abs = resolve(path)
  if not p then return false end
  if p.exists(rel) then return true end
  for _, m in ipairs(mounts) do if m.path == abs then return true end end
  return false
end
function fs.isDir(path)
  local p, rel, abs = resolve(path)
  if not p then return false end
  for _, m in ipairs(mounts) do if m.path == abs then return true end end
  return p.isDirectory(rel)
end
function fs.size(path) local p, rel = resolve(path); return p and p.size(rel) or 0 end
function fs.list(path)
  local p, rel, abs = resolve(path)
  if not p then return nil, "no filesystem" end
  local names = p.list(rel)
  if not names then names = {} end
  local seen = {}
  for _, n in ipairs(names) do seen[n:gsub("/$", "")] = true end
  for _, m in ipairs(mounts) do
    if m.path ~= "/" and pathDir(m.path) == abs then
      local n = pathName(m.path)
      if not seen[n] then names[#names + 1] = n .. "/" end
    end
  end
  table.sort(names)
  return names
end
function fs.makeDir(path)
  local p, rel = resolve(path)
  if not p then return false end
  return p.makeDirectory(rel)
end
function fs.remove(path) local p, rel = resolve(path); return p and p.remove(rel) end
function fs.rename(a, b)
  local p1, r1 = resolve(a); local p2, r2 = resolve(b)
  if p1 == p2 and p1 then return p1.rename(r1, r2) end
  return false
end
function fs.space(path)
  local p = resolve(path)
  if not p then return 0, 0 end
  return p.spaceTotal(), p.spaceUsed()
end

-- arquivos (objeto com :read :write :seek :close :lines)
local File = {}
File.__index = File
local function fill(f)
  if f.eof then return false end
  local s = f.p.read(f.h, 4096)
  if s == nil then f.eof = true return false end
  f.buf = f.buf .. s
  return true
end
function File:read(fmt)
  fmt = fmt or "l"
  if type(fmt) == "string" then fmt = fmt:gsub("^%*", "") end
  if fmt == "a" then
    while fill(self) do end
    local r = self.buf; self.buf = ""
    return r
  elseif fmt == "l" or fmt == "L" then
    while true do
      local i = self.buf:find(NL, 1, true)
      if i then
        local line = self.buf:sub(1, fmt == "L" and i or i - 1)
        self.buf = self.buf:sub(i + 1)
        if fmt == "l" then line = line:gsub("\r$", "") end
        return line
      end
      if not fill(self) then
        if self.buf == "" then return nil end
        local r = self.buf; self.buf = ""
        return r
      end
    end
  elseif fmt == "n" then
    while true do
      local num = self.buf:match("^%s*([%+%-]?%d+%.?%d*)")
      if num and (self.eof or #self.buf > #num + 1) then
        self.buf = self.buf:gsub("^%s*[%+%-]?%d+%.?%d*", "", 1)
        return tonumber(num)
      end
      if not fill(self) then
        if num then self.buf = ""; return tonumber(num) end
        return nil
      end
    end
  elseif type(fmt) == "number" then
    while #self.buf < fmt and fill(self) do end
    if self.buf == "" and fmt > 0 then return nil end
    local r = self.buf:sub(1, fmt)
    self.buf = self.buf:sub(fmt + 1)
    return r
  end
  error("bad argument #1 to 'read' (invalid format)")
end
function File:write(...)
  for _, v in ipairs({...}) do
    local ok, err = self.p.write(self.h, tostring(v))
    if not ok then return nil, err end
  end
  return self
end
function File:seek(whence, off)
  whence = whence or "cur"; off = off or 0
  if whence == "cur" then off = off - #self.buf end
  self.buf = ""; self.eof = false
  return self.p.seek(self.h, whence, off)
end
function File:lines(fmt)
  return function() return self:read(fmt or "l") end
end
function File:close()
  if self.h then self.p.close(self.h); self.h = nil end
  return true
end
File.__gc = File.close
function fs.open(path, mode)
  mode = (mode or "r"):sub(1, 1)
  local p, rel, abs = resolve(path)
  if not p then return nil, "no filesystem" end
  local h, err = p.open(rel, mode)
  if not h then return nil, abs .. ": " .. tostring(err or "file not found") end
  return setmetatable({p = p, h = h, buf = "", eof = false}, File)
end
function fs.readAll(path)
  local f, err = fs.open(path, "r")
  if not f then return nil, err end
  local s = f:read("a"); f:close()
  return s
end
function fs.writeAll(path, data, mode)
  local f, err = fs.open(path, mode or "w")
  if not f then return nil, err end
  local ok, e2 = f:write(data)
  f:close()
  if not ok then return nil, e2 end
  return true
end
function fs.copy(a, b)
  if fs.isDir(a) then
    fs.makeDir(b)
    for _, n in ipairs(fs.list(a) or {}) do
      local ok, err = fs.copy(concat(a, n), concat(b, n))
      if not ok then return nil, err end
    end
    return true
  end
  local fi, e1 = fs.open(a, "r")
  if not fi then return nil, e1 end
  local fo, e2 = fs.open(b, "w")
  if not fo then fi:close() return nil, e2 end
  while true do
    local chunk = fi:read(4096)
    if not chunk then break end
    local ok, e3 = fo:write(chunk)
    if not ok then fi:close(); fo:close(); return nil, e3 end
  end
  fi:close(); fo:close()
  return true
end

-- ---------------------------------------------------------------- saida padrao (print / io)
local sink = nil                                 -- redirecionamento (> arquivo)
local function out(s, color)
  s = tostring(s)
  if sink then sink[#sink + 1] = s return end
  twrite(s, color)
end
function print(...)
  local n = select("#", ...)
  local t = {}
  for i = 1, n do t[i] = tostring((select(i, ...))) end
  out(table.concat(t, "\t") .. NL)
end

local stdin = {}
local readLine                                    -- definido no shell
io = {}
function io.write(...)
  for _, v in ipairs({...}) do out(tostring(v)) end
  return io.stdout
end
function io.read(fmt)
  fmt = type(fmt) == "string" and fmt:gsub("^%*", "") or fmt
  if fmt == "n" then local l = readLine("", nil, true); return tonumber(l) end
  local l = readLine("", nil, true)
  if l == nil then return nil end
  if fmt == "L" then return l .. NL end
  return l
end
io.stdout = {write = function(self, ...) io.write(...) return self end, flush = function() end, close = function() end,
  setvbuf = function() end}
io.stderr = io.stdout
io.stdin = {read = function(self, fmt) return io.read(fmt) end, lines = function() return function() return io.read() end end,
  close = function() end}
function io.open(path, mode)
  return fs.open(path, mode)
end
function io.lines(path, fmt)
  if not path then return function() return io.read() end end
  local f, err = fs.open(path, "r")
  if not f then error(err, 2) end
  return function()
    local l = f:read(fmt or "l")
    if l == nil then f:close() end
    return l
  end
end
function io.close(f) if f then f:close() end end
io.output = function() return io.stdout end
io.input = function() return io.stdin end

-- ---------------------------------------------------------------- os
local env = {HOME = "/home", PATH = "/bin:/usr/bin:/home/bin", USER = "neo", PWD = "/", TMPDIR = "/tmp"}
os.sleep = sleep
function os.getenv(k) if k == nil then return env end return env[k] end
function os.setenv(k, v) env[k] = v end
function os.exit(code) error({exit = code or 0}, 0) end
function os.remove(p) local ok = fs.remove(p); if ok then return true end return nil, p .. ": file not found" end
function os.rename(a, b) if fs.rename(a, b) then return true end return nil, "rename failed" end
function os.tmpname() return "/tmp/lua_" .. tostring(math.floor(computer.uptime() * 1000)) .. tostring(math.random(0, 99999)) end
function os.date(fmt, t)
  t = t or (computer.realTime and computer.realTime() or 0)
  fmt = fmt or "%c"
  if fmt:sub(1, 1) == "!" then fmt = fmt:sub(2) end
  local days = math.floor(t / 86400)
  local secs = t - days * 86400
  local z = days + 719468
  local era = math.floor(z / 146097)
  local doe = z - era * 146097
  local yoe = math.floor((doe - math.floor(doe / 1460) + math.floor(doe / 36524) - math.floor(doe / 146096)) / 365)
  local y = yoe + era * 400
  local doy = doe - (365 * yoe + math.floor(yoe / 4) - math.floor(yoe / 100))
  local mp = math.floor((5 * doy + 2) / 153)
  local d = doy - math.floor((153 * mp + 2) / 5) + 1
  local m = mp < 10 and mp + 3 or mp - 9
  if m <= 2 then y = y + 1 end
  local H, M, Sx = math.floor(secs / 3600), math.floor(secs % 3600 / 60), math.floor(secs % 60)
  if fmt == "*t" then return {year = y, month = m, day = d, hour = H, min = M, sec = Sx} end
  if fmt == "%c" then fmt = "%Y-%m-%d %H:%M:%S" end
  local map = {Y = string.format("%04d", y), m = string.format("%02d", m), d = string.format("%02d", d),
    H = string.format("%02d", H), M = string.format("%02d", M), S = string.format("%02d", Sx), ["%"] = "%"}
  return (fmt:gsub("%%(.)", function(c) return map[c] or ("%" .. c) end))
end
os.time = function(tbl)
  if type(tbl) == "table" then return 0 end
  return math.floor(computer.realTime and computer.realTime() or computer.uptime())
end
os.clock = computer.uptime
os.difftime = function(a, b) return a - (b or 0) end

-- ---------------------------------------------------------------- internet
local function netcard() return component.internet end
local function httpGet(url, post, headers, progress)
  local net = netcard()
  if not net then return nil, "sem placa de internet" end
  if not net.isHttpEnabled() then return nil, "internet desativada no servidor" end
  local h, why = net.request(url, post, headers)
  if not h then return nil, tostring(why) end
  local deadline = computer.uptime() + 40
  while true do
    local ok, done = pcall(net.finishConnect, h)
    if not ok then
      net.close(h)
      return nil, (tostring(done):gsub("^.-: ", ""))
    end
    if done then break end
    if computer.uptime() > deadline then net.close(h) return nil, "tempo esgotado" end
    sleep(0.1)
  end
  local code, msg = net.response(h)
  local parts, total = {}, 0
  while true do
    local chunk = net.read(h, 65536)
    if chunk == nil then break end
    if #chunk > 0 then parts[#parts + 1] = chunk; total = total + #chunk; if progress then progress(total) end end
  end
  net.close(h)
  if code ~= 200 then return nil, "HTTP " .. tostring(code), code end
  return table.concat(parts)
end

-- ---------------------------------------------------------------- serializacao
local function serialize(v, pretty, indent)
  indent = indent or ""
  local t = type(v)
  if t == "string" then return (string.format("%q", v):gsub("\\\n", "\\n"))
  elseif t == "number" or t == "boolean" or t == "nil" then return tostring(v)
  elseif t == "table" then
    local parts, nxt = {}, pretty and (indent .. "  ") or ""
    local n = #v
    for i = 1, n do parts[#parts + 1] = serialize(v[i], pretty, nxt) end
    for k, x in pairs(v) do
      if not (type(k) == "number" and k >= 1 and k <= n and math.floor(k) == k) then
        local key = (type(k) == "string" and k:match("^[%a_][%w_]*$")) and k or ("[" .. serialize(k) .. "]")
        parts[#parts + 1] = key .. "=" .. serialize(x, pretty, nxt)
      end
    end
    if pretty then return "{" .. NL .. nxt .. table.concat(parts, "," .. NL .. nxt) .. NL .. indent .. "}" end
    return "{" .. table.concat(parts, ",") .. "}"
  end
  return "nil"
end

-- ---------------------------------------------------------------- modulos (require)
local package = {loaded = {}, preload = {}, path = "/lib/?.lua;/usr/lib/?.lua;/home/lib/?.lua;./?.lua;/lib/?/init.lua;/usr/lib/?/init.lua"}
local loadProgram
local ocComponent

local function filenameToModule(name) return (name:gsub("%.", "/")) end
function loadfile(path, mode, e)
  local src, err = fs.readAll(path)
  if not src then return nil, err end
  if src:sub(1, 2) == "#!" then src = "--" .. src end
  return load(src, "=" .. path, "t", e or _G)
end
function dofile(path)
  local f, err = loadfile(path)
  if not f then error(err, 0) end
  return f()
end
function require(name)
  checkArg(1, name, "string")
  if package.loaded[name] ~= nil then return package.loaded[name] end
  if package.preload[name] then
    local m = package.preload[name](name)
    if m == nil then m = true end
    package.loaded[name] = m
    return m
  end
  local rel = filenameToModule(name)
  local tried = {}
  for pat in package.path:gmatch("[^;]+") do
    local p = pat:gsub("%?", rel)
    if fs.exists(p) and not fs.isDir(p) then
      local f, err = loadfile(p)
      if not f then error(err, 0) end
      local m = f(name, p)
      if m == nil then m = package.loaded[name] end
      if m == nil then m = true end
      package.loaded[name] = m
      return m
    end
    tried[#tried + 1] = "\tno file '" .. p .. "'"
  end
  error("module '" .. name .. "' not found:" .. NL .. table.concat(tried, NL), 2)
end
_G.package = package

-- component (estilo OpenComputers: list() com iterador, proxy, campos por tipo)
do
  local fakeScreen = computer.address() and (computer.address():sub(1, 30) .. "scr000") or "screen-oc"
  local fakeKb = computer.address() and (computer.address():sub(1, 30) .. "kbd000") or "keyboard-oc"
  local function allComponents()
    local r = {}
    for a, t in pairs(component.list()) do
      if t ~= "gpu" then r[a] = t end              -- a GPU nativa (pixels) fica escondida: programas OC veem so a emulada
    end
    r[ocgpu.address] = "gpu"
    r[fakeScreen] = "screen"
    r[fakeKb] = "keyboard"
    return r
  end
  local screenProxy = {address = fakeScreen, type = "screen", isOn = function() return true end, turnOn = function() return true end,
    turnOff = function() return false end, getAspectRatio = function() return 1, 1 end, getKeyboards = function() return {fakeKb} end,
    isPrecise = function() return false end, setPrecise = function() return false end, isTouchModeInverted = function() return false end,
    setTouchModeInverted = function() return false end}
  local kbProxy = {address = fakeKb, type = "keyboard"}
  -- placa de internet no estilo OC: request() devolve um objeto com finishConnect/read/response/close
  local function netProxy(addr)
    local raw = component.proxy(addr)
    if not raw then return nil end
    local p = {address = addr, type = "internet", isHttpEnabled = raw.isHttpEnabled, isTcpEnabled = raw.isTcpEnabled}
    function p.request(url, data, headers)
      local h, why = raw.request(url, data, headers)
      if not h then error(tostring(why), 2) end
      local obj = {}
      local failed
      function obj.finishConnect()
        local ok, done = pcall(raw.finishConnect, h)
        if not ok then failed = (tostring(done):gsub("^.-: ", "")); return nil, failed end
        return done
      end
      function obj.response()
        local ok, code, msg, hdr = pcall(raw.response, h)
        if not ok then return nil, tostring(code) end
        return code, msg, hdr
      end
      function obj.read(a1, a2)
        local n = type(a1) == "table" and a2 or a1
        local deadline = computer.uptime() + 60
        while true do
          local ok, chunk = pcall(raw.read, h, n or 65536)
          if not ok then return nil, (tostring(chunk):gsub("^.-: ", "")) end
          if chunk == nil then return nil end                 -- fim
          if chunk ~= "" then return chunk end
          if computer.uptime() > deadline then return nil, "timeout" end
          sleep(0.05)
        end
      end
      function obj.close() pcall(raw.close, h) end
      return setmetatable(obj, {__call = function() return obj.read(math.huge) end})
    end
    return p
  end
  local function proxy(addr)
    if addr == ocgpu.address then return ocgpu end
    if addr == fakeScreen then return screenProxy end
    if addr == fakeKb then return kbProxy end
    if component.type(addr) == "internet" then return netProxy(addr) end
    local p = component.proxy(addr)
    return p
  end
  local C = {}
  function C.list(filter, exact)
    local res = {}
    for a, t in pairs(allComponents()) do
      if filter == nil or (exact and t == filter) or (not exact and t:find(filter, 1, true)) then res[a] = t end
    end
    return setmetatable(res, {__call = function(tbl, _, last)
      local k, v = next(tbl, last)
      return k, v
    end})
  end
  function C.type(addr) return allComponents()[addr] end
  function C.proxy(addr) return proxy(addr) end
  function C.exists(addr) return allComponents()[addr] ~= nil end
  function C.isAvailable(t) return next(C.list(t, true)) ~= nil end
  function C.getPrimary(t)
    local a = next(C.list(t, true))
    if not a then error("no primary '" .. t .. "' available", 2) end
    return proxy(a)
  end
  function C.get(partial, t)
    for a, ty in pairs(allComponents()) do
      if a:sub(1, #partial) == partial and (t == nil or ty == t) then return a end
    end
    return nil, "no such component"
  end
  function C.invoke(addr, method, ...)
    local p = proxy(addr)
    if not p or not p[method] then error("no such method", 2) end
    return p[method](...)
  end
  function C.methods(addr) local p = proxy(addr); local r = {}; if p then for k, v in pairs(p) do if type(v) == "function" then r[k] = true end end end return r end
  setmetatable(C, {__index = function(_, k)
    if type(k) == "string" and C.isAvailable(k) then return C.getPrimary(k) end
    return nil
  end})
  ocComponent = C
end

-- computer
local ocComputer = setmetatable({}, {__index = computer})
function ocComputer.getBootAddress() return bootAddr end
function ocComputer.setBootAddress(a)
  local e = eeprom()
  if e then e.setData(a or "") end
  bootAddr = a
end
function ocComputer.getDeviceInfo() return {} end
function ocComputer.isRobot() return false end

-- event
local event = {}
function event.pull(timeout, name, ...)
  local filters = {name, ...}
  local deadline = timeout and computer.uptime() + timeout or nil
  while true do
    local left = deadline and (deadline - computer.uptime()) or nil
    if left and left <= 0 then return nil end
    local e = {pull(left and math.min(left, 1) or 1)}
    if e[1] ~= nil then
      if name == nil or e[1] == name then
        local ok = true
        for i = 2, #filters do if filters[i] ~= nil and e[i + 0] ~= nil and filters[i] ~= e[i] then ok = false end end
        if ok then return unpack(e) end
      end
    end
  end
end
function event.listen(name, fn) hooks[#hooks + 1] = {name = name, fn = fn}; return true end
function event.ignore(name, fn)
  for i = #hooks, 1, -1 do if hooks[i].name == name and hooks[i].fn == fn then table.remove(hooks, i) return true end end
  return false
end
function event.push(...) return computer.pushSignal(...) end
function event.timer(interval, fn, times)
  local n, nextAt = 0, computer.uptime() + interval
  local h = {name = nil}
  h.fn = function()
    if computer.uptime() >= nextAt then
      nextAt = computer.uptime() + interval
      n = n + 1
      fn()
      if times and times ~= math.huge and n >= times then event.ignore(nil, h.fn) end
    end
  end
  hooks[#hooks + 1] = h
  return h
end
function event.cancel(h) if type(h) == "table" then event.ignore(nil, h.fn) end return true end

-- keyboard / text / serialization / term / shell
local keyboard = {keys = {back = 14, enter = 28, tab = 15, up = 200, down = 208, left = 203, right = 205, delete = 211, home = 199,
  ["end"] = 207, pageUp = 201, pageDown = 209, space = 57, lcontrol = 29, rcontrol = 157, lshift = 42, rshift = 54, lmenu = 56, c = 46}}
function keyboard.isControlDown() return false end
function keyboard.isShiftDown() return false end
function keyboard.isAltDown() return false end
function keyboard.isKeyDown() return false end
function keyboard.isControl(c) return type(c) == "number" and (c < 32 or c == 127) end

local text = {}
function text.trim(s) return (s:gsub("^%s+", ""):gsub("%s+$", "")) end
function text.split(s, delims, keepEmpty)
  local out, cur = {}, ""
  delims = delims or " "
  for i = 1, #s do
    local c = s:sub(i, i)
    if delims:find(c, 1, true) then
      if cur ~= "" or keepEmpty then out[#out + 1] = cur end
      cur = ""
    else cur = cur .. c end
  end
  if cur ~= "" or keepEmpty then out[#out + 1] = cur end
  return out
end
function text.padRight(s, n) return s .. string.rep(" ", n - ulen(s)) end
function text.padLeft(s, n) return string.rep(" ", n - ulen(s)) .. s end
function text.wrap(s, w) return s end
local serialization = {serialize = serialize, unserialize = function(s)
  local f = load("return " .. tostring(s), "=data", "t", {})
  if not f then return nil end
  local ok, v = pcall(f)
  if ok then return v end
  return nil
end}

local internetLib = {}
function internetLib.request(url, data, headers)
  local net = netcard()
  if not net then error("no primary 'internet' available", 2) end
  local h, why = net.request(url, data, headers)
  if not h then error(tostring(why), 2) end
  local obj = {}
  function obj:finishConnect() return net.finishConnect(h) end
  function obj:response() return net.response(h) end
  function obj:read(n)
    while true do
      local done = net.finishConnect(h)
      if done then break end
      sleep(0.05)
    end
    local c = net.read(h, n)
    while c == "" do sleep(0.05); c = net.read(h, n) end
    return c
  end
  function obj:close() net.close(h) end
  return setmetatable(obj, {__call = function() return obj:read(math.huge) end})
end
function internetLib.isTcpEnabled() return false end
function internetLib.isHttpEnabled() local n = netcard(); return n ~= nil and n.isHttpEnabled() end
function internetLib.wget(url) return httpGet(url) end

-- ---------------------------------------------------------------- shell: leitura de linha
local COLOR_ERR, COLOR_OK, COLOR_DIR, COLOR_DIM, COLOR_ACC = 0xFF6B6B, 0x6CE08B, 0x6CB6FF, 0x8A96A8, 0xFFD166

readLine = function(prompt, history, plain, complete)
  if prompt and prompt ~= "" then twrite(prompt) end
  local sx, sy = T.cx, T.cy
  local buf, pos, shown = "", 1, 0
  local hi = history and (#history + 1) or 0
  local saved = ""
  local function redraw()
    local len = math.max(#buf, shown)
    local lastY = sy + math.floor((sx - 1 + len) / T.cols)
    if lastY > T.rows then
      local n = lastY - T.rows
      scrollUp(n); sy = sy - n
    end
    T.cx, T.cy = sx, sy
    for i = 1, #buf do put(buf:sub(i, i)) end
    for _ = #buf + 1, shown do put(" ") end
    shown = #buf
    local idx = (sx - 1) + (pos - 1)
    T.cx, T.cy = idx % T.cols + 1, sy + math.floor(idx / T.cols)
  end
  redraw()
  while true do
    local e = {pull()}
    if e[1] == "key_down" then
      local ch, code = e[3], e[4]
      if ch == 13 then
        local idx = (sx - 1) + #buf
        T.cx, T.cy = idx % T.cols + 1, sy + math.floor(idx / T.cols)
        newline()
        return buf
      elseif ch == 8 then
        if pos > 1 then buf = buf:sub(1, pos - 2) .. buf:sub(pos); pos = pos - 1 end
      elseif ch == 9 and complete then
        buf, pos = complete(buf, pos)
        pos = math.min(pos, #buf + 1)
      elseif ch and ch >= 32 and ch < 127 then
        buf = buf:sub(1, pos - 1) .. string.char(ch) .. buf:sub(pos); pos = pos + 1
      elseif code == 211 or ch == 127 then
        buf = buf:sub(1, pos - 1) .. buf:sub(pos + 1)
      elseif code == 203 then if pos > 1 then pos = pos - 1 end
      elseif code == 205 then if pos <= #buf then pos = pos + 1 end
      elseif code == 199 then pos = 1
      elseif code == 207 then pos = #buf + 1
      elseif code == 200 and history and hi > 1 then
        if hi == #history + 1 then saved = buf end
        hi = hi - 1; buf = history[hi]; pos = #buf + 1
      elseif code == 208 and history and hi <= #history then
        hi = hi + 1
        buf = hi == #history + 1 and saved or history[hi]; pos = #buf + 1
      end
      redraw()
    elseif e[1] == "clipboard" and type(e[3]) == "string" then
      buf = buf:sub(1, pos - 1) .. e[3]:gsub("[\r\n]", " ") .. buf:sub(pos); pos = pos + #e[3]
      redraw()
    end
  end
end

-- ---------------------------------------------------------------- shell: execucao
local builtins = {}
local aliases = {ll = "ls -l", cls = "clear", dir = "ls", nano = "edit", cp = nil}

local function parseLine(line)
  local segs, args, cur, q, hasTok = {}, {}, "", nil, false
  local redirect
  local i, n = 1, #line
  local function endTok()
    if hasTok then args[#args + 1] = cur end
    cur, hasTok = "", false
  end
  local function endSeg(op)
    endTok()
    if #args > 0 then segs[#segs + 1] = {args = args, op = op, redirect = redirect} end
    args, redirect = {}, nil
  end
  while i <= n do
    local c = line:sub(i, i)
    if q then
      if c == q then q = nil else cur = cur .. c end
    elseif c == '"' or c == "'" then q = c; hasTok = true
    elseif c == " " or c == "\t" then endTok()
    elseif c == ";" then endSeg(";")
    elseif c == "&" and line:sub(i + 1, i + 1) == "&" then endSeg("&&"); i = i + 1
    elseif c == ">" then
      endTok()
      local app = false
      if line:sub(i + 1, i + 1) == ">" then app = true; i = i + 1 end
      -- proximo token e o arquivo
      local j = i + 1
      while line:sub(j, j) == " " do j = j + 1 end
      local k = j
      local qq = line:sub(j, j)
      local target
      if qq == '"' or qq == "'" then
        local e = line:find(qq, j + 1, true) or (n + 1)
        target = line:sub(j + 1, e - 1); k = e + 1
      else
        while k <= n and not line:sub(k, k):match("[%s;&>]") do k = k + 1 end
        target = line:sub(j, k - 1)
      end
      redirect = {file = target, append = app}
      i = k - 1
    else cur = cur .. c; hasTok = true end
    i = i + 1
  end
  endSeg(nil)
  return segs
end

local function findProgram(name)
  local cands = {}
  if name:find("/", 1, true) then
    cands = {name, name .. ".lua"}
  else
    local dirs = {cwd}
    for d in (env.PATH or ""):gmatch("[^:]+") do dirs[#dirs + 1] = d end
    for _, d in ipairs(dirs) do cands[#cands + 1] = concat(d, name); cands[#cands + 1] = concat(d, name .. ".lua") end
  end
  for _, p in ipairs(cands) do
    if fs.exists(p) and not fs.isDir(p) then return canonical(p) end
  end
  return nil
end

-- mensagem de erro curta: tira o traceback, o "=" do nome e mostra a linha do codigo que falhou
local function cleanError(msg)
  msg = tostring(msg)
  msg = msg:gsub("\n?stack traceback:.*$", ""):gsub("^=", "")
  local file, ln, rest = msg:match("^(/[^:]+):(%d+):? (.*)$")
  if file and fs.exists(file) then
    local n = tonumber(ln)
    local i = 0
    for l in (fs.readAll(file) or ""):gmatch("([^\n]*)\n?") do
      i = i + 1
      if i == n then msg = msg .. NL .. "  linha " .. ln .. ": " .. text.trim(l):sub(1, 90) break end
    end
  end
  return msg
end

local function runFile(path, args)
  local f, err = loadfile(path)
  if not f then return false, tostring(err) end
  local ok, res = pcall(f, unpack(args or {}))
  if ok then return true end
  if type(res) == "table" and res.exit ~= nil then
    if res.exit == 0 or res.exit == true then return true end
    return false, "saiu com codigo " .. tostring(res.exit)
  end
  return false, cleanError(res)
end

local function execute(args)
  local name = args[1]
  if aliases[name] then
    local a2 = parseLine(aliases[name])[1].args
    for i = 2, #args do a2[#a2 + 1] = args[i] end
    args = a2; name = args[1]
  end
  local rest = {unpack(args, 2)}
  if builtins[name] then
    local ok, res, msg = pcall(builtins[name], rest)
    if not ok then
      if type(res) == "table" and res.exit ~= nil then return true end
      out(cleanError(res) .. NL, COLOR_ERR); return false
    end
    if res == false then if msg then out(msg .. NL, COLOR_ERR) end return false end
    return true
  end
  local path = findProgram(name)
  if not path then out(name .. ": comando nao encontrado" .. NL, COLOR_ERR) return false end
  local ok, err = runFile(path, rest)
  T.fg, T.bg = DEF_FG, DEF_BG                    -- programas que mudam a cor nao "vazam" para o shell
  if not ok then out(err .. NL, COLOR_ERR) end
  return ok
end

local function runLine(line)
  local segs = parseLine(line)
  local lastOk, prevOp = true, nil
  for _, sg in ipairs(segs) do
    if prevOp == "&&" and not lastOk then
      -- pula
    else
      local ok
      if sg.redirect then
        sink = {}
        local good, res = pcall(execute, sg.args)
        local data = table.concat(sink)
        sink = nil
        local wok, werr = fs.writeAll(canonical(sg.redirect.file), data, sg.redirect.append and "a" or "w")
        if not wok then out(tostring(werr) .. NL, COLOR_ERR) end
        ok = good and res
      else
        ok = execute(sg.args)
      end
      lastOk = ok
    end
    prevOp = sg.op
  end
  return lastOk
end

local function complete(buf, pos)
  local before = buf:sub(1, pos - 1)
  local tokStart = before:match(".*()%s") or 0
  local prefix = before:sub(tokStart + 1)
  local isCmd = not before:find("%S+%s")
  local cands = {}
  if isCmd and not prefix:find("/", 1, true) then
    for n in pairs(builtins) do if n:sub(1, #prefix) == prefix then cands[#cands + 1] = n end end
    for d in (env.PATH or ""):gmatch("[^:]+") do
      for _, f in ipairs(fs.list(d) or {}) do
        local n = f:gsub("%.lua$", "")
        if n:sub(1, #prefix) == prefix then cands[#cands + 1] = n end
      end
    end
  else
    local dir = prefix:find("/", 1, true) and pathDir(prefix) or cwd
    local base = prefix:find("/", 1, true) and pathName(prefix) or prefix
    if prefix:sub(-1) == "/" then dir = prefix; base = "" end
    for _, f in ipairs(fs.list(dir) or {}) do
      if f:sub(1, #base) == base then
        local pre = prefix:sub(1, #prefix - #base)
        cands[#cands + 1] = pre .. f
      end
    end
  end
  if #cands == 0 then return buf, pos end
  table.sort(cands)
  local common = cands[1]
  for _, c in ipairs(cands) do
    while c:sub(1, #common) ~= common do common = common:sub(1, -2) end
  end
  if #cands == 1 and common:sub(-1) ~= "/" then common = common .. " " end
  if #common <= #prefix and #cands > 1 then
    out(NL .. table.concat(cands, "  ") .. NL, COLOR_DIM)
    return buf, pos
  end
  local nb = buf:sub(1, tokStart) .. common .. buf:sub(pos)
  return nb, tokStart + #common + 1
end

-- ---------------------------------------------------------------- comandos
local function fmtSize(n)
  if n >= 1048576 then return string.format("%.1fM", n / 1048576) end
  if n >= 1024 then return string.format("%.1fK", n / 1024) end
  return tostring(math.floor(n))
end
local function flags(args)
  local fl, pos = {}, {}
  for _, a in ipairs(args) do
    if a:sub(1, 1) == "-" and #a > 1 then for c in a:sub(2):gmatch(".") do fl[c] = true end
    else pos[#pos + 1] = a end
  end
  return fl, pos
end

function builtins.help()
  local lines = {
    "NeoShell - comandos:",
    " ls [-l] [dir]   cd   pwd   cat [-n] f   head [-n N] f   lines f de ate   mkdir d   rm [-r] x   cp a b   mv a b   echo txt [> f]",
    " edit f          editor de texto (botoes na tela)      lua   console Lua",
    " wget [-f] url [arquivo]       baixa da internet       pastebin get|run codigo [arq]",
    " df  mounts      discos montados (mostra o UUID da pasta no mundo)",
    " label [pasta] [novo]   format -y [pasta]   components   free   uptime   date",
    " flash arq|-r|-d  grava / limpa / despeja a EEPROM     bootfs [uuid]    reboot   shutdown   clear",
    " run arq [args]  roda um programa Lua. Tambem: /caminho/programa  ou  nome (em /bin)",
    "Use && e ; para encadear, > e >> para redirecionar. Tab completa, setas do historico.",
    "Se existir /init.lua no disco de boot ele inicia sozinho (tecla no boot = pular).",
    "Programas do OpenComputers: require('component'), 'filesystem', 'term', 'event', 'internet'...",
  }
  for _, l in ipairs(lines) do out(l .. NL, l:sub(1, 1) == " " and nil or COLOR_ACC) end
end
function builtins.pwd() out(cwd .. NL) end
function builtins.cd(a)
  local p = canonical(a[1] or env.HOME)
  if not fs.isDir(p) then return false, "cd: " .. p .. ": nao e uma pasta" end
  cwd = p; env.PWD = p
end
function builtins.ls(a)
  local fl, pos = flags(a)
  local dir = canonical(pos[1] or cwd)
  if not fs.exists(dir) then return false, "ls: " .. dir .. ": nao existe" end
  if not fs.isDir(dir) then out(pathName(dir) .. NL) return end
  for _, n in ipairs(fs.list(dir) or {}) do
    local isd = n:sub(-1) == "/"
    local shown = (fl.a or n:sub(1, 1) ~= ".") and n or nil
    if shown then
      if fl.l then
        out(string.format("%8s  ", isd and "<dir>" or fmtSize(fs.size(concat(dir, n)))), COLOR_DIM)
        out(n .. NL, isd and COLOR_DIR or nil)
      else
        out(n .. "  ", isd and COLOR_DIR or nil)
      end
    end
  end
  if not fl.l then out(NL) end
end
function builtins.cat(a)
  local fl, pos = flags(a)
  if #pos == 0 then return false, "uso: cat [-n] arquivo" end
  for _, f in ipairs(pos) do
    local s, err = fs.readAll(canonical(f))
    if not s then return false, "cat: " .. tostring(err) end
    if fl.n then
      local i = 0
      for l in (s .. NL):gmatch("([^\n]*)\n") do i = i + 1; out(string.format("%3d  %s" .. NL, i, l)) end
    else
      out(s)
      if s:sub(-1) ~= NL then out(NL) end
    end
  end
end
function builtins.lines(a)
  local file, from, to = a[1], tonumber(a[2]), tonumber(a[3])
  if not (file and from) then return false, "uso: lines arquivo de [ate]   (ex.: lines /tmp/x.lua 60 80)" end
  to = to or from + 14
  local s, err = fs.readAll(canonical(file))
  if not s then return false, "lines: " .. tostring(err) end
  local k = 0
  for l in (s .. NL):gmatch("([^\n]*)\n") do
    k = k + 1
    if k >= from and k <= to then out(string.format("%3d  %s" .. NL, k, l)) end
    if k > to then break end
  end
end
function builtins.head(a)
  local n, file = 15, nil
  local i = 1
  while i <= #a do
    if a[i] == "-n" then n = tonumber(a[i + 1]) or n; i = i + 2 else file = a[i]; i = i + 1 end
  end
  if not file then return false, "uso: head [-n N] arquivo   (mostra as primeiras linhas, numeradas)" end
  local s, err = fs.readAll(canonical(file))
  if not s then return false, "head: " .. tostring(err) end
  local k = 0
  for l in (s .. NL):gmatch("([^\n]*)\n") do
    k = k + 1
    if k > n then break end
    out(string.format("%3d  %s" .. NL, k, l))
  end
end
function builtins.mkdir(a)
  for _, d in ipairs(a) do if d:sub(1, 1) ~= "-" then fs.makeDir(canonical(d)) end end
end
function builtins.rm(a)
  local fl, pos = flags(a)
  for _, f in ipairs(pos) do
    local p = canonical(f)
    if not fs.exists(p) then return false, "rm: " .. p .. ": nao existe" end
    if fs.isDir(p) and not fl.r then return false, "rm: " .. p .. " e uma pasta (use -r)" end
    fs.remove(p)
  end
end
function builtins.cp(a)
  local fl, pos = flags(a)
  if #pos < 2 then return false, "uso: cp origem destino" end
  local src, dst = canonical(pos[1]), canonical(pos[2])
  if fs.isDir(dst) then dst = concat(dst, pathName(src)) end
  if fs.isDir(src) and not fl.r then return false, "cp: use -r para pastas" end
  local ok, err = fs.copy(src, dst)
  if not ok then return false, "cp: " .. tostring(err) end
end
function builtins.mv(a)
  if #a < 2 then return false, "uso: mv origem destino" end
  local src, dst = canonical(a[1]), canonical(a[2])
  if fs.isDir(dst) then dst = concat(dst, pathName(src)) end
  if not fs.rename(src, dst) then
    local ok, err = fs.copy(src, dst)
    if not ok then return false, "mv: " .. tostring(err) end
    fs.remove(src)
  end
end
function builtins.echo(a) out(table.concat(a, " ") .. NL) end
function builtins.clear() tclear() end
function builtins.date() out(os.date("%Y-%m-%d %H:%M:%S") .. NL) end
function builtins.uptime() out(string.format("%.0f segundos" .. NL, computer.uptime())) end
function builtins.free()
  out(string.format("RAM total: %d KB" .. NL, math.floor(computer.totalMemory() / 1024)))
end
function builtins.components()
  local list = {}
  for a, t in pairs(component.list()) do list[#list + 1] = {t, a} end
  table.sort(list, function(x, y) if x[1] == y[1] then return x[2] < y[2] end return x[1] < y[1] end)
  for _, c in ipairs(list) do out(string.format("%-12s %s" .. NL, c[1], c[2])) end
end
local function mountInfo()
  for _, m in ipairs(mounts) do
    local total, used = m.p.spaceTotal(), m.p.spaceUsed()
    local label = m.p.getLabel() or ""
    out(string.format("%-9s %-8s %s/%s" .. NL, m.path, label, fmtSize(used), fmtSize(total)), m == mounts[1] and COLOR_OK or nil)
    if m.addr ~= tmpAddr then out("          UUID " .. m.addr .. NL, COLOR_DIM) end
  end
  if #mounts == 0 then out("Nenhum disco. Coloque um HD ou SSD no computador." .. NL, COLOR_ERR) end
end
builtins.df = mountInfo
builtins.mounts = mountInfo
function builtins.label(a)
  local p, rel, abs = resolve(a[1] or "/")
  if not p then return false, "sem disco" end
  if a[2] then p.setLabel(a[2]) end
  out((p.getLabel() or "") .. NL)
end
function builtins.format(a)
  local fl, pos = flags(a)
  local target = canonical(pos[1] or "/")
  local p, rel, abs, m = resolve(target)
  if not p then return false, "sem disco" end
  if not fl.y then return false, "isto APAGA tudo em " .. m.path .. ". Confirme com: format -y " .. m.path end
  for _, n in ipairs(p.list("/") or {}) do p.remove("/" .. n:gsub("/$", "")) end
  out("Disco formatado." .. NL, COLOR_OK)
end
function builtins.bootfs(a)
  local e = eeprom()
  if not e then return false, "sem EEPROM" end
  if a[1] then e.setData(a[1]); out("Boot da proxima vez: " .. a[1] .. NL) else out((e.getData() ~= "" and e.getData() or (bootAddr or "nenhum")) .. NL) end
end
function builtins.flash(a)
  local e = eeprom()
  if not e then return false, "sem EEPROM" end
  if a[1] == "-r" then e.set(""); out("EEPROM restaurada (volta ao NeoBIOS padrao)." .. NL, COLOR_OK) return end
  if a[1] == "-d" then                                   -- despeja o firmware da EEPROM num arquivo
    local dest = canonical(a[2] or "/tmp/eeprom.lua")
    local code = e.get() or ""
    local ok, err = fs.writeAll(dest, code)
    if not ok then return false, tostring(err) end
    out(string.format("firmware salvo em %s (%d bytes). Veja com: head -n 8 %s" .. NL, dest, #code, dest), COLOR_OK)
    return
  end
  if not a[1] then return false, "uso: flash arquivo.lua | flash -r (limpa) | flash -d [arquivo] (despeja o firmware)" end
  local s, err = fs.readAll(canonical(a[1]))
  if not s then return false, tostring(err) end
  e.set(s)
  out("EEPROM gravada (" .. #s .. " bytes)." .. NL, COLOR_OK)
end
function builtins.reboot() flush(); computer.shutdown(true) end
function builtins.shutdown() flush(); computer.shutdown() end
function builtins.run(a)
  if not a[1] then return false, "uso: run arquivo [args]" end
  local p = findProgram(a[1])
  if not p then return false, a[1] .. ": nao encontrado" end
  local ok, err = runFile(p, {unpack(a, 2)})
  if not ok then return false, err end
end
function builtins.which(a)
  if builtins[a[1] or ""] then out("(interno) " .. a[1] .. NL) return end
  local p = a[1] and findProgram(a[1])
  if p then out(p .. NL) else return false, "nao encontrado" end
end
function builtins.about()
  out(VERSION .. " - NeoBIOS" .. NL, COLOR_ACC)
  out(string.format("RAM %d KB, tela %dx%d celulas" .. NL, math.floor(computer.totalMemory() / 1024), T.cols, T.rows))
  local n = netcard()
  out("Internet: " .. (n and (n.isHttpEnabled() and "ativa" or "desativada") or "sem placa") .. NL)
end

local function download(url, dest, force, quiet)
  if fs.isDir(dest) then dest = concat(dest, (url:match("([^/?#]+)[^/]*$") or "index.html")) end
  if fs.exists(dest) and not force then return false, dest .. " ja existe (use -f)" end
  if not quiet then out("Baixando " .. url .. NL, COLOR_DIM) end
  local data, err = httpGet(url)
  if not data then return false, "falhou: " .. tostring(err) end
  local ok, werr = fs.writeAll(dest, data)
  if not ok then return false, tostring(werr) end
  if not quiet then out(string.format("salvo em %s (%d bytes)" .. NL, dest, #data), COLOR_OK) end
  return true, dest
end
function builtins.wget(a)
  local fl, pos = flags(a)
  local url = pos[1]
  if not url then return false, "uso: wget [-f] [-q] url [arquivo]" end
  local dest = canonical(pos[2] or ((url:match("([^/?#]+)[^/]*$")) or "index.html"))
  local ok, res = download(url, dest, fl.f, fl.q)
  if not ok then return false, "wget: " .. res end
end
function builtins.pastebin(a)
  local sub, code = a[1], a[2]
  if not code or (sub ~= "get" and sub ~= "run") then return false, "uso: pastebin get codigo arquivo | pastebin run codigo [args]" end
  local url = "https://pastebin.com/raw/" .. code
  if sub == "get" then
    if not a[3] then return false, "uso: pastebin get codigo arquivo" end
    local ok, res = download(url, canonical(a[3]), false, false)
    if not ok then return false, "pastebin: " .. res end
  else
    local dest = "/tmp/pastebin_" .. code .. ".lua"
    local ok, res = download(url, dest, true, true)
    if not ok then return false, "pastebin: " .. res end
    local ok2, err = runFile(dest, {unpack(a, 3)})
    if not ok2 then return false, err end
  end
end

function builtins.lua()
  out("Lua 5.2 - digite exit para sair. '=expr' mostra o valor." .. NL, COLOR_DIM)
  local renv = setmetatable({}, {__index = _G})
  local hist = {}
  while true do
    twrite("lua> ", COLOR_ACC)
    local line = readLine("", hist)
    if line == "exit" or line == "quit" then break end
    if line ~= "" then
      hist[#hist + 1] = line
      local src = line:sub(1, 1) == "=" and ("return " .. line:sub(2)) or line
      local f, err = load("return " .. src, "=lua", "t", renv)
      if not f then f, err = load(src, "=lua", "t", renv) end
      if not f then out(tostring(err) .. NL, COLOR_ERR)
      else
        local r = {pcall(f)}
        if not r[1] then out(tostring(r[2]) .. NL, COLOR_ERR)
        else
          for i = 2, #r do out((type(r[i]) == "table" and serialize(r[i]) or tostring(r[i])) .. NL) end
        end
      end
    end
  end
end

-- ---------------------------------------------------------------- editor de texto
local function editor(path)
  local content = fs.exists(path) and (fs.readAll(path) or "") or ""
  local lines = {}
  for line in (content .. NL):gmatch("(.-)" .. NL) do lines[#lines + 1] = line end
  if #lines > 1 and lines[#lines] == "" then lines[#lines] = nil end
  if #lines == 0 then lines[1] = "" end
  local cx, cy, top, left = 1, 1, 1, 0
  local modified, msg, confirmQuit = false, "", false
  local view = T.rows - 2
  local result
  local function setc(x, y, ch, fg, bg)
    if x >= 1 and x <= T.cols and y >= 1 and y <= T.rows then
      T.chars[y][x] = ch; T.fgs[y][x] = fg; T.bgs[y][x] = bg; T.dirty[y] = true
    end
  end
  local function str(x, y, s, fg, bg) for i = 1, #s do setc(x + i - 1, y, s:sub(i, i), fg, bg) end end
  local buttons = {}
  local function draw()
    local bar = 0x1E3A6E
    for x = 1, T.cols do setc(x, 1, " ", 0xFFFFFF, bar) end
    str(2, 1, "edit " .. path .. (modified and " *" or ""), 0xFFFFFF, bar)
    for r = 1, view do
      local ln = lines[top + r - 1]
      for x = 1, T.cols do setc(x, r + 1, " ", DEF_FG, DEF_BG) end
      if ln then str(1, r + 1, ln:sub(left + 1, left + T.cols), DEF_FG, DEF_BG) end
    end
    local by = T.rows
    local fb = 0x1B2333
    for x = 1, T.cols do setc(x, by, " ", 0xFFFFFF, fb) end
    buttons = {}
    local x = 2
    for _, b in ipairs({{"Salvar", "save"}, {"Executar", "run"}, {"Sair", "quit"}}) do
      local label = " " .. b[1] .. " "
      str(x, by, label, 0x0B0F14, 0x6CB6FF)
      buttons[#buttons + 1] = {x1 = x, x2 = x + #label - 1, id = b[2]}
      x = x + #label + 2
    end
    str(x + 1, by, msg, COLOR_ACC, fb)
    T.cx = cx - left; T.cy = cy - top + 2
    T.cursor = true
  end
  local function save()
    local ok, err = fs.writeAll(path, table.concat(lines, NL) .. NL)
    if ok then modified = false; msg = "salvo" else msg = tostring(err):sub(1, 30) end
  end
  local function clampView()
    if cy < top then top = cy end
    if cy > top + view - 1 then top = cy - view + 1 end
    local len = #lines[cy]
    if cx > len + 1 then cx = len + 1 end
    if cx - left > T.cols then left = cx - T.cols end
    if cx - left < 1 then left = cx - 1 end
  end
  tclear()
  while true do
    clampView()
    draw()
    local e = {pull()}
    if e[1] == "key_down" then
      local ch, code = e[3], e[4]
      confirmQuit = false
      msg = ""
      local ln = lines[cy]
      if ch == 13 then
        lines[cy] = ln:sub(1, cx - 1)
        table.insert(lines, cy + 1, ln:sub(cx))
        cy = cy + 1; cx = 1; modified = true
      elseif ch == 8 then
        if cx > 1 then lines[cy] = ln:sub(1, cx - 2) .. ln:sub(cx); cx = cx - 1; modified = true
        elseif cy > 1 then
          local prev = lines[cy - 1]
          lines[cy - 1] = prev .. ln; table.remove(lines, cy); cy = cy - 1; cx = #prev + 1; modified = true
        end
      elseif ch == 9 then lines[cy] = ln:sub(1, cx - 1) .. "  " .. ln:sub(cx); cx = cx + 2; modified = true
      elseif ch and ch >= 32 and ch < 127 then lines[cy] = ln:sub(1, cx - 1) .. string.char(ch) .. ln:sub(cx); cx = cx + 1; modified = true
      elseif code == 211 or ch == 127 then
        if cx <= #ln then lines[cy] = ln:sub(1, cx - 1) .. ln:sub(cx + 1); modified = true
        elseif cy < #lines then lines[cy] = ln .. lines[cy + 1]; table.remove(lines, cy + 1); modified = true end
      elseif code == 200 then if cy > 1 then cy = cy - 1 end
      elseif code == 208 then if cy < #lines then cy = cy + 1 end
      elseif code == 203 then if cx > 1 then cx = cx - 1 elseif cy > 1 then cy = cy - 1; cx = #lines[cy] + 1 end
      elseif code == 205 then if cx <= #ln then cx = cx + 1 elseif cy < #lines then cy = cy + 1; cx = 1 end
      elseif code == 199 then cx = 1
      elseif code == 207 then cx = #ln + 1
      elseif code == 201 then cy = math.max(1, cy - view)
      elseif code == 209 then cy = math.min(#lines, cy + view) end
    elseif e[1] == "touch" then
      local col, row = math.floor((e[3] - 1) / CW) + 1, math.floor((e[4] - 1) / CH) + 1
      if row == T.rows then
        for _, b in ipairs(buttons) do
          if col >= b.x1 and col <= b.x2 then
            if b.id == "save" then save()
            elseif b.id == "run" then save(); result = "run"
            elseif b.id == "quit" then
              if modified and not confirmQuit then confirmQuit = true; msg = "nao salvo! Sair de novo descarta"
              else result = "quit" end
            end
          end
        end
      elseif row >= 2 and row < T.rows then
        local ny = top + row - 2
        if lines[ny] then cy = ny; cx = math.min(#lines[ny] + 1, col + left) end
      end
    end
    if result then break end
  end
  T.cursor = true
  tclear()
  return result
end
function builtins.edit(a)
  if not a[1] then return false, "uso: edit arquivo" end
  local path = canonical(a[1])
  if fs.isDir(path) then return false, path .. " e uma pasta" end
  local r = editor(path)
  if r == "run" then
    local ok, err = runFile(path, {})
    if not ok then out(err .. NL, COLOR_ERR) end
  end
end

-- ---------------------------------------------------------------- modulos de compatibilidade restantes
local ocfs = {}
ocfs.exists = fs.exists; ocfs.isDirectory = fs.isDir; ocfs.size = fs.size
ocfs.isLink = function() return false end
ocfs.lastModified = function(p) local pr, rel = resolve(p); return pr and pr.lastModified(rel) or 0 end
ocfs.list = function(p)
  local names = fs.list(p)
  if not names then return nil, "not a directory" end
  local i = 0
  return function() i = i + 1; return names[i] end
end
ocfs.makeDirectory = fs.makeDir; ocfs.remove = fs.remove; ocfs.rename = fs.rename; ocfs.copy = fs.copy
ocfs.open = fs.open; ocfs.path = pathDir; ocfs.name = pathName; ocfs.concat = concat; ocfs.canonical = canonical
ocfs.segments = function(p) local t = {} for s in canonical(p):gmatch("[^/]+") do t[#t + 1] = s end return t end
ocfs.get = function(p) local pr, rel, abs, m = resolve(p); if m then return pr, m.path end return nil, "no such filesystem" end
ocfs.proxy = function(name)
  for _, m in ipairs(mounts) do if m.addr:sub(1, #name) == name or m.p.getLabel() == name then return m.p end end
  return nil, "no such filesystem"
end
ocfs.mounts = function() local i = 0; return function() i = i + 1; local m = mounts[i]; if m then return m.p, m.path end end end
ocfs.isAutorunEnabled = function() return false end

local term = {}
function term.clear() tclear() end
function term.read(opts) local h = type(opts) == "table" and opts.hist or nil; local l = readLine("", h); return l and (l .. NL) or nil end
function term.write(s) twrite(s) end
function term.getCursor() return T.cx, T.cy end
function term.setCursor(x, y) T.cx, T.cy = x, y end
function term.isAvailable() return gpu ~= nil end
function term.getViewport() return T.cols, T.rows, 1, 1, 1, 1 end
function term.gpu() return ocgpu end
function term.screen() return ocComponent.proxy(ocComponent.get("", "screen")) end
function term.pull(...) return event.pull(...) end
function term.clearLine() for x = 1, T.cols do T.chars[T.cy][x] = " " end T.dirty[T.cy] = true; T.cx = 1 end

local shellLib = {}
function shellLib.getWorkingDirectory() return cwd end
function shellLib.setWorkingDirectory(p) local c = canonical(p); if fs.isDir(c) then cwd = c; return true end return nil, "not a directory" end
function shellLib.resolve(p, ext)
  if ext then local f = findProgram(p); if f then return f end end
  return canonical(p)
end
function shellLib.getAlias(n) return aliases[n] end
function shellLib.execute(cmd) return runLine(cmd) end
function shellLib.parse(...)
  local args, opts = {}, {}
  for _, a in ipairs({...}) do
    if type(a) == "string" and a:sub(1, 2) == "--" then
      local k, v = a:match("^%-%-([^=]+)=?(.*)$"); opts[k] = v ~= "" and v or true
    elseif type(a) == "string" and a:sub(1, 1) == "-" and #a > 1 then
      for c in a:sub(2):gmatch(".") do opts[c] = true end
    else args[#args + 1] = a end
  end
  return args, opts
end
function shellLib.getPath() return env.PATH end

package.loaded.process = {info = function() return {path = "/bin/sh.lua", command = "sh", data = {}} end,
  running = function() return true end, load = function(path, env) return loadfile(path, "t", env) end}
package.loaded.sides = {bottom = 0, down = 0, negy = 0, top = 1, up = 1, posy = 1, back = 2, north = 2, negz = 2,
  front = 3, south = 3, forward = 3, posz = 3, right = 4, west = 4, negx = 4, left = 5, east = 5, posx = 5}
package.loaded.colors = {white = 0, orange = 1, magenta = 2, lightblue = 3, yellow = 4, lime = 5, pink = 6, gray = 7,
  silver = 8, cyan = 9, purple = 10, blue = 11, brown = 12, green = 13, red = 14, black = 15}
package.loaded.component = ocComponent
package.loaded.computer = ocComputer
package.loaded.filesystem = ocfs
package.loaded.event = event
package.loaded.keyboard = keyboard
package.loaded.text = text
package.loaded.serialization = serialization
package.loaded.internet = internetLib
package.loaded.term = term
package.loaded.shell = shellLib
package.loaded.unicode = unicode
package.loaded.bit32 = bit32
package.loaded.io = io
package.loaded.os = os
package.loaded.string = string
package.loaded.table = table
package.loaded.math = math
package.loaded.coroutine = coroutine
package.loaded._G = _G

-- ---------------------------------------------------------------- boot
local function main()
  tinit()
  twrite("NeoBIOS - NeoComputers" .. NL, COLOR_ACC)
  twrite(string.format("RAM %d KB   tela %dx%d" .. NL, math.floor(computer.totalMemory() / 1024), T.cols, T.rows), COLOR_DIM)
  mountAll()
  local disks = listDisks()
  if #disks == 0 then
    twrite("Sem HD/SSD: usando so a memoria temporaria (/tmp apaga ao desligar)." .. NL, COLOR_ERR)
  else
    twrite("Disco de boot: " .. (bootAddr or "?"):sub(1, 8) .. "  (" .. #disks .. " disco(s))" .. NL, COLOR_DIM)
    for _, d in ipairs({"/home", "/bin", "/lib", "/usr", "/tmp"}) do pcall(fs.makeDir, d) end
  end
  local netOk = netcard()
  twrite("Internet: " .. (netOk and "ok" or "sem placa") .. NL, COLOR_DIM)
  if bootAddr and fs.exists("/init.lua") then
    twrite("Iniciando /init.lua... (qualquer tecla = shell)" .. NL, COLOR_OK)
    local e = {pull(1.2)}
    if e[1] ~= "key_down" and e[1] ~= "touch" then
      local ok, err = runFile("/init.lua", {})
      if not ok then twrite("init.lua: " .. tostring(err) .. NL, COLOR_ERR) end
      twrite("/init.lua terminou." .. NL, COLOR_DIM)
    end
  end
  twrite(NL .. VERSION .. " - digite help." .. NL, COLOR_ACC)
  local history = {}
  while true do
    twrite(env.USER .. "@neo", COLOR_OK); twrite(":", COLOR_DIM); twrite(cwd, COLOR_DIR)
    local line = readLine(" $ ", history, nil, complete)
    line = line and line:gsub("^%s+", ""):gsub("%s+$", "") or ""
    if line ~= "" then
      history[#history + 1] = line
      if #history > 60 then table.remove(history, 1) end
      local ok, err = pcall(runLine, line)
      if not ok then out(cleanError(err) .. NL, COLOR_ERR) end
    end
  end
end

while true do
  local ok, err = pcall(main)
  if not ok then
    pcall(function() twrite(NL .. "erro no shell: " .. tostring(err) .. NL, COLOR_ERR) end)
    sleep(1)
  end
end
