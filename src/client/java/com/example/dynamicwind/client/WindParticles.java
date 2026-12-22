package com.example.dynamicwind.client;

import com.example.dynamicwind.Wind;
import com.example.dynamicwind.WindField;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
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
    private static final int[] AUTUMN = {0xffb76228, 0xffdc953d, 0xff995330, 0xffe6bc53};
    private static int cursor, petalDelay, swirlDelay;

    private WindParticles() {}

    // Nearby leaves share one wind sample per 8-block cell, refreshed every half second.
    private static final long[] cells = new long[64];
    private static final Wind[] winds = new Wind[64];
    private static long epoch = Long.MIN_VALUE;

    public static Wind leafWind(ClientLevel level, double x, double y, double z) {
        var player = Minecraft.getInstance().player;
        if (level.dimension() != Level.OVERWORLD || player == null || player.distanceToSqr(x,y,z) > 1024) {
            return Wind.CALM;
        }
        long time = level.getGameTime() / 10;
        if (time != epoch) {
            java.util.Arrays.fill(winds, null);
            epoch = time;
        }
        long key = BlockPos.asLong((int) Math.floor(x) >> 3, (int) Math.floor(y) >> 3,
            (int) Math.floor(z) >> 3);
        int slot = (int) (key ^ (key >>> 22) ^ (key >>> 38)) & 63;
        if (winds[slot] == null || cells[slot] != key) {
            cells[slot] = key;
            winds[slot] = outdoors(level, BlockPos.containing(x, y, z));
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
            petalDelay = swirlDelay = 0;
            epoch = Long.MIN_VALUE;
            return;
        }
        ParticleStatus setting = client.options.particles().get();
        if (client.isPaused() || setting == ParticleStatus.MINIMAL) return;
        if (petalDelay > 0) petalDelay--;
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
            boolean canopy = chunk.getBlockState(pos.set(x, top, z)).is(BlockTags.LEAVES);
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
            if (flower && petalDelay == 0) {
                Wind wind = outdoors(level, pos);
                if (wind.speed() < 8) continue;
                spawn(client, pos, wind, false, pink ? 0xffffa7cd : (RANDOM.nextBoolean() ? 0xffffdf54 : 0xfffff5e1));
                // Roughly one petal per two seconds near threshold, at most two per second.
                petalDelay = (reduced ? 2 : 1) * (int) Math.clamp(50 - wind.speed() * 1.65, 10, 38);
            } else if (swirlDelay == 0 && (litter || (canopy && state.isAir()))
                    && !level.isRaining() && chunk.getBlockState(pos.above()).isAir()) {
                Wind wind = outdoors(level, pos);
                if (wind.speed() < 3.5 || RANDOM.nextInt(litter ? 5 : 36) != 0) continue;
                for (int j = 0; j < (reduced ? 7 : 14); j++) {
                    spawn(client, pos, wind, true, AUTUMN[RANDOM.nextInt(AUTUMN.length)]);
                }
                swirlDelay = 180 + RANDOM.nextInt(161);
            }
            if (petalDelay > 0 && swirlDelay > 0) return;
        }
    }

    private static void spawn(Minecraft client, BlockPos pos, Wind wind, boolean swirl, int tint) {
        Vec3 center = Vec3.atBottomCenterOf(pos).add(0, swirl ? 0.14 : 0.32, 0);
        double angle = RANDOM.nextDouble() * Math.TAU;
        double radius = 0.18 + RANDOM.nextDouble() * 0.32;
        Motion motion = new Motion(center, new Vec3(wind.x(), 0, wind.z()).normalize(),
            angle, radius, swirl, (swirl ? 56 : 33) + RANDOM.nextInt(14), Math.min(26, wind.speed()));
        Vec3 p = motion.position(0);
        var particle = client.particleEngine.createParticle(
            ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, tint), p.x, p.y, p.z, 0, 0, 0);
        if (particle instanceof Carried carried) {
            particle.scale(swirl ? 0.85f : 0.46f);
            carried.wind$carry(motion);
        }
    }

    public interface Carried {
        void wind$carry(Motion path);
    }

    public record Motion(Vec3 center, Vec3 direction, double phase, double radius,
                         boolean swirl, int duration, double speed) {
        public Vec3 position(int tick) {
            // Stagger pickup while keeping the funnel's center moving downwind as one.
            double delay = swirl ? 24 * phase / Math.TAU : 0;
            double t = Math.max(0, (tick - delay) / (duration - delay));
            double arc = 4 * t * (1 - t);
            double angle = phase + (swirl ? 0.21 : 0.12) * tick;
            double height = arc * (swirl ? radius * 5 + 0.6 : 0.45 + speed * 0.025);
            double spread = swirl ? 0.16 + height * 0.30 : radius;
            double travel = speed * (swirl ? tick * 0.0014 : t * 0.29);
            return center.add(direction.x * travel + spread * Math.cos(angle),
                height + 0.1 * arc * Math.sin(2 * angle), direction.z * travel + spread * Math.sin(angle));
        }
    }
}
