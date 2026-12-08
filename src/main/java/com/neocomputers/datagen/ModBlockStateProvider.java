package com.neocomputers.datagen;

import com.neocomputers.NeoComputers;
import com.neocomputers.core.registry.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.minecraft.world.level.block.PipeBlock;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.MultiPartBlockStateBuilder;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public class ModBlockStateProvider extends BlockStateProvider {
    public ModBlockStateProvider(PackOutput out, ExistingFileHelper files) {
        super(out, NeoComputers.MOD_ID, files);
    }

    private ResourceLocation t(String n) { return modLoc("block/" + n); }

    @Override
    protected void registerStatesAndModels() {
        // Gabinete: norte = frente, sul = costas (ventoinha), lados, topo/base.
        BlockModelBuilder cs = models().cube("computer_case",
                t("computer_case_top"), t("computer_case_top"),
                t("computer_case_front"), t("computer_case_back"),
                t("computer_case_side"), t("computer_case_side"))
                .texture("particle", t("computer_case_side"));
        horizontalBlock(ModBlocks.COMPUTER_CASE.get(), cs);

        BlockModelBuilder mon = models().cube("monitor",
                t("monitor_back"), t("monitor_back"),
                t("monitor_front"), t("monitor_back"),
                t("monitor_back"), t("monitor_back"))
                .texture("particle", t("monitor_back"));
        horizontalBlock(ModBlocks.MONITOR.get(), mon);

        BlockModelBuilder kb = models().getBuilder("keyboard")
                .parent(new ModelFile.UncheckedModelFile(mcLoc("block/block")))
                .texture("particle", t("keyboard_side"))
                .texture("top", t("keyboard_top"))
                .texture("side", t("keyboard_side"));
        kb.element().from(1, 0, 3).to(15, 2, 13)
                .face(Direction.UP).texture("#top").end()
                .face(Direction.NORTH).texture("#side").end()
                .face(Direction.SOUTH).texture("#side").end()
                .face(Direction.EAST).texture("#side").end()
                .face(Direction.WEST).texture("#side").end()
                .face(Direction.DOWN).texture("#side").end()
                .end();
        horizontalBlock(ModBlocks.KEYBOARD.get(), kb);

        // Notebook, impressora, roteador, cadeira, antena, servidor, refrigerador e cabo: modelos e blockstates JSON estaticos
        // em src/main/resources (gerados por tools/gen_models.py), nao pelo datagen.
    }
}
