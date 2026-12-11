package com.neocomputers.network;

import com.neocomputers.NeoComputers;
import com.neocomputers.client.ClientPayloadHandler;
import com.neocomputers.core.blockentity.ComputerCaseBlockEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = NeoComputers.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class NCNetwork {
    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar r = event.registrar("1");
        r.playToClient(FramePayload.TYPE, FramePayload.CODEC, ClientPayloadHandler::onFrame);
        r.playToServer(InputPayload.TYPE, InputPayload.CODEC, NCNetwork::onInput);
        r.playToClient(PhonePreviewPayload.TYPE, PhonePreviewPayload.CODEC, ClientPayloadHandler::onPreview);
        r.playToClient(PhotoRequestPayload.TYPE, PhotoRequestPayload.CODEC, ClientPayloadHandler::onPhotoRequest);
        r.playToServer(PhotoPayload.TYPE, PhotoPayload.CODEC, NCNetwork::onPhoto);
    }

    private static void onInput(InputPayload p, IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer sp)) return;
        if (p.pos().equals(com.neocomputers.phone.PhoneManager.POS)) {
            com.neocomputers.phone.PhoneManager.input(sp, p); // celular
            return;
        }
        if (sp.distanceToSqr(Vec3.atCenterOf(p.pos())) > 144) return; // longe demais
        if (!(sp.level().getBlockEntity(p.pos()) instanceof ComputerCaseBlockEntity be)) return;
        String addr = be.getAddress().toString();
        String name = sp.getGameProfile().getName();
        switch (p.kind()) {
            case 0 -> be.pushSignal("key_down", addr, p.a(), p.b(), name);
            case 1 -> be.pushSignal("touch", addr, p.a(), p.b(), p.c(), name);
            default -> { }
        }
    }

    private static void onPhoto(PhotoPayload p, IPayloadContext ctx) {
        if (ctx.player() instanceof ServerPlayer sp) com.neocomputers.phone.PhoneManager.onPhoto(sp, p.data());
    }

    private NCNetwork() {}
}
