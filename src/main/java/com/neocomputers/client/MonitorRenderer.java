package com.neocomputers.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.neocomputers.core.block.MonitorBlock;
import com.neocomputers.core.blockentity.ComputerCaseBlockEntity;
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
        FrameTextures.Frame frame = null;
        for (Direction d : Direction.values()) {
            BlockPos p = be.getBlockPos().relative(d);
            if (level.getBlockEntity(p) instanceof ComputerCaseBlockEntity) {
                frame = FrameTextures.get(p);
                if (frame != null) break;
            }
        }
        if (frame == null) return;

        Direction facing = be.getBlockState().getValue(MonitorBlock.FACING);
        ps.pushPose();
        ps.translate(0.5, 0.5, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(180f - facing.toYRot())); // frente = norte
        Matrix4f m = ps.last().pose();
        VertexConsumer vc = buf.getBuffer(RenderType.text(frame.id));
        float a = 0.375f, z = -0.5015f;
        int full = LightTexture.FULL_BRIGHT;
        vc.addVertex(m, a, -a, z).setColor(255, 255, 255, 255).setUv(0f, 1f).setLight(full);
        vc.addVertex(m, -a, -a, z).setColor(255, 255, 255, 255).setUv(1f, 1f).setLight(full);
        vc.addVertex(m, -a, a, z).setColor(255, 255, 255, 255).setUv(1f, 0f).setLight(full);
        vc.addVertex(m, a, a, z).setColor(255, 255, 255, 255).setUv(0f, 0f).setLight(full);
        ps.popPose();
    }
}
