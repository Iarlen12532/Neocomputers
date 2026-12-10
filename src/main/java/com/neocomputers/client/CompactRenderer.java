package com.neocomputers.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.neocomputers.core.block.CompactComputerBlock;
import com.neocomputers.core.block.LaptopModel;
import com.neocomputers.devices.CompactComputerBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import org.joml.Matrix4f;

/** Mostra o framebuffer na tela do notebook (tampa inclinada). A posicao da tela vem de LaptopModel (gerado do modelo). */
public class CompactRenderer implements BlockEntityRenderer<CompactComputerBlockEntity> {
    public CompactRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(CompactComputerBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        FrameTextures.Frame frame = FrameTextures.get(be.getBlockPos());
        if (frame == null) return;
        LaptopModel m = be.model();
        Direction facing = be.getBlockState().getValue(CompactComputerBlock.FACING);
        ps.pushPose();
        ps.translate(0.5, 0.5, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));          // os modelos olham para o sul
        // dobradica da tampa (igual ao pivo do modelo) e inclinacao da tampa para tras
        ps.translate(0.0, LaptopModel.PIVOT_Y / 16.0 - 0.5, LaptopModel.PIVOT_Z / 16.0 - 0.5);
        ps.mulPose(Axis.XP.rotationDegrees(LaptopModel.LID_ANGLE));
        Matrix4f mat = ps.last().pose();
        VertexConsumer vc = buf.getBuffer(RenderType.text(frame.id));
        float x0 = (m.sx0 - 8f) / 16f, x1 = (m.sx1 - 8f) / 16f;
        float y0 = (m.sy0 - LaptopModel.PIVOT_Y) / 16f, y1 = (m.sy1 - LaptopModel.PIVOT_Y) / 16f;
        float z = (m.sz - LaptopModel.PIVOT_Z) / 16f;
        int full = LightTexture.FULL_BRIGHT;
        vc.addVertex(mat, x0, y0, z).setColor(255, 255, 255, 255).setUv(0f, 1f).setLight(full);
        vc.addVertex(mat, x1, y0, z).setColor(255, 255, 255, 255).setUv(1f, 1f).setLight(full);
        vc.addVertex(mat, x1, y1, z).setColor(255, 255, 255, 255).setUv(1f, 0f).setLight(full);
        vc.addVertex(mat, x0, y1, z).setColor(255, 255, 255, 255).setUv(0f, 0f).setLight(full);
        ps.popPose();
    }
}
