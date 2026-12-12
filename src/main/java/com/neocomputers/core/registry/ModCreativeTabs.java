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
                        for (var lp : ModItems.LAPTOPS) out.accept(lp.get());
                        out.accept(ModItems.ROUTER.get());
                        out.accept(ModItems.PRINTER.get());
                        out.accept(ModItems.CHAIR.get());
                        out.accept(ModItems.PHONE.get());
                        out.accept(ModItems.SIM_CARD.get());
                        out.accept(ModItems.CELL_ANTENNA.get());
                        out.accept(ModItems.SERVER.get());
                        out.accept(ModItems.COOLER.get());
                        out.accept(ModItems.DATA_CABLE.get());
                        out.accept(ModItems.CPU_1.get()); out.accept(ModItems.CPU_2.get()); out.accept(ModItems.CPU_3.get());
                        out.accept(ModItems.MEMORY_1.get()); out.accept(ModItems.MEMORY_2.get()); out.accept(ModItems.MEMORY_3.get());
                        out.accept(ModItems.GPU_1.get()); out.accept(ModItems.GPU_2.get()); out.accept(ModItems.GPU_3.get());
                        out.accept(ModItems.EEPROM.get());
                        out.accept(ModItems.SERVER_BOARD_STORAGE.get()); out.accept(ModItems.HDD.get()); out.accept(ModItems.SSD.get()); out.accept(ModItems.SSD_PRO.get());
                        out.accept(ModItems.SERVER_BOARD_COMPUTE.get());
                        out.accept(ModItems.SERVER_BOARD_GRAPHICS.get());
                        out.accept(ModItems.SERVER_BOARD_LINK.get());
                    })
                    .build());

    private ModCreativeTabs() {}
}
