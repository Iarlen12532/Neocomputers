package com.neocomputers.client;

import com.neocomputers.NeoComputers;
import com.neocomputers.core.registry.ModBlockEntities;
import com.neocomputers.core.registry.ModEntities;
import net.minecraft.client.renderer.entity.NoopRenderer;
import com.neocomputers.core.registry.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = NeoComputers.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    @SubscribeEvent
    public static void screens(RegisterMenuScreensEvent e) {
        e.register(ModMenus.CASE.get(), CaseScreen::new);
        e.register(ModMenus.SERVER.get(), ServerScreen::new);
        e.register(ModMenus.LAPTOP.get(), LaptopScreen::new);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerBlockEntityRenderer(ModBlockEntities.MONITOR.get(), MonitorRenderer::new);
        e.registerBlockEntityRenderer(ModBlockEntities.COMPACT_COMPUTER.get(), CompactRenderer::new);
        e.registerBlockEntityRenderer(ModBlockEntities.SERVER.get(), ServerRenderer::new);
        e.registerBlockEntityRenderer(ModBlockEntities.COOLER.get(), CoolerRenderer::new);
        e.registerEntityRenderer(ModEntities.SEAT.get(), NoopRenderer::new);
    }

    private ClientSetup() {}
}
