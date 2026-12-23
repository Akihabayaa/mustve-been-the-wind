package com.example.dynamicwind;

import java.lang.ref.WeakReference;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractBannerBlock;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;

import static com.example.dynamicwind.WindRule.*;
import static net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING;

/** A local horizontal exposure stencil. Only geometry is cached, never wind or settings. */
final class StructureWind {
    private StructureWind() {}

    private static final int OUTSIDE = 10, INSIDE = 28;
    private static final ThreadLocal<Cache> CACHE = ThreadLocal.withInitial(Cache::new);

    static Wind apply(Level level, BlockPos pos, Wind wind, long tick, boolean sky, int disabledMask) {
        if ((disabledMask & STRUCTURE_MASK) == STRUCTURE_MASK || wind == Wind.CALM)
            return sky ? wind : Wind.CALM;
        if (!sky && !OPENINGS.enabled(disabledMask) && !TUNNELS.enabled(disabledMask))
            return Wind.CALM;
        Profile profile = CACHE.get().sample(level, pos, tick, sky);
        return sky ? outside(wind, profile, pos.getX(), pos.getZ(), tick, disabledMask)
                   : inside(wind, profile, disabledMask);
    }

    // Positive distances are walls, negative distances are daylight portals, zero is
    // clear to the search limit or unknown. Never infer a portal from an unloaded chunk.
    record Profile(int east, int south, int west, int north, int se, int sw, int nw, int ne) {}

    private static final class Cache {
        private record Entry(long key, long generation, boolean sky, Profile profile) {}
        private final Entry[] entries = new Entry[8192];
        private WeakReference<Level> world = new WeakReference<>(null);
        private final BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();

        Profile sample(Level level, BlockPos pos, long tick, boolean sky) {
            if (world.get() != level) {
                java.util.Arrays.fill(entries, null);
                world = new WeakReference<>(level);
            }
            long key = pos.asLong();
            long hash = (key ^ (key >>> 32)) * 0x9E3779B97F4A7C15L;
            int slot = (int) (hash >>> 51);
            // Stagger the four-tick expiry across positions, identical on both sides.
            long generation = (tick + ((hash >>> 49) & 3)) >> 2;
            Entry e = entries[slot];
            if (e != null && e.key == key && e.sky == sky && e.generation == generation) return e.profile;
            Profile p = scan(level, pos, sky, probe);
            entries[slot] = new Entry(key, generation, sky, p);
            return p;
        }
    }

    private static Profile scan(Level level, BlockPos pos, boolean sky, BlockPos.MutableBlockPos probe) {
        var local = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (local == null || blocks(local.getBlockState(pos))) return SEALED;
        boolean upper = !sky && !blocks(local.getBlockState(probe.set(pos.getX(), pos.getY() + 1, pos.getZ())));
        return new Profile(
            ray(level, local, pos, 1, 0, sky, upper, probe), ray(level, local, pos, 0, 1, sky, upper, probe),
            ray(level, local, pos, -1, 0, sky, upper, probe), ray(level, local, pos, 0, -1, sky, upper, probe),
            sky ? ray(level, local, pos, 1, 1, true, false, probe) : 0,
            sky ? ray(level, local, pos, -1, 1, true, false, probe) : 0,
            sky ? ray(level, local, pos, -1, -1, true, false, probe) : 0,
            sky ? ray(level, local, pos, 1, -1, true, false, probe) : 0);
    }

    private static final Profile SEALED = new Profile(1, 1, 1, 1, 1, 1, 1, 1);

    private static int ray(Level level, LevelChunk chunk, BlockPos pos, int dx, int dz, boolean sky,
                           boolean upper, BlockPos.MutableBlockPos probe) {
        int x = pos.getX(), z = pos.getZ(), y = pos.getY();
        int limit = sky ? (dx * dz == 0 ? OUTSIDE : 7) : INSIDE;
        boolean lower = true;
        int wall = 0;
        for (int i = 1; i <= limit; i++) {
            int beforeX = x, beforeZ = z;
            x += dx;
            z += dz;
            if ((beforeX >> 4) != (x >> 4) || (beforeZ >> 4) != (z >> 4))
                chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
            if (chunk == null) break;
            if (lower && blocks(chunk.getBlockState(probe.set(x, y, z)))) {
                wall = i;
                lower = false;
            }
            // Trace an independent head-height path for windows with a sill.
            if (upper && blocks(chunk.getBlockState(probe.set(x, y + 1, z)))) upper = false;
            if (!lower && !upper) break;
            if (!sky && chunk.hasPrimedHeightmap(MOTION_BLOCKING)
                    && chunk.getHeight(MOTION_BLOCKING, x & 15, z & 15) < y + (upper ? 1 : 0))
                return -i;
        }
        return wall;
    }

    private static boolean blocks(BlockState state) {
        if (state.isAir()) return false;
        if (state.hasProperty(BlockStateProperties.OPEN)) return !state.getValue(BlockStateProperties.OPEN);
        if (state.getBlock() instanceof SignBlock || state.getBlock() instanceof AbstractBannerBlock) return false;
        if (state.getBlock() instanceof IronBarsBlock) return true; // Includes glass panes.
        return state.isSolid() || !state.getFluidState().isEmpty();
    }

    static Wind inside(Wind wind, Profile p, int mask) {
        boolean alongX = TUNNELS.enabled(mask) && tunnel(p.east, p.west, p.north, p.south);
        boolean alongZ = TUNNELS.enabled(mask) && tunnel(p.north, p.south, p.east, p.west);
        if (alongX || alongZ) return new Wind(alongX ? wind.x() * 1.14 : 0, alongZ ? wind.z() * 1.14 : 0, 0, 0);
        if (!OPENINGS.enabled(mask)) return Wind.CALM;
        double x = inlet(wind.x() > 0 ? p.west : p.east);
        double z = inlet(wind.z() > 0 ? p.north : p.south);
        if (x + z == 0) return Wind.CALM;
        // A cross-draft transmits more momentum than a single inlet.
        if (p.east < 0 && p.west < 0) x *= 1.35;
        if (p.north < 0 && p.south < 0) z *= 1.35;
        return new Wind(wind.x() * x, wind.z() * z, 0, 0);
    }

    private static boolean tunnel(int a, int b, int left, int right) {
        return a < 0 && b < 0 && narrow(left, right) > 0 && -a - b >= Math.max(12, 3 * (left + right - 1));
    }

    private static double inlet(int distance) {
        return distance < 0 ? 0.72 / (1 - 0.17 * distance) : 0;
    }

    static Wind outside(Wind wind, Profile p, int x, int z, long tick, int mask) {
        if (p == SEALED) return Wind.CALM;
        if ((p.east | p.south | p.west | p.north | p.se | p.sw | p.nw | p.ne) == 0) return wind;
        double vx = wind.x(), vz = wind.z();
        double ax = Math.abs(vx), az = Math.abs(vz);
        // Interpolate the upwind shadow between two neighboring rays as the wind turns.
        int acrossX = vx > 0 ? p.west : p.east;
        int acrossZ = vz > 0 ? p.north : p.south;
        int diagonal = vx > 0 ? (vz > 0 ? p.nw : p.sw) : (vz > 0 ? p.ne : p.se);
        double mix = Math.min(ax, az) / Math.max(1e-10, Math.max(ax, az));
        double wake = (1 - mix) * shadow(ax >= az ? acrossX : acrossZ) + mix * shadow(diagonal * Math.sqrt(2));
        double scale = SHELTER.enabled(mask) ? 1 - 0.78 * wake : 1;
        if (COURTYARDS.enabled(mask) && p.east > 0 && p.south > 0 && p.west > 0 && p.north > 0)
            scale *= 0.48;
        if (PASSAGES.enabled(mask)) {
            if (p.east == 0 && p.west == 0) vx *= 1 + 0.36 * narrow(p.north, p.south);
            if (p.north == 0 && p.south == 0) vz *= 1 + 0.36 * narrow(p.east, p.west);
        }
        if (wake > 0 && VORTICES.enabled(mask)) {
            // Curl of a moving sinusoidal stream function. Neighboring cells circulate
            // in opposite directions and the wake limits them to the lee.
            double a = x * 0.83 - tick * 0.105;
            double b = z * 0.83 + tick * 0.071;
            double radius = 0.15 * wake * Math.hypot(vx, vz);
            return new Wind(vx * scale + radius * Math.sin(a) * Math.cos(b),
                vz * scale - radius * Math.cos(a) * Math.sin(b),
                wind.lift() * scale, wind.highway() * scale);
        }
        return new Wind(vx * scale, vz * scale, wind.lift() * scale, wind.highway() * scale);
    }

    private static double shadow(double distance) {
        return distance > 0 ? 1 - distance / (OUTSIDE + 1) : 0;
    }

    private static double narrow(int left, int right) {
        return left > 0 && right > 0 ? Math.max(0, (9 - left - right) / 7.0) : 0;
    }
}
