package com.neocomputers.core.registry;

import com.neocomputers.NeoComputers;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, NeoComputers.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.neocomputers"))
                    .icon(() -> new ItemStack(ModItems.COMPUTER_CASE.get()))
                    .displayItems((params, out) -> {
                        out.accept(ModItems.COMPUTER_CASE.get());
                        out.accept(ModItems.MONITOR.get());
                        out.accept(ModItems.KEYBOARD.get());
                    })
                    .build());

    private ModCreativeTabs() {}
}
