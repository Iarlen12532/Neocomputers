package com.neocomputers.vm;

/** Roda DENTRO da corrotina principal antes do codigo da EEPROM. */
final class SandboxScript {
    static final String CODE = """
local hook, code, shutdown = __nc_hook, __nc_code, __nc_shutdown
__nc_hook, __nc_code, __nc_shutdown = nil, nil, nil
local debug, coroutine, computer, component = debug, coroutine, computer, component
local HOOK_COUNT = 2000
debug.sethook(hook, "", HOOK_COUNT)
_G.debug = nil

local co_create, co_resume, co_yield = coroutine.create, coroutine.resume, coroutine.yield
coroutine.create = function(f)
  return co_create(function(...)
    debug.sethook(hook, "", HOOK_COUNT)
    return f(...)
  end)
end
local function chk(ok, ...)
  if not ok then error((...), 0) end
  return ...
end
coroutine.wrap = function(f)
  local co = coroutine.create(f)
  return function(...) return chk(co_resume(co, ...)) end
end

function computer.pullSignal(timeout)
  if timeout == nil then timeout = math.huge end
  return co_yield(timeout)
end
function computer.shutdown(reboot)
  shutdown(reboot and true or false)
  co_yield(math.huge)
end

function component.proxy(address)
  local t = component.type(address)
  if not t then return nil, "no such component" end
  local p = {address = address, type = t}
  for name in pairs(component.methods(address)) do
    p[name] = function(...) return component.invoke(address, name, ...) end
  end
  return p
end
setmetatable(component, {__index = function(_, kind)
  local addr = next(component.list(kind))
  if addr then return component.proxy(addr) end
end})

os = {time = function() return math.floor(computer.uptime()) end, clock = computer.uptime}

local fn, err = load(code, "=eeprom", "t", _G)
if not fn then error(err, 0) end
fn()
""";

    private SandboxScript() {}
}
