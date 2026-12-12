package com.neocomputers.client;

import com.neocomputers.core.block.MonitorBlock;
import com.neocomputers.core.blockentity.ComputerCaseBlockEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Monitores lado a lado (mesma direcao, no mesmo plano, formando um retangulo completo) viram uma tela so:
 * 2 juntos = tela maior, 2x2 = ainda maior etc. i/j = posicao deste monitor no grupo (esquerda->direita, baixo->cima).
 */
public record MonitorGroup(int i, int j, int w, int h, List<BlockPos> cells) {
    private static final int MAX_CELLS = 36;

    public boolean hasLeft() { return i > 0; }
    public boolean hasRight() { return i < w - 1; }
    public boolean hasDown() { return j > 0; }
    public boolean hasUp() { return j < h - 1; }

    private static MonitorGroup single(BlockPos pos) { return new MonitorGroup(0, 0, 1, 1, List.of(pos)); }

    public static MonitorGroup of(Level level, BlockPos pos) {
        BlockState st = level.getBlockState(pos);
        if (!(st.getBlock() instanceof MonitorBlock)) return single(pos);
        Direction f = st.getValue(MonitorBlock.FACING);
        Direction right = f.getCounterClockWise();           // direita de quem olha para a tela
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        List<BlockPos> cells = new ArrayList<>();
        seen.add(pos); todo.add(pos);
        while (!todo.isEmpty() && cells.size() <= MAX_CELLS) {
            BlockPos p = todo.poll();
            cells.add(p);
            for (Direction d : new Direction[] {right, right.getOpposite(), Direction.UP, Direction.DOWN}) {
                BlockPos n = p.relative(d);
                if (seen.contains(n)) continue;
                BlockState ns = level.getBlockState(n);
                if (ns.getBlock() instanceof MonitorBlock && ns.getValue(MonitorBlock.FACING) == f) {
                    seen.add(n); todo.add(n);
                }
            }
        }
        if (cells.size() > MAX_CELLS) return single(pos);
        int minR = 0, maxR = 0, minU = 0, maxU = 0;
        for (BlockPos p : cells) {
            int r = (p.getX() - pos.getX()) * right.getStepX() + (p.getZ() - pos.getZ()) * right.getStepZ();
            int u = p.getY() - pos.getY();
            minR = Math.min(minR, r); maxR = Math.max(maxR, r);
            minU = Math.min(minU, u); maxU = Math.max(maxU, u);
        }
        int w = maxR - minR + 1, h = maxU - minU + 1;
        if (cells.size() != w * h) return single(pos);        // so retangulos completos
        return new MonitorGroup(-minR, -minU, w, h, cells);
    }

    /** Posicao do gabinete encostado em qualquer monitor do grupo, ou null. */
    public BlockPos findCase(Level level) {
        for (BlockPos c : cells) {
            for (Direction d : Direction.values()) {
                BlockPos p = c.relative(d);
                if (level.getBlockEntity(p) instanceof ComputerCaseBlockEntity) return p;
            }
        }
        return null;
    }
}
