package com.neocomputers.datacenter;

import com.neocomputers.core.NCConfig;
import com.neocomputers.core.blockentity.ComputerCaseBlockEntity;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/**
 * Percorre a rede de data centers (flood fill por blocos GridConductor) e calcula o bonus
 * de desempenho. Rode so na thread do servidor.
 */
public final class GridScanner {
    public record Result(int dataCenters, int activeCenters, int cooledCenters, int coolers, int computers,
                         double budgetBonus, int ramBonusKb, int threads) {
        public static final Result NONE = new Result(0, 0, 0, 0, 0, 0.0, 0, 1);
    }

    public static Result scan(ServerLevel level, Collection<BlockPos> starts) {
        Set<BlockPos> seen = new HashSet<>();
        Set<BlockPos> computers = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        for (BlockPos s : starts) {
            if (level.hasChunkAt(s) && level.getBlockState(s).getBlock() instanceof GridConductor && seen.add(s)) queue.add(s);
        }
        if (queue.isEmpty()) return Result.NONE;

        int max = NCConfig.DC_MAX_BLOCKS.get();
        int centers = 0, active = 0, coolers = 0;
        while (!queue.isEmpty() && seen.size() <= max) {
            BlockPos p = queue.poll();
            Object block = level.getBlockState(p).getBlock();
            if (block instanceof DataCenterBlock) {
                centers++;
                if (level.getBlockEntity(p) instanceof DataCenterBlockEntity be && be.isActive()) active++;
            } else if (block instanceof CoolerBlock) {
                coolers++;
            }
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (seen.contains(n) || !level.hasChunkAt(n)) continue;
                if (level.getBlockState(n).getBlock() instanceof GridConductor) {
                    seen.add(n);
                    queue.add(n);
                } else if (level.getBlockEntity(n) instanceof ComputerCaseBlockEntity be && be.isPowered()) {
                    computers.add(n);
                }
            }
        }

        int cooledCap = NCConfig.DC_COOLER_CAPACITY.get() * coolers;
        int cooled = NCConfig.DC_REQUIRE_COOLING.get() ? Math.min(active, cooledCap) : active;
        double effective = cooled + (active - cooled) * NCConfig.DC_UNCOOLED_FACTOR.get();
        double total = effective * (1.0 + NCConfig.DC_SYNERGY.get() * Math.max(0.0, effective - 1.0));
        double share = NCConfig.DC_SHARE.get() ? 1.0 / Math.max(1, computers.size()) : 1.0;

        double budget = total * NCConfig.DC_BUDGET_PER_NODE.get() * share;
        int ram = (int) Math.min((double) NCConfig.DC_RAM_CAP_KB.get(), total * NCConfig.DC_RAM_PER_NODE_KB.get() * share);
        int threads = 1 + (int) Math.floor(total * NCConfig.DC_THREADS_PER_NODE.get());
        return new Result(centers, active, cooled, coolers, computers.size(), budget, ram, threads);
    }

    private GridScanner() {}
}
