package com.neocomputers.vm;

/** Programa padrao da EEPROM: um mini-REPL controlado pelos comandos /nc. */
public final class DefaultBios {
    public static final String CODE = """
print("NeoComputers ligado. Endereco: " .. computer.address())
print("Olhe para o gabinete e use: /nc lua <codigo>  ou  /nc send <texto>")
local eeprom = component.eeprom
if eeprom then print("EEPROM: " .. eeprom.getLabel()) end
while true do
  local ev, who, arg = computer.pullSignal()
  if ev == "chat" then
    print(tostring(who) .. ": " .. tostring(arg))
  elseif ev == "lua" then
    local f, err = load("return " .. arg, "=lua")
    if not f then f, err = load(arg, "=lua") end
    if f then
      local ok, res = pcall(f)
      print(ok and tostring(res) or ("erro: " .. tostring(res)))
    else
      print("erro: " .. tostring(err))
    end
  end
end
""";

    private DefaultBios() {}
}
