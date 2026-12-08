package com.neocomputers.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.neocomputers.NeoComputers;
import com.neocomputers.datacenter.CoolerBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/** Ventoinhas giratorias nas quatro laterais do refrigerador. */
public class CoolerRenderer implements BlockEntityRenderer<CoolerBlockEntity> {
    private static final ResourceLocation FAN =
            ResourceLocation.fromNamespaceAndPath(NeoComputers.MOD_ID, "textures/entity/cooler_fan.png");

    public CoolerRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(CoolerBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        Level level = be.getLevel();
        if (level == null) return;
        float spin = ((level.getGameTime() + pt) * 26f) % 360f;
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(FAN));
        float h = 5.6f / 16f;
        for (int side = 0; side < 4; side++) {
            ps.pushPose();
            ps.translate(0.5, 0.5, 0.5);
            ps.mulPose(Axis.YP.rotationDegrees(90f * side));
            ps.translate(0.0, 0.0, -0.5 - 0.004);
            ps.mulPose(Axis.ZP.rotationDegrees(side % 2 == 0 ? spin : -spin));
            PoseStack.Pose pose = ps.last();
            v(vc, pose, light, -h, h, 0f, 1f);
            v(vc, pose, light, h, h, 1f, 1f);
            v(vc, pose, light, h, -h, 1f, 0f);
            v(vc, pose, light, -h, -h, 0f, 0f);
            ps.popPose();
        }
    }

    private static void v(VertexConsumer vc, PoseStack.Pose pose, int light, float x, float y, float u, float vv) {
        vc.addVertex(pose, x, y, 0f).setColor(255, 255, 255, 255).setUv(u, 1f - vv)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0f, 0f, -1f);
    }
}
