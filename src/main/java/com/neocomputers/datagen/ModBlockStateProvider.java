package com.neocomputers.datagen;

import com.neocomputers.NeoComputers;
import com.neocomputers.core.registry.ModBlocks;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public class ModBlockStateProvider extends BlockStateProvider {
    public ModBlockStateProvider(PackOutput out, ExistingFileHelper files) {
        super(out, NeoComputers.MOD_ID, files);
    }

    @Override
    protected void registerStatesAndModels() {
        orientable("computer_case");
        orientable("monitor");

        BlockModelBuilder kb = models().getBuilder("keyboard")
                .parent(new ModelFile.UncheckedModelFile(mcLoc("block/block")))
                .texture("particle", modLoc("block/keyboard_top"))
                .texture("top", modLoc("block/keyboard_top"))
                .texture("side", modLoc("block/keyboard_side"));
        kb.element().from(2, 0, 2).to(14, 2, 14)
                .face(net.minecraft.core.Direction.UP).texture("#top").end()
                .face(net.minecraft.core.Direction.NORTH).texture("#side").end()
                .face(net.minecraft.core.Direction.SOUTH).texture("#side").end()
                .face(net.minecraft.core.Direction.EAST).texture("#side").end()
                .face(net.minecraft.core.Direction.WEST).texture("#side").end()
                .face(net.minecraft.core.Direction.DOWN).texture("#side").end()
                .end();
        horizontalBlock(ModBlocks.KEYBOARD.get(), kb);
    }

    private void orientable(String name) {
        var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK
                .get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(NeoComputers.MOD_ID, name));
        ModelFile model = models().orientable(name,
                modLoc("block/" + name + "_side"),
                modLoc("block/" + name + "_front"),
                modLoc("block/" + name + "_top"));
        horizontalBlock(block, model);
    }
}
