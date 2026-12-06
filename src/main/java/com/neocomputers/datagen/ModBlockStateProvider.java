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

        // ---- Fase 4 ----
        BlockModelBuilder cc = models().getBuilder("compact_computer")
                .parent(new ModelFile.UncheckedModelFile(mcLoc("block/block")))
                .texture("particle", t("computer_case_side"))
                .texture("side", t("computer_case_side"))
                .texture("top", t("computer_case_top"))
                .texture("screen", t("monitor_front"))
                .texture("back", t("monitor_back"));
        cc.element().from(1, 0, 2).to(15, 3, 14)
                .face(Direction.UP).texture("#top").end()
                .face(Direction.DOWN).texture("#top").end()
                .face(Direction.NORTH).texture("#side").end()
                .face(Direction.SOUTH).texture("#side").end()
                .face(Direction.EAST).texture("#side").end()
                .face(Direction.WEST).texture("#side").end()
                .end();
        cc.element().from(1, 3, 12).to(15, 13, 13.5f)
                .face(Direction.NORTH).uvs(0, 0, 16, 16).texture("#screen").end()
                .face(Direction.SOUTH).texture("#back").end()
                .face(Direction.UP).texture("#back").end()
                .face(Direction.EAST).texture("#back").end()
                .face(Direction.WEST).texture("#back").end()
                .end();
        horizontalBlock(ModBlocks.COMPACT_COMPUTER.get(), cc);

        simpleBlock(ModBlocks.ROUTER.get(),
                models().cubeBottomTop("router", t("router_side"), t("router_top"), t("router_top")));

        horizontalBlock(ModBlocks.PRINTER.get(),
                models().orientable("printer", t("printer_side"), t("printer_side"), t("printer_top")));

        // ---- Fase 5 ----
        horizontalBlock(ModBlocks.DATA_CENTER.get(),
                models().orientable("data_center", t("data_center_side"), t("data_center_front"), t("data_center_top")));

        simpleBlock(ModBlocks.COOLER.get(),
                models().cubeBottomTop("cooler", t("cooler_side"), t("cooler_top"), t("cooler_top")));

        BlockModelBuilder cableCore = models().getBuilder("data_cable_core")
                .parent(new ModelFile.UncheckedModelFile(mcLoc("block/block")))
                .texture("particle", t("data_cable")).texture("all", t("data_cable"));
        cableCore.element().from(5, 5, 5).to(11, 11, 11).allFaces((d, f) -> f.texture("#all")).end();
        BlockModelBuilder cableArm = models().getBuilder("data_cable_arm")
                .parent(new ModelFile.UncheckedModelFile(mcLoc("block/block")))
                .texture("particle", t("data_cable")).texture("all", t("data_cable"));
        cableArm.element().from(5, 5, 0).to(11, 11, 5).allFaces((d, f) -> f.texture("#all")).end(); // braco para o norte

        MultiPartBlockStateBuilder cable = getMultipartBuilder(ModBlocks.DATA_CABLE.get());
        cable.part().modelFile(cableCore).addModel().end();
        cable.part().modelFile(cableArm).addModel().condition(PipeBlock.NORTH, true).end();
        cable.part().modelFile(cableArm).rotationY(90).addModel().condition(PipeBlock.EAST, true).end();
        cable.part().modelFile(cableArm).rotationY(180).addModel().condition(PipeBlock.SOUTH, true).end();
        cable.part().modelFile(cableArm).rotationY(270).addModel().condition(PipeBlock.WEST, true).end();
        cable.part().modelFile(cableArm).rotationX(270).addModel().condition(PipeBlock.UP, true).end();
        cable.part().modelFile(cableArm).rotationX(90).addModel().condition(PipeBlock.DOWN, true).end();

        BlockModelBuilder chair = models().getBuilder("chair")
                .parent(new ModelFile.UncheckedModelFile(mcLoc("block/block")))
                .texture("particle", t("chair_fabric"))
                .texture("fabric", t("chair_fabric"))
                .texture("metal", t("chair_metal"));
        chair.element().from(3, 0, 3).to(13, 1, 13).allFaces((d, f) -> f.texture("#metal")).end();
        chair.element().from(7, 1, 7).to(9, 6, 9).allFaces((d, f) -> f.texture("#metal")).end();
        chair.element().from(2, 6, 2).to(14, 8, 14).allFaces((d, f) -> f.texture("#fabric")).end();
        chair.element().from(2, 8, 12).to(14, 16, 14).allFaces((d, f) -> f.texture("#fabric")).end();
        horizontalBlock(ModBlocks.CHAIR.get(), chair);
    }
}
