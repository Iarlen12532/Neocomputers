package com.neocomputers.datagen;

import com.neocomputers.NeoComputers;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;

@EventBusSubscriber(modid = NeoComputers.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class DataGenerators {
    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        DataGenerator gen = event.getGenerator();
        PackOutput out = gen.getPackOutput();
        ExistingFileHelper files = event.getExistingFileHelper();
        CompletableFuture<HolderLookup.Provider> lookup = event.getLookupProvider();

        gen.addProvider(event.includeClient(), new ModBlockStateProvider(out, files));
        gen.addProvider(event.includeClient(), new ModItemModelProvider(out, files));
        gen.addProvider(event.includeClient(), new ModLangProvider(out, "en_us"));
        gen.addProvider(event.includeClient(), new ModLangProvider(out, "pt_br"));
        gen.addProvider(event.includeServer(), ModLootTables.create(out, lookup));
        gen.addProvider(event.includeServer(), new ModRecipes(out, lookup));
    }

    private DataGenerators() {}
}
