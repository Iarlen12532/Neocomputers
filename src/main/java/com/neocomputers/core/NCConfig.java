package com.neocomputers.core;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Config comum (servidor manda). Valores usados a partir da Fase 2 em diante. */
public final class NCConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue INSTRUCTION_BUDGET_PER_TICK;
    public static final ModConfigSpec.IntValue MAX_RAM_KB;
    public static final ModConfigSpec.IntValue VM_TIMEOUT_MS;
    public static final ModConfigSpec.IntValue VM_THREADS;
    public static final ModConfigSpec.DoubleValue COMPUTER_ENERGY_PER_TICK;
    public static final ModConfigSpec.BooleanValue ENABLE_ENERGY;
    public static final ModConfigSpec.IntValue SCREEN_DEFAULT_WIDTH;
    public static final ModConfigSpec.IntValue SCREEN_DEFAULT_HEIGHT;
    public static final ModConfigSpec.IntValue SCREEN_MAX_WIDTH;
    public static final ModConfigSpec.IntValue SCREEN_MAX_HEIGHT;

    static {
        var b = new ModConfigSpec.Builder();
        b.push("vm");
        INSTRUCTION_BUDGET_PER_TICK = b.comment("Orcamento base de instrucoes Lua por tick (sem data center).")
                .defineInRange("instructionBudgetPerTick", 100_000, 1_000, 100_000_000);
        MAX_RAM_KB = b.comment("RAM maxima por maquina, em KB.")
                .defineInRange("maxRamKb", 2048, 64, 1_048_576);
        VM_TIMEOUT_MS = b.comment("Tempo maximo de uma execucao antes de a VM ser pausada/morta.")
                .defineInRange("vmTimeoutMs", 5000, 100, 60_000);
        VM_THREADS = b.comment("Threads do pool das VMs Lua.")
                .defineInRange("vmThreads", 4, 1, 64);
        b.pop();
        b.push("energy");
        ENABLE_ENERGY = b.define("enableEnergy", true);
        COMPUTER_ENERGY_PER_TICK = b.comment("Consumo base de um computador ligado (FE/tick).")
                .defineInRange("computerEnergyPerTick", 0.5, 0.0, 10_000.0);
        b.pop();
        b.push("screen");
        SCREEN_DEFAULT_WIDTH = b.comment("Resolucao inicial do monitor (pixels).").defineInRange("defaultWidth", 320, 16, 1024);
        SCREEN_DEFAULT_HEIGHT = b.defineInRange("defaultHeight", 200, 16, 1024);
        SCREEN_MAX_WIDTH = b.comment("Resolucao maxima que o Lua pode pedir (largura*altura*3 deve caber em ~900 KB).")
                .defineInRange("maxWidth", 640, 16, 1024);
        SCREEN_MAX_HEIGHT = b.defineInRange("maxHeight", 400, 16, 1024);
        b.pop();
        SPEC = b.build();
    }

    private NCConfig() {}
}
