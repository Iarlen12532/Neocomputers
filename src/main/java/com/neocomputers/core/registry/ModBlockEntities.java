package com.neocomputers.core.registry;

import com.neocomputers.NeoComputers;
import com.neocomputers.core.blockentity.ComputerCaseBlockEntity;
import com.neocomputers.core.blockentity.MonitorBlockEntity;
import com.neocomputers.datacenter.CoolerBlockEntity;
import com.neocomputers.datacenter.ServerBlockEntity;
import com.neocomputers.phone.CellAntennaBlockEntity;
import com.neocomputers.phone.RouterBlockEntity;
import com.neocomputers.devices.CompactComputerBlockEntity;
import com.neocomputers.devices.PrinterBlockEntity;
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

    public static final Supplier<BlockEntityType<CompactComputerBlockEntity>> COMPACT_COMPUTER =
            BLOCK_ENTITIES.register("compact_computer", () ->
                    BlockEntityType.Builder.of(CompactComputerBlockEntity::new,
                            ModBlocks.LAPTOPS.stream().map(b -> (net.minecraft.world.level.block.Block) b.get()).toArray(net.minecraft.world.level.block.Block[]::new)).build(null));

    public static final Supplier<BlockEntityType<PrinterBlockEntity>> PRINTER =
            BLOCK_ENTITIES.register("printer", () ->
                    BlockEntityType.Builder.of(PrinterBlockEntity::new, ModBlocks.PRINTER.get()).build(null));

    public static final Supplier<BlockEntityType<ServerBlockEntity>> SERVER =
            BLOCK_ENTITIES.register("server", () ->
                    BlockEntityType.Builder.of(ServerBlockEntity::new, ModBlocks.SERVER.get()).build(null));

    public static final Supplier<BlockEntityType<CoolerBlockEntity>> COOLER =
            BLOCK_ENTITIES.register("cooler", () ->
                    BlockEntityType.Builder.of(CoolerBlockEntity::new, ModBlocks.COOLER.get()).build(null));

    public static final Supplier<BlockEntityType<RouterBlockEntity>> ROUTER =
            BLOCK_ENTITIES.register("router", () ->
                    BlockEntityType.Builder.of(RouterBlockEntity::new, ModBlocks.ROUTER.get()).build(null));

    public static final Supplier<BlockEntityType<CellAntennaBlockEntity>> CELL_ANTENNA =
            BLOCK_ENTITIES.register("cell_antenna", () ->
                    BlockEntityType.Builder.of(CellAntennaBlockEntity::new, ModBlocks.CELL_ANTENNA.get()).build(null));

    private ModBlockEntities() {}
}
