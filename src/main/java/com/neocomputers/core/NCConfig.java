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
    public static final ModConfigSpec.BooleanValue DC_REQUIRE_ENERGY;
    public static final ModConfigSpec.IntValue DC_ENERGY_PER_TICK;
    public static final ModConfigSpec.BooleanValue DC_REQUIRE_COOLING;
    public static final ModConfigSpec.IntValue DC_COOLER_CAPACITY;
    public static final ModConfigSpec.DoubleValue DC_UNCOOLED_FACTOR;
    public static final ModConfigSpec.DoubleValue DC_BUDGET_PER_NODE;
    public static final ModConfigSpec.IntValue DC_RAM_PER_NODE_KB;
    public static final ModConfigSpec.IntValue DC_RAM_CAP_KB;
    public static final ModConfigSpec.DoubleValue DC_THREADS_PER_NODE;
    public static final ModConfigSpec.DoubleValue DC_SYNERGY;
    public static final ModConfigSpec.BooleanValue DC_SHARE;
    public static final ModConfigSpec.IntValue DC_MAX_BLOCKS;
    public static final ModConfigSpec.IntValue ANTENNA_MIN_Y;
    public static final ModConfigSpec.IntValue ANTENNA_BASE_RANGE;
    public static final ModConfigSpec.DoubleValue ANTENNA_RANGE_PER_BLOCK;
    public static final ModConfigSpec.IntValue ANTENNA_MAX_RANGE;
    public static final ModConfigSpec.IntValue WIFI_RANGE;
    public static final ModConfigSpec.BooleanValue INTERNET_ENABLED;
    public static final ModConfigSpec.BooleanValue INTERNET_ALLOW_LOCAL;
    public static final ModConfigSpec.IntValue INTERNET_MAX_BYTES;
    public static final ModConfigSpec.IntValue INTERNET_TIMEOUT_SEC;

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
        SCREEN_MAX_WIDTH = b.comment("Resolucao maxima que o Lua pode pedir (frames muito grandes e incompressiveis sao descartados).")
                .defineInRange("maxPixelWidth", 960, 16, 1024);
        SCREEN_MAX_HEIGHT = b.defineInRange("maxPixelHeight", 400, 16, 1024);
        b.pop();
        b.push("datacenter");
        DC_REQUIRE_ENERGY = b.comment("Data centers consomem FE e so funcionam com energia.").define("requireEnergy", false);
        DC_ENERGY_PER_TICK = b.comment("Consumo de cada data center (FE/tick), se requireEnergy.")
                .defineInRange("energyPerTick", 20, 0, 1_000_000);
        DC_REQUIRE_COOLING = b.comment("Sem refrigeracao, o data center rende so uncooledFactor.").define("requireCooling", true);
        DC_COOLER_CAPACITY = b.comment("Quantos data centers cada refrigerador mantem frios.")
                .defineInRange("coolerCapacity", 2, 1, 64);
        DC_UNCOOLED_FACTOR = b.defineInRange("uncooledFactor", 0.5, 0.0, 1.0);
        DC_BUDGET_PER_NODE = b.comment("Instrucoes por tick somadas (multiplicador) por data center.")
                .defineInRange("budgetPerNode", 1.0, 0.0, 1000.0);
        DC_RAM_PER_NODE_KB = b.comment("RAM extra (KB) por data center.").defineInRange("ramPerNodeKb", 256, 0, 1_048_576);
        DC_RAM_CAP_KB = b.comment("Teto de RAM extra vinda do supercomputador (KB).")
                .defineInRange("ramCapKb", 65_536, 0, 1_048_576);
        DC_THREADS_PER_NODE = b.comment("Threads extras do pool de VMs por data center.")
                .defineInRange("threadsPerNode", 0.5, 0.0, 16.0);
        DC_SYNERGY = b.comment("Ganho extra cumulativo por data center alem do primeiro (0.05 = 5%).")
                .defineInRange("synergy", 0.05, 0.0, 1.0);
        DC_SHARE = b.comment("Divide o bonus entre os computadores ligados a mesma rede.").define("shareAmongComputers", true);
        DC_MAX_BLOCKS = b.comment("Tamanho maximo da rede varrida (blocos).").defineInRange("maxBlocks", 512, 8, 8192);
        b.pop();
        b.push("phone");
        ANTENNA_MIN_Y = b.comment("Altura minima (Y) da antena de celular; ela tambem precisa ver o ceu.")
                .defineInRange("antennaMinY", 80, -64, 320);
        ANTENNA_BASE_RANGE = b.comment("Alcance base (blocos) de uma antena na altura minima.")
                .defineInRange("antennaBaseRange", 96, 8, 4096);
        ANTENNA_RANGE_PER_BLOCK = b.comment("Alcance extra (blocos) por bloco de altura acima do minimo.")
                .defineInRange("antennaRangePerBlock", 2.0, 0.0, 64.0);
        ANTENNA_MAX_RANGE = b.comment("Alcance maximo de uma antena (blocos).")
                .defineInRange("antennaMaxRange", 400, 8, 8192);
        WIFI_RANGE = b.comment("Alcance do Wi-Fi do roteador (blocos).").defineInRange("wifiRange", 24, 2, 256);
        b.pop();
        b.push("internet");
        INTERNET_ENABLED = b.comment("Placa de internet: permite o Lua dos computadores baixar paginas HTTP/HTTPS (wget, pastebin).")
                .define("enabled", true);
        INTERNET_ALLOW_LOCAL = b.comment("Permitir enderecos de rede local (127.0.0.1, 192.168.x.x...). Deixe false em servidor publico.")
                .define("allowLocalNetwork", false);
        INTERNET_MAX_BYTES = b.comment("Tamanho maximo de uma resposta, em bytes.").defineInRange("maxResponseBytes", 4 << 20, 1024, 64 << 20);
        INTERNET_TIMEOUT_SEC = b.comment("Tempo maximo de uma requisicao, em segundos.").defineInRange("timeoutSeconds", 15, 2, 120);
        b.pop();
        SPEC = b.build();
    }

    private NCConfig() {}
}
