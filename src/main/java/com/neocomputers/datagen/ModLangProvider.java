package com.neocomputers.datagen;

import com.neocomputers.NeoComputers;
import com.neocomputers.core.registry.ModBlocks;
import com.neocomputers.core.registry.ModItems;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

public class ModLangProvider extends LanguageProvider {
    private final boolean pt;

    public ModLangProvider(PackOutput out, String locale) {
        super(out, NeoComputers.MOD_ID, locale);
        this.pt = locale.equals("pt_br");
    }

    private String t(String en, String ptbr) { return pt ? ptbr : en; }

    @Override
    protected void addTranslations() {
        add("itemGroup.neocomputers", "NeoComputers");
        add(ModBlocks.COMPUTER_CASE.get(), t("Computer Case", "Gabinete"));
        add(ModBlocks.MONITOR.get(), "Monitor");
        add(ModBlocks.KEYBOARD.get(), t("Keyboard", "Teclado"));
        add(ModBlocks.COMPACT_COMPUTER.get(), t("Gaming Laptop", "Notebook Gamer"));
        add(ModBlocks.LAPTOP_PRO.get(), t("Pro Laptop", "Notebook Pro"));
        add(ModBlocks.LAPTOP_ULTRA.get(), "Ultrabook");
        add(ModBlocks.LAPTOP_BUSINESS.get(), t("Business Laptop", "Notebook Executivo"));
        add(ModBlocks.LAPTOP_CLOUD.get(), t("Cloud Laptop", "Notebook Nuvem"));
        add(ModBlocks.LAPTOP_RETRO.get(), t("Retro Laptop", "Notebook Retro"));
        add(ModBlocks.LAPTOP_BASIC.get(), t("Basic Laptop", "Notebook Basico"));
        add(ModBlocks.ROUTER.get(), t("Wi-Fi Router", "Roteador Wi-Fi"));
        add(ModBlocks.PRINTER.get(), t("Office Printer", "Impressora Multifuncional"));
        add(ModBlocks.CHAIR.get(), t("Gaming Chair", "Cadeira Gamer"));
        add(ModBlocks.SERVER.get(), t("Server", "Servidor"));
        add(ModBlocks.CELL_ANTENNA.get(), t("Cell Antenna", "Antena de Celular"));
        add(ModItems.SERVER_BOARD_COMPUTE.get(), t("Compute Board", "Placa de Computacao"));
        add(ModItems.SERVER_BOARD_GRAPHICS.get(), t("Graphics Board", "Placa Grafica"));
        add(ModItems.SERVER_BOARD_STORAGE.get(), t("Storage Board", "Placa de Armazenamento"));
        add(ModItems.SERVER_BOARD_LINK.get(), t("Link Board", "Placa de Enlace"));
        add(ModItems.SIM_CARD.get(), t("SIM Card", "Chip SIM"));
        add(ModBlocks.COOLER.get(), t("Cooling Unit", "Unidade de Refrigeracao"));
        add(ModBlocks.DATA_CABLE.get(), t("Data Cable", "Cabo de Dados"));
        add(ModItems.PHONE.get(), t("Phone", "Celular"));
        add(ModItems.CPU_1.get(), t("Processor (Tier 1)", "Processador (Tier 1)"));
        add(ModItems.CPU_2.get(), t("Processor (Tier 2)", "Processador (Tier 2)"));
        add(ModItems.CPU_3.get(), t("Processor (Tier 3)", "Processador (Tier 3)"));
        add(ModItems.MEMORY_1.get(), t("Memory (Tier 1)", "Memoria (Tier 1)"));
        add(ModItems.MEMORY_2.get(), t("Memory (Tier 2)", "Memoria (Tier 2)"));
        add(ModItems.MEMORY_3.get(), t("Memory (Tier 3)", "Memoria (Tier 3)"));
        add(ModItems.GPU_1.get(), t("Graphics Card (Tier 1)", "Placa de Video (Tier 1)"));
        add(ModItems.GPU_2.get(), t("Graphics Card (Tier 2)", "Placa de Video (Tier 2)"));
        add(ModItems.GPU_3.get(), t("Graphics Card (Tier 3)", "Placa de Video (Tier 3)"));
        add(ModItems.EEPROM.get(), "EEPROM");
        add(ModItems.HDD.get(), t("Hard Drive", "HD (disco rigido)"));
        add(ModItems.SSD.get(), t("SSD", "SSD"));
        add(ModItems.SSD_PRO.get(), t("SSD Pro", "SSD Pro"));
        add(ModItems.PRINTED_PAGE.get(), t("Printed Page", "Pagina Impressa"));
    }
}
