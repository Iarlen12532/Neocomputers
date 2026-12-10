package com.neocomputers.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.neocomputers.NeoComputers;
import com.neocomputers.network.PhotoPayload;
import java.io.ByteArrayOutputStream;
import java.util.zip.Deflater;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Camera do celular. O servidor pede a foto; o cliente fecha a tela do celular, esconde a interface (e usa a camera
 * frontal no selfie), espera alguns quadros, captura o framebuffer do jogo, reduz para 60x108 e envia ao servidor.
 */
@EventBusSubscriber(modid = NeoComputers.MOD_ID, value = Dist.CLIENT)
public final class ClientCamera {
    private static final int WAIT_FRAMES = 4;
    private static int frames = -1;
    private static boolean prevHideGui;
    private static CameraType prevCamera;

    public static void begin(boolean selfie) {
        Minecraft mc = Minecraft.getInstance();
        if (frames >= 0 || mc.level == null) return;
        mc.setScreen(null);
        prevHideGui = mc.options.hideGui;
        prevCamera = mc.options.getCameraType();
        mc.options.hideGui = true;
        if (selfie) mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        frames = WAIT_FRAMES;
    }

    @SubscribeEvent
    public static void frame(RenderFrameEvent.Post e) {
        if (frames < 0) return;
        if (--frames > 0) return;
        frames = -1;
        Minecraft mc = Minecraft.getInstance();
        try {
            byte[] z = capture(mc);
            if (z != null) PacketDistributor.sendToServer(new PhotoPayload(z));
            else if (mc.player != null) mc.player.displayClientMessage(Component.literal("Nao foi possivel tirar a foto."), true);
        } catch (Exception ex) {
            NeoComputers.LOGGER.warn("Falha ao capturar foto do celular", ex);
        } finally {
            mc.options.hideGui = prevHideGui;
            if (prevCamera != null) mc.options.setCameraType(prevCamera);
            mc.setScreen(new PhoneScreen());
        }
    }

    private static byte[] capture(Minecraft mc) {
        try (NativeImage img = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            int w = img.getWidth(), h = img.getHeight();
            // recorte central na proporcao 60:108 (retrato)
            int ch = h, cw = ch * PhotoPayload.W / PhotoPayload.H;
            if (cw > w) { cw = w; ch = cw * PhotoPayload.H / PhotoPayload.W; }
            int x0 = (w - cw) / 2, y0 = (h - ch) / 2;
            int[] mask = {0xF8, 0xE0, 0xC0};
            for (int m : mask) {
                byte[] rgb = new byte[PhotoPayload.W * PhotoPayload.H * 3];
                int o = 0;
                for (int ty = 0; ty < PhotoPayload.H; ty++) {
                    int sy0 = y0 + ty * ch / PhotoPayload.H, sy1 = Math.max(sy0 + 1, y0 + (ty + 1) * ch / PhotoPayload.H);
                    for (int tx = 0; tx < PhotoPayload.W; tx++) {
                        int sx0 = x0 + tx * cw / PhotoPayload.W, sx1 = Math.max(sx0 + 1, x0 + (tx + 1) * cw / PhotoPayload.W);
                        int stepY = Math.max(1, (sy1 - sy0) / 3), stepX = Math.max(1, (sx1 - sx0) / 3);
                        long r = 0, g = 0, b = 0;
                        int n = 0;
                        for (int sy = sy0; sy < sy1; sy += stepY) {
                            for (int sx = sx0; sx < sx1; sx += stepX) {
                                int c = img.getPixelRGBA(Math.min(w - 1, sx), Math.min(h - 1, sy));   // ABGR
                                r += c & 0xFF; g += (c >> 8) & 0xFF; b += (c >> 16) & 0xFF;
                                n++;
                            }
                        }
                        rgb[o++] = (byte) ((int) (r / n) & m);
                        rgb[o++] = (byte) ((int) (g / n) & m);
                        rgb[o++] = (byte) ((int) (b / n) & m);
                    }
                }
                byte[] z = deflate(rgb);
                if (z.length <= PhotoPayload.MAX_BYTES) return z;
            }
            return null;
        }
    }

    private static byte[] deflate(byte[] raw) {
        Deflater d = new Deflater(Deflater.BEST_COMPRESSION);
        d.setInput(raw);
        d.finish();
        ByteArrayOutputStream out = new ByteArrayOutputStream(raw.length / 3);
        byte[] buf = new byte[8192];
        while (!d.finished()) out.write(buf, 0, d.deflate(buf));
        d.end();
        return out.toByteArray();
    }

    private ClientCamera() {}
}
