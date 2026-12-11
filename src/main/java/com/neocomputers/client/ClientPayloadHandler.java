package com.neocomputers.client;

import com.neocomputers.network.FramePayload;
import com.neocomputers.network.PhotoRequestPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class ClientPayloadHandler {
    public static void onFrame(FramePayload p, IPayloadContext ctx) {
        FrameTextures.update(p.pos(), p.w(), p.h(), p.data());
    }

    public static void onPhotoRequest(PhotoRequestPayload p, IPayloadContext ctx) {
        ClientCamera.begin(p.selfie());
    }

    public static void onPreview(com.neocomputers.network.PhonePreviewPayload p, IPayloadContext ctx) {
        ClientPreview.set(p.on(), p.x(), p.y(), p.w(), p.h(), p.selfie());
    }

    private ClientPayloadHandler() {}
}
