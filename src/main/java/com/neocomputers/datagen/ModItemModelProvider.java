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
    }
}
