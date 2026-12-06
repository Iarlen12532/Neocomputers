package com.neocomputers.client;

import com.neocomputers.network.FramePayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class ClientPayloadHandler {
    public static void onFrame(FramePayload p, IPayloadContext ctx) {
        FrameTextures.update(p.pos(), p.w(), p.h(), p.data());
    }

    private ClientPayloadHandler() {}
}
