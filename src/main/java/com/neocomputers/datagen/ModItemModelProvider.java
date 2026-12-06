package com.neocomputers.datagen;

import com.neocomputers.NeoComputers;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public class ModItemModelProvider extends ItemModelProvider {
    public ModItemModelProvider(PackOutput out, ExistingFileHelper files) {
        super(out, NeoComputers.MOD_ID, files);
    }

    @Override
    protected void registerModels() {
        for (String n : new String[] {"computer_case", "monitor", "keyboard", "compact_computer", "router", "printer", "chair", "data_center", "cooler"}) {
            withExistingParent(n, modLoc("block/" + n));
        }
        withExistingParent("data_cable", mcLoc("item/generated")).texture("layer0", modLoc("block/data_cable"));
        for (String n : new String[] {"cpu_1", "cpu_2", "cpu_3", "memory_1", "memory_2", "memory_3",
                "gpu_1", "gpu_2", "gpu_3", "eeprom", "printed_page"}) {
            withExistingParent(n, mcLoc("item/generated")).texture("layer0", modLoc("item/" + n));
        }
    }
}
