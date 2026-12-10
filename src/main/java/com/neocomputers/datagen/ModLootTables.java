package com.neocomputers.datagen;

import com.neocomputers.core.registry.ModBlocks;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;

public final class ModLootTables {
    public static LootTableProvider create(PackOutput out, CompletableFuture<HolderLookup.Provider> lookup) {
        return new LootTableProvider(out, Set.of(),
                List.of(new LootTableProvider.SubProviderEntry(BlockLoot::new, LootContextParamSets.BLOCK)), lookup);
    }

    static class BlockLoot extends BlockLootSubProvider {
        BlockLoot(HolderLookup.Provider lookup) {
            super(Set.of(), FeatureFlags.REGISTRY.allFlags(), lookup);
        }

        @Override
        protected void generate() {
            dropSelf(ModBlocks.COMPUTER_CASE.get());
            dropSelf(ModBlocks.MONITOR.get());
            dropSelf(ModBlocks.KEYBOARD.get());
            for (var lp : ModBlocks.LAPTOPS) dropSelf(lp.get());
            dropSelf(ModBlocks.ROUTER.get());
            dropSelf(ModBlocks.PRINTER.get());
            dropSelf(ModBlocks.CHAIR.get());
            dropSelf(ModBlocks.SERVER.get());
            dropSelf(ModBlocks.CELL_ANTENNA.get());
            dropSelf(ModBlocks.COOLER.get());
            dropSelf(ModBlocks.DATA_CABLE.get());
        }

        @Override
        protected Iterable<Block> getKnownBlocks() {
            return ModBlocks.BLOCKS.getEntries().stream().map(h -> (Block) h.value())::iterator;
        }
    }

    private ModLootTables() {}
}
