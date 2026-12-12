package com.neocomputers.datagen;

import com.neocomputers.core.registry.ModBlocks;
import com.neocomputers.core.registry.ModItems;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

/** Receitas de sobrevivencia (so itens vanilla). */
public class ModRecipes extends RecipeProvider {
    public ModRecipes(PackOutput out, CompletableFuture<HolderLookup.Provider> lookup) { super(out, lookup); }

    private static void shaped(RecipeOutput o, ItemLike result, int count, String[] rows, Object... keys) {
        ShapedRecipeBuilder b = ShapedRecipeBuilder.shaped(RecipeCategory.MISC, result, count);
        for (String r : rows) b.pattern(r);
        for (int i = 0; i < keys.length; i += 2) b.define((Character) keys[i], (ItemLike) keys[i + 1]);
        b.unlockedBy("has_iron", has(Items.IRON_INGOT)).save(o);
    }

    @Override
    protected void buildRecipes(RecipeOutput o) {
        ItemLike iron = Items.IRON_INGOT, red = Items.REDSTONE, gold = Items.GOLD_INGOT, nug = Items.GOLD_NUGGET,
                dia = Items.DIAMOND, glass = Items.GLASS_PANE, btn = Items.STONE_BUTTON;

        // EEPROM sozinha na bancada = EEPROM limpa (volta ao NeoBIOS padrao); salva quem gravou um firmware que nao inicia
        net.minecraft.data.recipes.ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.EEPROM.get())
                .requires(ModItems.EEPROM.get()).unlockedBy("has_eeprom", has(ModItems.EEPROM.get()))
                .save(o, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(com.neocomputers.NeoComputers.MOD_ID, "eeprom_reset"));
        shaped(o, ModBlocks.COMPUTER_CASE.get(), 1, new String[]{"III", "IRI", "III"}, 'I', iron, 'R', red);
        shaped(o, ModBlocks.MONITOR.get(), 1, new String[]{"III", "IGI", "IRI"}, 'I', iron, 'G', glass, 'R', red);
        shaped(o, ModBlocks.KEYBOARD.get(), 1, new String[]{"BBB", "III"}, 'B', btn, 'I', iron);
        // notebooks: mesma forma, o item do centro define o modelo (o processador vai separado, pela parte interna)
        ItemLike[] lapCenter = {Items.REDSTONE_BLOCK, Items.DIAMOND, Items.GOLD_INGOT, Items.BLACK_DYE, Items.LAPIS_LAZULI, Items.COPPER_INGOT, Items.REDSTONE};
        for (int i = 0; i < ModBlocks.LAPTOPS.size(); i++) {
            shaped(o, ModBlocks.LAPTOPS.get(i).get(), 1, new String[]{"IGI", "ICI", "BBB"}, 'I', iron, 'G', glass, 'C', lapCenter[i], 'B', btn);
        }
        shaped(o, ModBlocks.CELL_ANTENNA.get(), 1, new String[]{" R ", " I ", "III"}, 'I', iron, 'R', red);
        shaped(o, ModItems.SIM_CARD.get(), 2, new String[]{"NNN", "NIN", "NNN"}, 'N', nug, 'I', iron);
        shaped(o, ModItems.SERVER_BOARD_COMPUTE.get(), 1, new String[]{"IRI", "GCG", "IMI"}, 'I', iron, 'R', red, 'G', gold, 'C', ModItems.CPU_1.get(), 'M', ModItems.MEMORY_1.get());
        shaped(o, ModItems.SERVER_BOARD_GRAPHICS.get(), 1, new String[]{"IGI", "RPR", "III"}, 'I', iron, 'G', glass, 'R', red, 'P', ModItems.GPU_1.get());
        shaped(o, ModItems.SERVER_BOARD_LINK.get(), 1, new String[]{"IEI", "RGR", "III"}, 'I', iron, 'E', Items.ENDER_PEARL, 'R', red, 'G', gold);
        shaped(o, ModBlocks.ROUTER.get(), 1, new String[]{"IRI", "RGR", "IRI"}, 'I', iron, 'R', red, 'G', gold);
        shaped(o, ModBlocks.PRINTER.get(), 1, new String[]{"III", "IPI", "IRI"}, 'I', iron, 'P', Items.PAPER, 'R', red);
        shaped(o, ModBlocks.CHAIR.get(), 1, new String[]{"W  ", "WWW", " I "}, 'W', Items.BLUE_WOOL, 'I', iron);

        shaped(o, ModBlocks.SERVER.get(), 1, new String[]{"III", "ICI", "IRI"}, 'I', iron, 'C', ModBlocks.COMPUTER_CASE.get(), 'R', red);
        shaped(o, ModBlocks.COOLER.get(), 1, new String[]{"IBI", "BPB", "IRI"},
                'I', iron, 'B', Items.IRON_BARS, 'P', Items.PACKED_ICE, 'R', red);
        shaped(o, ModBlocks.DATA_CABLE.get(), 6, new String[]{"III", "RRR", "III"}, 'I', iron, 'R', red);

        shaped(o, ModItems.PHONE.get(), 1, new String[]{"IGI", "RCR", "IMI"},
                'I', iron, 'G', glass, 'R', red, 'C', ModItems.CPU_1.get(), 'M', ModItems.MEMORY_1.get());

        shaped(o, ModItems.SERVER_BOARD_STORAGE.get(), 1, new String[]{"IGI", "RHR", "III"}, 'I', iron, 'G', gold, 'R', red, 'H', ModItems.HDD.get());
        shaped(o, ModItems.HDD.get(), 1, new String[]{"III", "IGI", "IRI"}, 'I', iron, 'G', nug, 'R', red);
        shaped(o, ModItems.SSD.get(), 1, new String[]{"GRG", "IMI", "III"}, 'G', nug, 'R', red, 'I', iron, 'M', ModItems.MEMORY_1.get());
        shaped(o, ModItems.SSD_PRO.get(), 1, new String[]{"DDD", "RSR", "III"}, 'D', dia, 'R', red, 'S', ModItems.SSD.get(), 'I', iron);
        shaped(o, ModItems.EEPROM.get(), 1, new String[]{" N ", "NRN", " N "}, 'N', nug, 'R', red);
        shaped(o, ModItems.CPU_1.get(), 1, new String[]{"NRN", "RIR", "NRN"}, 'N', nug, 'R', red, 'I', iron);
        shaped(o, ModItems.CPU_2.get(), 1, new String[]{"GGG", "GCG", "GGG"}, 'G', gold, 'C', ModItems.CPU_1.get());
        shaped(o, ModItems.CPU_3.get(), 1, new String[]{"DDD", "DCD", "DDD"}, 'D', dia, 'C', ModItems.CPU_2.get());
        shaped(o, ModItems.MEMORY_1.get(), 1, new String[]{"RRR", "NIN"}, 'R', red, 'N', nug, 'I', iron);
        shaped(o, ModItems.MEMORY_2.get(), 1, new String[]{"GGG", "GMG", "GGG"}, 'G', gold, 'M', ModItems.MEMORY_1.get());
        shaped(o, ModItems.MEMORY_3.get(), 1, new String[]{"DDD", "DMD", "DDD"}, 'D', dia, 'M', ModItems.MEMORY_2.get());
        shaped(o, ModItems.GPU_1.get(), 1, new String[]{"GRG", "NIN"}, 'G', glass, 'R', red, 'N', nug, 'I', iron);
        shaped(o, ModItems.GPU_2.get(), 1, new String[]{"GGG", "GPG", "GGG"}, 'G', gold, 'P', ModItems.GPU_1.get());
        shaped(o, ModItems.GPU_3.get(), 1, new String[]{"DDD", "DPD", "DDD"}, 'D', dia, 'P', ModItems.GPU_2.get());
    }
}
