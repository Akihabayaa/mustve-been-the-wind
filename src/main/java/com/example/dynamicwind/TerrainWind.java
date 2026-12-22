package com.example.dynamicwind;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import static net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING;

/** Wind-relative terrain profiles. All probes are read-only and use already loaded chunks. */
public final class TerrainWind {
    private TerrainWind() {}

    public static Wind apply(Level level, BlockPos pos, Wind input, double heating) {
        int x = pos.getX(), z = pos.getZ();
        var local = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
        if (local == null || !local.hasPrimedHeightmap(MOTION_BLOCKING)) return input;
        int ground = local.getHeight(MOTION_BLOCKING, x & 15, z & 15);
        if (pos.getY() - ground > 96) return input;
        double speed = Math.hypot(input.x(), input.z());
        double dx = speed > 0 ? input.x() / speed : 1;
        double dz = speed > 0 ? input.z() / speed : 0;
        double[] relief = new double[4];
        double leaves = 0, seaEast = 0, seaSouth = 0;
        BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 4; i++) {
            // Ahead, behind, right and left. The short probe catches trees and walls;
            // the long probe catches larger slopes, water and valley sides.
            double ax = switch (i) { case 0 -> dx; case 1 -> -dx; case 2 -> -dz; default -> dz; };
            double az = switch (i) { case 0 -> dz; case 1 -> -dz; case 2 -> dx; default -> -dx; };
            for (int radius : RADII) {
                int px = x + (int) Math.round(ax * radius);
                int pz = z + (int) Math.round(az * radius);
                var chunk = level.getChunkSource().getChunkNow(px >> 4, pz >> 4);
                if (chunk == null || !chunk.hasPrimedHeightmap(MOTION_BLOCKING)) continue;
                int top = chunk.getHeight(MOTION_BLOCKING, px & 15, pz & 15);
                double weight = radius == 4 ? 0.6 : 0.4;
                relief[i] += weight * Math.clamp(top - ground, -40, 40);
                if (top < level.getMinY()) continue;
                var state = chunk.getBlockState(probe.set(px, top, pz));
                if (state.is(BlockTags.LEAVES)) leaves += weight / 4;
                if (state.getFluidState().is(FluidTags.WATER) && Math.abs(top + 1 - level.getSeaLevel()) <= 2) {
                    seaEast += weight * ax;
                    seaSouth += weight * az;
                }
            }
        }
        return adjust(input, heating, Math.max(0, pos.getY() - ground - 1),
            relief[0], relief[1], relief[2], relief[3], leaves, seaEast, seaSouth);
    }

    private static final int[] RADII = {4, 20};

    // Relief is measured in blocks above local ground. Positive sea components point toward water.
    static Wind adjust(Wind input, double heating, double clearance, double ahead, double behind,
                       double right, double left, double canopy, double seaEast, double seaSouth) {
        double near = unit(1 - clearance / 36);
        double slope = unit(1 - clearance / 68);
        double front = unit(ahead / 9) * slope;
        double lee = unit(behind / 8) * slope;
        double channel = unit(Math.min(right, left) / 7) * slope;
        double ridge = unit(-Math.max(ahead, behind) / 8) * slope;
        double drag = near * (0.08 + 0.34 * canopy) + 0.55 * lee + 0.24 * front;
        double speedup = 1 + 0.43 * channel + 0.38 * ridge;
        double scale = speedup * Math.max(0.18, 1 - drag);
        // Turn toward the lower flank, particularly at the foot of a rising slope.
        double turn = Math.clamp((left - right) / 11, -1, 1) * (0.28 + 0.54 * front) * slope;
        double c = Math.cos(turn), s = Math.sin(turn);
        // Onshore during daytime, offshore at night. Opposite probes cancel over open water.
        double breeze = -0.36 * heating * unit(1 - clearance / 95) / Math.max(1, Math.hypot(seaEast, seaSouth));
        double x = (input.x() * c - input.z() * s) * scale + breeze * seaEast;
        double z = (input.x() * s + input.z() * c) * scale + breeze * seaSouth;
        double vertical = input.lift() + (0.036 * front - 0.01 * lee) * unit(input.speed() / 10);
        return new Wind(x, z, Math.clamp(vertical, -0.01, 0.048), input.highway());
    }

    private static double unit(double value) {
        return Math.clamp(value, 0, 1);
    }
}
