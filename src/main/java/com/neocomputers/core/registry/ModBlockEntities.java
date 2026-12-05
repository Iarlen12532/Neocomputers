package com.neocomputers.core.registry;

import com.neocomputers.NeoComputers;
import com.neocomputers.core.blockentity.ComputerCaseBlockEntity;
import com.neocomputers.core.blockentity.MonitorBlockEntity;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, NeoComputers.MOD_ID);

    public static final Supplier<BlockEntityType<ComputerCaseBlockEntity>> COMPUTER_CASE =
            BLOCK_ENTITIES.register("computer_case", () ->
                    BlockEntityType.Builder.of(ComputerCaseBlockEntity::new, ModBlocks.COMPUTER_CASE.get()).build(null));

    public static final Supplier<BlockEntityType<MonitorBlockEntity>> MONITOR =
            BLOCK_ENTITIES.register("monitor", () ->
                    BlockEntityType.Builder.of(MonitorBlockEntity::new, ModBlocks.MONITOR.get()).build(null));

    private ModBlockEntities() {}
}
