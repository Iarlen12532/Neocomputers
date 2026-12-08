package com.neocomputers.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.neocomputers.core.block.CompactComputerBlock;
import com.neocomputers.devices.CompactComputerBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import org.joml.Matrix4f;

/** Mostra o framebuffer na tela do notebook gamer (tampa inclinada). */
public class CompactRenderer implements BlockEntityRenderer<CompactComputerBlockEntity> {
    public CompactRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(CompactComputerBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        FrameTextures.Frame frame = FrameTextures.get(be.getBlockPos());
        if (frame == null) return;
        Direction facing = be.getBlockState().getValue(CompactComputerBlock.FACING);
        ps.pushPose();
        ps.translate(0.5, 0.5, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(180f - facing.toYRot()));
        // dobradica do notebook (y = 1.4 px, z = 10.6 px) e tampa inclinada 22,5 graus para tras (igual ao modelo)
        ps.translate(0.0, 1.4 / 16.0 - 0.5, 10.6 / 16.0 - 0.5);
        ps.mulPose(Axis.XP.rotationDegrees(22.5f));
        Matrix4f m = ps.last().pose();
        VertexConsumer vc = buf.getBuffer(RenderType.text(frame.id));
        float ax = 6.2f / 16f, y0 = 1.2f / 16f, y1 = y0 + 7.75f / 16f, z = -0.03f / 16f; // tela 16:10 na frente da tampa
        int full = LightTexture.FULL_BRIGHT;
        vc.addVertex(m, ax, y0, z).setColor(255, 255, 255, 255).setUv(0f, 1f).setLight(full);
        vc.addVertex(m, -ax, y0, z).setColor(255, 255, 255, 255).setUv(1f, 1f).setLight(full);
        vc.addVertex(m, -ax, y1, z).setColor(255, 255, 255, 255).setUv(1f, 0f).setLight(full);
        vc.addVertex(m, ax, y1, z).setColor(255, 255, 255, 255).setUv(0f, 0f).setLight(full);
        ps.popPose();
    }
}
