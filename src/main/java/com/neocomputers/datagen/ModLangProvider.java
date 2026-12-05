package com.neocomputers.datagen;

import com.neocomputers.NeoComputers;
import com.neocomputers.core.registry.ModBlocks;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

public class ModLangProvider extends LanguageProvider {
    private final boolean pt;

    public ModLangProvider(PackOutput out, String locale) {
        super(out, NeoComputers.MOD_ID, locale);
        this.pt = locale.equals("pt_br");
    }

    @Override
    protected void addTranslations() {
        add("itemGroup.neocomputers", "NeoComputers");
        add(ModBlocks.COMPUTER_CASE.get(), pt ? "Gabinete" : "Computer Case");
        add(ModBlocks.MONITOR.get(), pt ? "Monitor" : "Monitor");
        add(ModBlocks.KEYBOARD.get(), pt ? "Teclado" : "Keyboard");
    }
}
