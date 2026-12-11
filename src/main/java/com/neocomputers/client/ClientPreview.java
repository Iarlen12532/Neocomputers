package com.neocomputers.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.neocomputers.NeoComputers;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Previa ao vivo da camera do celular. O app Camera (Lua) pinta o visor com a cor-chave 0xFF00FF (transparente no
 * quadro do celular) e pede a previa com phone.preview(x, y, w, h, selfie). Aqui o cliente fotografa o mundo
 * (antes da interface ser desenhada) umas 3 vezes por segundo e o PhoneScreen mostra a imagem por tras do quadro.
 */
@EventBusSubscriber(modid = NeoComputers.MOD_ID, value = Dist.CLIENT)
public final class ClientPreview {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(NeoComputers.MOD_ID, "camera_preview");
    private static final long INTERVAL_MS = 300;

    private static boolean on, selfie, cameraSwapped;
    private static int vx, vy, vw, vh;
    private static CameraType prevCamera;
    private static DynamicTexture tex;
    private static int tw, th;
    private static long last;

    public static void set(boolean enabled, int x, int y, int w, int h, boolean front) {
        Minecraft mc = Minecraft.getInstance();
        if (!enabled || w <= 0 || h <= 0 || !(mc.screen instanceof PhoneScreen)) { stop(); return; }
        on = true; vx = x; vy = y; vw = w; vh = h;
        if (front != selfie || (front && !cameraSwapped)) {
            selfie = front;
            restoreCamera();
            if (front) {
                prevCamera = mc.options.getCameraType();
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                cameraSwapped = true;
            }
        }
    }

    /** Desliga a previa (tela do celular fechada ou app trocado) e devolve a camera do jogador. */
    public static void stop() {
        on = false;
        selfie = false;
        restoreCamera();
    }

    private static void restoreCamera() {
        if (cameraSwapped) {
            Minecraft.getInstance().options.setCameraType(prevCamera == null ? CameraType.FIRST_PERSON : prevCamera);
            cameraSwapped = false;
        }
    }

    public static boolean active() { return on && tex != null; }
    public static int x() { return vx; }
    public static int y() { return vy; }
    public static int w() { return vw; }
    public static int h() { return vh; }
    public static ResourceLocation id() { return ID; }
    public static int texW() { return tw; }
    public static int texH() { return th; }

    @SubscribeEvent
    public static void level(RenderLevelStageEvent e) {
        if (!on || e.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER) return;
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.screen instanceof PhoneScreen)) return;
        long now = System.currentTimeMillis();
        if (now - last < INTERVAL_MS) return;
        last = now;
        try (NativeImage img = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            int ow = Math.max(8, vw / 2), oh = Math.max(8, vh / 2);
            if (tex == null || tw != ow || th != oh) {
                if (tex != null) tex.close();
                tex = new DynamicTexture(ow, oh, false);
                mc.getTextureManager().register(ID, tex);
                tex.bind();
                tex.setFilter(false, false);
                tw = ow; th = oh;
            }
            byte[] rgb = ClientCamera.sample(img, ow, oh, 0xFF);
            NativeImage px = tex.getPixels();
            if (px == null) return;
            int i = 0;
            for (int y = 0; y < oh; y++) {
                for (int x = 0; x < ow; x++) {
                    int r = rgb[i++] & 0xFF, g = rgb[i++] & 0xFF, b = rgb[i++] & 0xFF;
                    px.setPixelRGBA(x, y, 0xFF000000 | (b << 16) | (g << 8) | r);
                }
            }
            tex.upload();
        } catch (Exception ex) {
            on = false;
            NeoComputers.LOGGER.warn("Previa da camera desligada: {}", ex.toString());
        }
    }

    private ClientPreview() {}
}
