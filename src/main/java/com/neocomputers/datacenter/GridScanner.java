package com.neocomputers.datacenter;

import com.neocomputers.core.NCConfig;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/**
 * Percorre a rede fisica de um servidor (flood fill por blocos GridConductor: servidor, refrigerador e cabo)
 * e calcula refrigeracao e cluster. Rode so na thread do servidor.
 */
public final class GridScanner {
    /**
     * @param servers          servidores na rede (todos precisam de refrigeracao)
     * @param coolers          refrigeradores na rede
     * @param cooling          fator de desempenho por refrigeracao (1.0 = tudo refrigerado)
     * @param linked           servidores com placa de enlace (formam o cluster)
     * @param poweredLinked    desses, quantos estao ligados
     * @param clusterBudget    soma do desempenho (multiplicador de instrucoes) dos servidores do cluster
     * @param clusterRamKb     soma da RAM do cluster
     * @param clusterBoards    soma das placas de computacao do cluster (para as threads)
     */
    public record Result(int servers, int coolers, double cooling, int linked, int poweredLinked,
                         double clusterBudget, int clusterRamKb, int clusterBoards) {
        public boolean cooled() { return cooling >= 0.999; }
    }

    public static Result scan(ServerLevel level, BlockPos origin) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(origin);
        queue.add(origin);
        int max = NCConfig.DC_MAX_BLOCKS.get();
        int servers = 0, coolers = 0, linked = 0, poweredLinked = 0, boards = 0, ram = 0;
        double budget = 0;
        while (!queue.isEmpty() && seen.size() <= max) {
            BlockPos p = queue.poll();
            Object block = level.getBlockState(p).getBlock();
            if (block instanceof ServerBlock) {
                servers++;
                if (level.getBlockEntity(p) instanceof ServerBlockEntity be && be.hasLink()) {
                    linked++;
                    if (be.isPowered()) poweredLinked++;
                    budget += be.ownBudget();
                    ram += be.ownRamKb();
                    boards += be.ownBoards();
                }
            } else if (block instanceof CoolerBlock) {
                coolers++;
            }
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (seen.contains(n) || !level.hasChunkAt(n)) continue;
                if (level.getBlockState(n).getBlock() instanceof GridConductor) {
                    seen.add(n);
                    queue.add(n);
                }
            }
        }
        double cooling = 1.0;
        if (NCConfig.DC_REQUIRE_COOLING.get() && servers > 0) {
            double frac = Math.min(1.0, (double) coolers * NCConfig.DC_COOLER_CAPACITY.get() / servers);
            cooling = frac + (1.0 - frac) * NCConfig.DC_UNCOOLED_FACTOR.get();
        }
        return new Result(servers, coolers, cooling, linked, poweredLinked, budget, ram, boards);
    }

    private GridScanner() {}
}
