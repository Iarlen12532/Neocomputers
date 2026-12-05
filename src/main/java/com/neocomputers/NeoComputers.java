package com.neocomputers;

import com.neocomputers.core.NCConfig;
import com.neocomputers.core.registry.ModBlockEntities;
import com.neocomputers.core.registry.ModBlocks;
import com.neocomputers.core.registry.ModCreativeTabs;
import com.neocomputers.core.registry.ModItems;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

@Mod(NeoComputers.MOD_ID)
public class NeoComputers {
    public static final String MOD_ID = "neocomputers";
    public static final Logger LOGGER = LogUtils.getLogger();

    public NeoComputers(IEventBus modBus, ModContainer container) {
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        container.registerConfig(ModConfig.Type.COMMON, NCConfig.SPEC);
        LOGGER.info("NeoComputers carregado (fase 1).");
    }
}
