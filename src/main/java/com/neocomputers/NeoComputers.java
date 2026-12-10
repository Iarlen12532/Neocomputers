package com.neocomputers;

import com.neocomputers.core.NCConfig;
import com.neocomputers.core.registry.ModBlockEntities;
import com.neocomputers.core.registry.ModBlocks;
import com.neocomputers.core.registry.ModCreativeTabs;
import com.neocomputers.core.registry.ModDataComponents;
import com.neocomputers.core.registry.ModEntities;
import com.neocomputers.core.registry.ModItems;
import com.neocomputers.core.registry.ModMenus;
import com.neocomputers.core.registry.ModSounds;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import com.neocomputers.core.NCCommands;
import com.neocomputers.vm.MachineManager;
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
        ModMenus.MENUS.register(modBus);
        ModDataComponents.TYPES.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        container.registerConfig(ModConfig.Type.COMMON, NCConfig.SPEC);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> NCCommands.register(e));
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> { com.neocomputers.phone.PhoneManager.stopAll(); MachineManager.shutdown(); });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post e) -> com.neocomputers.phone.PhoneManager.tick(e.getServer()));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> com.neocomputers.phone.PhoneManager.remove(e.getEntity().getUUID()));
        LOGGER.info("NeoComputers carregado (fase 6c).");
    }
}
