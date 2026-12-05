package com.neocomputers.core.registry;

import com.neocomputers.NeoComputers;
import net.minecraft.world.item.BlockItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NeoComputers.MOD_ID);

    public static final DeferredItem<BlockItem> COMPUTER_CASE = ITEMS.registerSimpleBlockItem("computer_case", ModBlocks.COMPUTER_CASE);
    public static final DeferredItem<BlockItem> MONITOR = ITEMS.registerSimpleBlockItem("monitor", ModBlocks.MONITOR);
    public static final DeferredItem<BlockItem> KEYBOARD = ITEMS.registerSimpleBlockItem("keyboard", ModBlocks.KEYBOARD);

    private ModItems() {}
}
