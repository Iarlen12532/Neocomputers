package com.neocomputers.core.registry;

import com.neocomputers.NeoComputers;
import com.neocomputers.core.block.ComputerCaseBlock;
import com.neocomputers.core.block.KeyboardBlock;
import com.neocomputers.core.block.MonitorBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(NeoComputers.MOD_ID);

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

    private ModBlocks() {}
}
