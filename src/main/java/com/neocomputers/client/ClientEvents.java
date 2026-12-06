package com.neocomputers.client;

import com.neocomputers.NeoComputers;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

@EventBusSubscriber(modid = NeoComputers.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {
    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut e) {
        FrameTextures.clear();
    }

    private ClientEvents() {}
}
