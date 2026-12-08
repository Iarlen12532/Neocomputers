package com.neocomputers.phone;

import com.neocomputers.core.NCConfig;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Antenas de celular (alcance por altura) e roteadores Wi-Fi ativos, por dimensao. So thread do servidor/VM leem. */
public final class SignalRegistry {
    private static final Map<ResourceKey<Level>, Map<BlockPos, Integer>> ANTENNAS = new ConcurrentHashMap<>();
    private static final Map<ResourceKey<Level>, Map<BlockPos, Integer>> ROUTERS = new ConcurrentHashMap<>();

    /** range <= 0 remove. */
    public static void setAntenna(Level level, BlockPos pos, int range) { put(ANTENNAS, level, pos, range); }

    public static void setRouter(Level level, BlockPos pos, int range) { put(ROUTERS, level, pos, range); }

    private static void put(Map<ResourceKey<Level>, Map<BlockPos, Integer>> m, Level level, BlockPos pos, int range) {
        Map<BlockPos, Integer> d = m.computeIfAbsent(level.dimension(), k -> new ConcurrentHashMap<>());
        if (range > 0) d.put(pos.immutable(), range); else d.remove(pos);
    }

    /** Barras de sinal de celular 0..4 (0 = sem sinal). */
    public static int cell(ServerLevel level, Vec3 at) { return best(ANTENNAS, level, at, 4, false); }

    /** Barras de Wi-Fi 0..3. */
    public static int wifi(ServerLevel level, Vec3 at) { return best(ROUTERS, level, at, 3, true); }

    private static int best(Map<ResourceKey<Level>, Map<BlockPos, Integer>> m, ServerLevel level, Vec3 at, int bars, boolean wifi) {
        Map<BlockPos, Integer> d = m.get(level.dimension());
        if (d == null) return 0;
        int best = 0;
        for (Map.Entry<BlockPos, Integer> e : d.entrySet()) {
            BlockPos p = e.getKey();
            double dist = Math.sqrt(at.distanceToSqr(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5));
            int range = e.getValue();
            if (dist >= range) continue;
            int b = Math.max(1, (int) Math.ceil(bars * (1.0 - dist / range)));
            best = Math.max(best, b);
        }
        return best;
    }

    /** Alcance de uma antena em (pos): 0 se nao esta alta o bastante ou nao ve o ceu. */
    public static int antennaRange(Level level, BlockPos pos) {
        int minY = NCConfig.ANTENNA_MIN_Y.get();
        if (pos.getY() < minY || !level.canSeeSky(pos.above())) return 0;
        double r = NCConfig.ANTENNA_BASE_RANGE.get() + (pos.getY() - minY) * NCConfig.ANTENNA_RANGE_PER_BLOCK.get();
        return (int) Math.min(NCConfig.ANTENNA_MAX_RANGE.get(), r);
    }

    private SignalRegistry() {}
}
