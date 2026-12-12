package com.neocomputers.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.neocomputers.core.block.MonitorBlock;
import com.neocomputers.core.blockentity.MonitorBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;

/** Desenha o framebuffer do gabinete vizinho na face da frente do monitor. */
public class MonitorRenderer implements BlockEntityRenderer<MonitorBlockEntity> {
    public MonitorRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(MonitorBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        Level level = be.getLevel();
        if (level == null) return;
        MonitorGroup grp = MonitorGroup.of(level, be.getBlockPos());
        BlockPos casePos = grp.findCase(level);
        FrameTextures.Frame frame = casePos == null ? null : FrameTextures.get(casePos);
        if (frame == null) return;

        Direction facing = be.getBlockState().getValue(MonitorBlock.FACING);
        ps.pushPose();
        ps.translate(0.5, 0.5, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(180f - facing.toYRot())); // frente = norte
        Matrix4f m = ps.last().pose();
        VertexConsumer vc = buf.getBuffer(RenderType.text(frame.id));
        float z = -0.5015f;
        int full = LightTexture.FULL_BRIGHT;
        // area da tela deste bloco: nas bordas de dentro do grupo a moldura some, para a imagem continuar no bloco vizinho
        float l = grp.hasLeft() ? -0.5f : -0.375f, r = grp.hasRight() ? 0.5f : 0.375f;
        float b = grp.hasDown() ? -0.5f : -0.375f, t = grp.hasUp() ? 0.5f : 0.375f;
        float tw = grp.w() - 0.25f, th = grp.h() - 0.25f;
        float u0 = (grp.i() + 0.5f + l - 0.125f) / tw, u1 = (grp.i() + 0.5f + r - 0.125f) / tw;
        float vBot = (grp.h() - (grp.j() + 0.5f + b) - 0.125f) / th, vTop = (grp.h() - (grp.j() + 0.5f + t) - 0.125f) / th;
        vc.addVertex(m, -l, b, z).setColor(255, 255, 255, 255).setUv(u0, vBot).setLight(full);
        vc.addVertex(m, -r, b, z).setColor(255, 255, 255, 255).setUv(u1, vBot).setLight(full);
        vc.addVertex(m, -r, t, z).setColor(255, 255, 255, 255).setUv(u1, vTop).setLight(full);
        vc.addVertex(m, -l, t, z).setColor(255, 255, 255, 255).setUv(u0, vTop).setLight(full);
        ps.popPose();
    }
}
