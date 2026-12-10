package com.neocomputers.core.registry;

import com.neocomputers.NeoComputers;
import com.neocomputers.core.block.ChairBlock;
import com.neocomputers.core.block.CompactComputerBlock;
import com.neocomputers.core.block.LaptopModel;
import com.neocomputers.core.block.ComputerCaseBlock;
import com.neocomputers.core.block.KeyboardBlock;
import com.neocomputers.core.block.MonitorBlock;
import com.neocomputers.core.block.PrinterBlock;
import com.neocomputers.core.block.RouterBlock;
import com.neocomputers.datacenter.CoolerBlock;
import com.neocomputers.datacenter.DataCableBlock;
import com.neocomputers.datacenter.ServerBlock;
import com.neocomputers.phone.CellAntennaBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(NeoComputers.MOD_ID);

    /** Todos os notebooks (na ordem de LaptopModel); preenchido por laptop(). */
    public static final java.util.List<DeferredBlock<CompactComputerBlock>> LAPTOPS = new java.util.ArrayList<>();

    private static DeferredBlock<CompactComputerBlock> laptop(LaptopModel m) {
        DeferredBlock<CompactComputerBlock> b = BLOCKS.register(m.blockId, () -> new CompactComputerBlock(machine().noOcclusion(), m));
        LAPTOPS.add(b);
        return b;
    }

    private static BlockBehaviour.Properties machine() {
        return BlockBehaviour.Properties.of().strength(2.0f, 6.0f).sound(SoundType.METAL);
    }

    public static final DeferredBlock<ComputerCaseBlock> COMPUTER_CASE =
            BLOCKS.register("computer_case", () -> new ComputerCaseBlock(machine()));
    public static final DeferredBlock<MonitorBlock> MONITOR =
            BLOCKS.register("monitor", () -> new MonitorBlock(machine().noOcclusion()));
    public static final DeferredBlock<KeyboardBlock> KEYBOARD =
            BLOCKS.register("keyboard", () -> new KeyboardBlock(
                    BlockBehaviour.Properties.of().strength(0.5f).sound(SoundType.METAL).noOcclusion()));

    // Fase 4
    public static final DeferredBlock<CompactComputerBlock> COMPACT_COMPUTER = laptop(LaptopModel.GAMING);   // notebook gamer (id antigo)
    public static final DeferredBlock<CompactComputerBlock> LAPTOP_PRO = laptop(LaptopModel.PRO);
    public static final DeferredBlock<CompactComputerBlock> LAPTOP_ULTRA = laptop(LaptopModel.ULTRA);
    public static final DeferredBlock<CompactComputerBlock> LAPTOP_BUSINESS = laptop(LaptopModel.BUSINESS);
    public static final DeferredBlock<CompactComputerBlock> LAPTOP_CLOUD = laptop(LaptopModel.CLOUD);
    public static final DeferredBlock<CompactComputerBlock> LAPTOP_RETRO = laptop(LaptopModel.RETRO);
    public static final DeferredBlock<CompactComputerBlock> LAPTOP_BASIC = laptop(LaptopModel.BASIC);
    public static final DeferredBlock<RouterBlock> ROUTER =
            BLOCKS.register("router", () -> new RouterBlock(machine().noOcclusion()));
    public static final DeferredBlock<PrinterBlock> PRINTER =
            BLOCKS.register("printer", () -> new PrinterBlock(machine().noOcclusion()));
    public static final DeferredBlock<ChairBlock> CHAIR =
            BLOCKS.register("chair", () -> new ChairBlock(
                    BlockBehaviour.Properties.of().strength(1.0f).sound(SoundType.WOOL).noOcclusion()));

    // Fase 5
    public static final DeferredBlock<ServerBlock> SERVER =
            BLOCKS.register("server", () -> new ServerBlock(machine().noOcclusion()));
    public static final DeferredBlock<CellAntennaBlock> CELL_ANTENNA =
            BLOCKS.register("cell_antenna", () -> new CellAntennaBlock(machine().noOcclusion()));
    public static final DeferredBlock<CoolerBlock> COOLER =
            BLOCKS.register("cooler", () -> new CoolerBlock(machine()));
    public static final DeferredBlock<DataCableBlock> DATA_CABLE =
            BLOCKS.register("data_cable", () -> new DataCableBlock(
                    BlockBehaviour.Properties.of().strength(0.5f).sound(SoundType.METAL).noOcclusion()));

    private ModBlocks() {}
}
