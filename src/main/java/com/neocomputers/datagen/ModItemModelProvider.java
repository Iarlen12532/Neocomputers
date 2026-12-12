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
        for (String n : new String[] {"computer_case", "monitor", "keyboard"}) {
            withExistingParent(n, modLoc("block/" + n));
        }
        for (String n : new String[] {"cpu_1", "cpu_2", "cpu_3", "memory_1", "memory_2", "memory_3",
                "gpu_1", "gpu_2", "gpu_3", "eeprom", "hdd", "ssd", "ssd_pro", "printed_page",
                "server_board_compute", "server_board_graphics", "server_board_link", "server_board_storage", "sim_card"}) {
            withExistingParent(n, mcLoc("item/generated")).texture("layer0", modLoc("item/" + n));
        }
    }
}
