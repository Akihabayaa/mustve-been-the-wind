package com.example.dynamicwind.client;

import com.example.dynamicwind.Wind;
import com.example.dynamicwind.WindField;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

public final class WindParticles {
    private static final RandomSource RANDOM = RandomSource.create();
    private static Vortex vortex;
    private static int cursor, petalDelay, swirlDelay;

    private WindParticles() {}

    // Nearby leaves share one wind sample per 8-block cell, refreshed every half second.
    private static final long[] cells = new long[64];
    private static final Wind[] winds = new Wind[64];
    private static long epoch = Long.MIN_VALUE;

    public static double leafInfluence() {
        return WindSettings.INSTANCE.leafInfluence / 100.0;
    }

    public static Wind leafWind(ClientLevel level, double x, double y, double z) {
        var player = Minecraft.getInstance().player;
        if (level.dimension() != Level.OVERWORLD || player == null || player.distanceToSqr(x,y,z) > 4096) {
            return Wind.CALM;
        }
        long time = level.getGameTime() / 10;
        if (time != epoch) {
            java.util.Arrays.fill(winds, null);
            epoch = time;
        }
        long key = BlockPos.asLong((int) Math.floor(x) >> 3, (int) Math.floor(y) >> 3,
            (int) Math.floor(z) >> 3);
        int slot = (int) (key ^ (key >>> 12) ^ (key >>> 38)) & 63;
        if (winds[slot] == null || cells[slot] != key) {
            cells[slot] = key;
            winds[slot] = WindField.forecast(level, BlockPos.containing(x, y, z), 0);
        }
        return winds[slot];
    }

    private static Wind outdoors(ClientLevel level, BlockPos pos) {
        // Leaves filter skylight. Permit a breeze just below the canopy.
        if (level.getBrightness(LightLayer.SKY, pos) < 9) return Wind.CALM;
        return WindField.forecast(level, pos, 0);
    }

    static void tick(Minecraft client) {
        var level = client.level;
        var player = client.player;
        if (level == null || player == null || level.dimension() != Level.OVERWORLD) {
            vortex = null;
            petalDelay = swirlDelay = 0;
            epoch = Long.MIN_VALUE;
            return;
        }
        ParticleStatus setting = client.options.particles().get();
        if (client.isPaused() || setting == ParticleStatus.MINIMAL) return;
        if (vortex != null && !vortex.tick(level)) vortex = null;
        if (petalDelay > 0) petalDelay--;
        WindSettings settings = WindSettings.INSTANCE;
        if (swirlDelay > 0) swirlDelay--;
        if ((petalDelay > 0 && swirlDelay > 0) || player.isFallFlying()) return;
        boolean reduced = setting == ParticleStatus.DECREASED;
        BlockPos origin = player.blockPosition();
        var pos = new BlockPos.MutableBlockPos();
        // Sweep 13x13 over several ticks. The coprime stride avoids sampling one row at a time.
        for (int i = 0; i < (reduced ? 4 : 8); i++) {
            cursor = (cursor + 47) % 169;
            int x = origin.getX() + cursor % 13 - 6, z = origin.getZ() + cursor / 13 - 6;
            var chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
            if (chunk == null) continue;
            int top = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, z & 15);
            var ground = chunk.getBlockState(pos.set(x, top, z));
            boolean canopy = ground.is(BlockTags.LEAVES);
            boolean sand = ground.is(Blocks.SAND) || ground.is(Blocks.RED_SAND);
            int y = top + 1;
            if (canopy) {
                y = origin.getY() + 2;
                while (y >= origin.getY() - 2 && !chunk.getBlockState(pos.set(x, y - 1, z)).isSolidRender()) y--;
                if (y < origin.getY() - 2) continue;
            }
            if (Math.abs(y - origin.getY()) > 3) continue;
            var state = chunk.getBlockState(pos.set(x, y, z));
            boolean pink = state.is(Blocks.PINK_PETALS);
            boolean flower = pink || state.is(Blocks.WILDFLOWERS);
            boolean litter = state.is(Blocks.LEAF_LITTER);
            if (flower && petalDelay == 0 && settings.flowerPetals > 0) {
                Wind wind = outdoors(level, pos);
                if (wind.speed() < 8) continue;
                WindDebris.petal(client, pos, wind, pink);
                int interval = (int) Math.clamp(50 - wind.speed() * 1.65, 10, 38);
                petalDelay = Math.max(5, interval * (reduced ? 200 : 100) / settings.flowerPetals);
            } else if (swirlDelay == 0 && vortex == null && (litter || ((canopy || sand) && state.isAir()))
                    && !level.isRainingAt(pos) && chunk.getBlockState(pos.above()).isAir()) {
                int amount = sand ? settings.sandSwirls : settings.litterSwirls;
                if (amount == 0 || RANDOM.nextInt(litter ? 5 : 36) != 0) continue;
                Wind wind = outdoors(level, pos);
                if (wind.speed() < (sand ? 5 : 3.5) || (sand && !shore(level, pos))) continue;
                vortex = new Vortex(pos, wind, sand);
                WindDebris.spin(client, vortex, reduced, ground.is(Blocks.RED_SAND));
                swirlDelay = vortex.duration + (80 + RANDOM.nextInt(130)) * 100 / amount;
            }
            if (petalDelay > 0 && swirlDelay > 0) return;
        }
    }

    private static boolean shore(ClientLevel level, BlockPos pos) {
        if (level.getBiome(pos).is(BiomeTags.IS_BEACH)) return true;
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            int x = pos.getX() + (int) Math.round(8 * Math.cos(angle));
            int z = pos.getZ() + (int) Math.round(8 * Math.sin(angle));
            var chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
            if (chunk == null) continue;
            int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, z & 15);
            if (Math.abs(y + 1 - pos.getY()) <= 4 &&
                    chunk.getFluidState(new BlockPos(x, y, z)).is(FluidTags.WATER)) return true;
        }
        return false;
    }

    // One shared moving center and a single wind sample per five ticks for the whole column.
    static final class Vortex {
        final boolean sand;
        final int duration;
        Vec3 center;
        Wind wind;
        int age;
        double spin;
        double rise;

        Vortex(BlockPos pos, Wind wind, boolean sand) {
            this.sand = sand;
            this.wind = wind;
            center = Vec3.atBottomCenterOf(pos).add(0, 0.13, 0);
            rise = Math.clamp(wind.lift() / 0.048, 0, 1);
            duration = (sand ? 88 : 108) + (int) (Math.min(40, wind.speed()) * 0.8 + 34 * rise);
        }

        boolean tick(ClientLevel level) {
            if (++age >= duration) return false;
            BlockPos pos = BlockPos.containing(center);
            if (age % 5 == 0) wind = outdoors(level, pos);
            double strength = Math.min(1, wind.speed() / 40);
            rise += (Math.clamp(wind.lift() / 0.048, 0, 1) - rise) * 0.12;
            spin += 0.14 + 0.17 * strength + 0.065 * rise;
            double drift = Math.min(0.18, wind.speed() * 0.0043) * (1 + 0.35 * rise);
            double heading = Math.atan2(wind.z(), wind.x()) + 0.56 * Math.sin(age * 0.081);
            center = center.add(drift * Math.cos(heading), 0, drift * Math.sin(heading));
            var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            if (chunk == null) return false;
            int top = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX() & 15, pos.getZ() & 15);
            if (Math.abs(top + 1 - center.y) < 1.6) center = center.add(0, (top + 1.13 - center.y) * 0.22, 0);
            return true;
        }
    }
}
