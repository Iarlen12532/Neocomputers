package com.neocomputers.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.neocomputers.NeoComputers;
import com.neocomputers.datacenter.ServerBlock;
import com.neocomputers.datacenter.ServerBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Desenha as partes animadas do rack: 4 servidores que deslizam para fora quando a porta abre, LEDs que piscam
 * (verde = ativo e refrigerado, laranja = sem refrigeracao total, vermelho = sem energia) e a porta de vidro girando
 * na dobradica. Layout e ideia dos servidores baseados no Create: Datacenter (MIT); veja docs/CREDITOS.md.
 * Coordenadas em pixels (16 = 1 bloco), rack olhando para o NORTE; o PoseStack gira para o facing real.
 */
public class ServerRenderer implements BlockEntityRenderer<ServerBlockEntity> {
    private static final ResourceLocation UNIT = rl("textures/entity/server_unit.png");
    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    private static final ResourceLocation DOOR_OUT = rl("textures/block/server_cabinet_door.png");
    private static final ResourceLocation DOOR_IN = rl("textures/block/server_cabinet_door_inner.png");
    private static final ResourceLocation DOOR_EDGE = rl("textures/block/server_cabinet_door_edge.png");

    private static final int GREEN = 0x4CFF6A, ORANGE = 0xFFB030, RED = 0xFF4040, BLUE = 0x3FA0FF, OFF = 0x23252B;
    private static final int FULL = LightTexture.FULL_BRIGHT;
    private static final float PX = 1f / 16f;

    // geometria dos 4 slots (pixels)
    private static final int SLOTS = 4;
    private static final float X_RIGHT = 1.6f, X_LEFT = 14.4f;   // visto de frente, a esquerda do jogador e o x maior
    private static final float Z_FRONT = 2.5f, Z_BACK = 14.3f, MAX_PULL = 2.3f;
    private static final float SLOT_BASE = 2.2f, SLOT_H = 2.7f, SLOT_STEP = 3.0f;

    public ServerRenderer(BlockEntityRendererProvider.Context ctx) {}

    private static ResourceLocation rl(String p) { return ResourceLocation.fromNamespaceAndPath(NeoComputers.MOD_ID, p); }

    @Override
    public void render(ServerBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        Level level = be.getLevel();
        if (level == null) return;
        BlockState state = be.getBlockState();
        if (!state.hasProperty(ServerBlock.FACING) || !state.hasProperty(ServerBlock.OPEN)) return;
        Direction facing = state.getValue(ServerBlock.FACING);
        boolean open = state.getValue(ServerBlock.OPEN);

        float now = level.getGameTime() + pt;
        float prog = be.doorProgress(now, open);
        float ease = prog * prog * (3f - 2f * prog);
        boolean active = be.isOn(), cooled = be.isCooled(), busy = be.isOn();
        int[] kinds = be.boardKinds();
        int statusColor = !active ? RED : cooled ? GREEN : ORANGE;
        long seed = be.getBlockPos().asLong();

        float[] pull = new float[SLOTS];
        for (int i = 0; i < SLOTS; i++) {
            float q = Mth.clamp(ease * 1.7f - i * 0.18f, 0f, 1f);
            pull[i] = q * q * (3f - 2f * q) * MAX_PULL;
        }

        ps.pushPose();
        ps.translate(0.5, 0.5, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(180f - facing.toYRot()));
        ps.translate(-0.5, -0.5, -0.5);
        PoseStack.Pose pose = ps.last();

        // 1) frentes dos servidores (textura server_unit.png: 40x10 por linha, 4 linhas; a 4a e a "queimada")
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(UNIT));
        for (int i = 0; i < SLOTS; i++) {
            if (kinds.length <= i || kinds[i] == 0) continue;
            float y0 = SLOT_BASE + SLOT_STEP * (SLOTS - 1 - i), y1 = y0 + SLOT_H, zf = Z_FRONT - pull[i];
            int row = kinds[i] == 1 ? 2 : kinds[i] == 2 ? 1 : 0;
            float vy = kinds[i] == 4 ? 70f : row * 10f;                 // 4 = placa de armazenamento (faixa verde)
            float v0 = vy / 128f, v1 = (vy + 10f) / 128f, u1 = 40f / 128f;
            quad(vc, pose, light, 0xFFFFFF, 255, 0, 0, -1,
                    p(X_LEFT, y1, zf, 0f, v0), p(X_RIGHT, y1, zf, u1, v0),
                    p(X_RIGHT, y0, zf, u1, v1), p(X_LEFT, y0, zf, 0f, v1));
        }

        // 2) laterais/topo dos servidores e LEDs (textura branca lisa)
        vc = buf.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        for (int i = 0; i < SLOTS; i++) {
            if (kinds.length <= i || kinds[i] == 0) continue;
            float y0 = SLOT_BASE + SLOT_STEP * (SLOTS - 1 - i), y1 = y0 + SLOT_H, zf = Z_FRONT - pull[i];
            quad(vc, pose, light, 0x464B58, 255, 0, 1, 0,
                    p(X_LEFT, y1, zf, 0, 0), p(X_RIGHT, y1, zf, 1, 0), p(X_RIGHT, y1, Z_BACK, 1, 1), p(X_LEFT, y1, Z_BACK, 0, 1));
            quad(vc, pose, light, 0x2E323C, 255, 1, 0, 0,
                    p(X_LEFT, y1, zf, 0, 0), p(X_LEFT, y1, Z_BACK, 1, 0), p(X_LEFT, y0, Z_BACK, 1, 1), p(X_LEFT, y0, zf, 0, 1));
            quad(vc, pose, light, 0x2E323C, 255, -1, 0, 0,
                    p(X_RIGHT, y1, Z_BACK, 0, 0), p(X_RIGHT, y1, zf, 1, 0), p(X_RIGHT, y0, zf, 1, 1), p(X_RIGHT, y0, Z_BACK, 0, 1));

            float yc = (y0 + y1) * 0.5f, zl = zf - 0.03f;
            led(vc, pose, 13.2f, yc, zl, statusColor, active);
            boolean act = active && (busy ? hash((long) (now / 2f), seed + i) % 3 != 0
                                          : hash((long) (now / 14f), seed + i) % 6 == 0);
            led(vc, pose, 12.2f, yc, zl, BLUE, act);
            if (!cooled && active) {
                led(vc, pose, 11.2f, yc, zl, ORANGE, ((int) (now / 6f) + i & 1) == 0);
            }
        }

        // 3) porta de vidro, gira na dobradica (lado esquerdo de quem olha de frente = x maior)
        float angle = ease * 105f;
        ps.pushPose();
        ps.translate(1.0, 0.0, 0.0);
        ps.mulPose(Axis.YP.rotationDegrees(-angle));
        ps.translate(-1.0, 0.0, 0.0);
        PoseStack.Pose dp = ps.last();
        float th = 1.5f;
        vc = buf.getBuffer(RenderType.entityTranslucent(DOOR_OUT));
        quad(vc, dp, light, 0xFFFFFF, 255, 0, 0, -1,
                p(16, 16, 0, 0, 0), p(0, 16, 0, 1, 0), p(0, 0, 0, 1, 1), p(16, 0, 0, 0, 1));
        vc = buf.getBuffer(RenderType.entityTranslucent(DOOR_IN));
        quad(vc, dp, light, 0xFFFFFF, 255, 0, 0, 1,
                p(0, 16, th, 0, 0), p(16, 16, th, 1, 0), p(16, 0, th, 1, 1), p(0, 0, th, 0, 1));
        vc = buf.getBuffer(RenderType.entityTranslucent(DOOR_EDGE));
        float eu0 = 0.25f, eu1 = 0.3f;
        quad(vc, dp, light, 0xFFFFFF, 255, 1, 0, 0,
                p(16, 16, 0, eu0, 0), p(16, 16, th, eu1, 0), p(16, 0, th, eu1, 1), p(16, 0, 0, eu0, 1));
        quad(vc, dp, light, 0xFFFFFF, 255, -1, 0, 0,
                p(0, 16, th, eu0, 0), p(0, 16, 0, eu1, 0), p(0, 0, 0, eu1, 1), p(0, 0, th, eu0, 1));
        quad(vc, dp, light, 0xFFFFFF, 255, 0, 1, 0,
                p(0, 16, 0, eu0, 0), p(16, 16, 0, eu1, 0), p(16, 16, th, eu1, 1), p(0, 16, th, eu0, 1));
        quad(vc, dp, light, 0xFFFFFF, 255, 0, -1, 0,
                p(0, 0, th, eu0, 0), p(16, 0, th, eu1, 0), p(16, 0, 0, eu1, 1), p(0, 0, 0, eu0, 1));
        ps.popPose();

        ps.popPose();
    }

    /** LED quadrado de 0.5 px; aceso = cor cheia e brilho maximo; apagado = cinza escuro. */
    private static void led(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z, int color, boolean on) {
        float h = 0.25f;
        quad(vc, pose, on ? FULL : 0x500050, on ? color : OFF, 255, 0, 0, -1,
                p(x + h, y + h, z, 0, 0), p(x - h, y + h, z, 1, 0), p(x - h, y - h, z, 1, 1), p(x + h, y - h, z, 0, 1));
    }

    private static int hash(long a, long b) {
        long z = a * 0x9E3779B97F4A7C15L + b;
        z ^= z >>> 29;
        z *= 0xBF58476D1CE4E5B9L;
        z ^= z >>> 32;
        return (int) (z & 0x7fffffffL);
    }

    /** Ponto em pixels -> blocos, com UV. */
    private static float[] p(float x, float y, float z, float u, float v) {
        return new float[] {x * PX, y * PX, z * PX, u, v};
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose pose, int light, int rgb, int alpha,
                             float nx, float ny, float nz, float[]... vs) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        for (float[] v : vs) {
            vc.addVertex(pose, v[0], v[1], v[2]).setColor(r, g, b, alpha).setUv(v[3], v[4])
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        }
    }

    // sem @Override de proposito: a assinatura existe nas versoes recentes do NeoForge, e assim compila em qualquer uma
    public AABB getRenderBoundingBox(ServerBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(1.0);
    }
}
