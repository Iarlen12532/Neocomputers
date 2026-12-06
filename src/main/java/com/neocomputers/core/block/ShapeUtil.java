package com.neocomputers.core.block;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Gira caixas (modelo olhando para o norte) conforme a direcao do bloco. */
final class ShapeUtil {
    static VoxelShape build(Direction facing, double[][] boxes) {
        int ang = switch (facing) { case EAST -> 90; case SOUTH -> 180; case WEST -> 270; default -> 0; };
        VoxelShape out = Shapes.empty();
        for (double[] b : boxes) {
            double[] p = rot(ang, b[0], b[2]), q = rot(ang, b[3], b[5]);
            out = Shapes.or(out, Block.box(Math.min(p[0], q[0]), b[1], Math.min(p[1], q[1]),
                    Math.max(p[0], q[0]), b[4], Math.max(p[1], q[1])));
        }
        return out;
    }

    private static double[] rot(int ang, double x, double z) {
        return switch (ang) {
            case 90 -> new double[]{16 - z, x};
            case 180 -> new double[]{16 - x, 16 - z};
            case 270 -> new double[]{z, 16 - x};
            default -> new double[]{x, z};
        };
    }

    private ShapeUtil() {}
}
