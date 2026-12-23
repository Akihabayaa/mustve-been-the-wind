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
import net.minecraft.world.level.biome.Biomes;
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
        if (vortex != null && !vortex.tick(level)) {
            vortex.finished = true;
            vortex = null;
        }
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
            } else if (swirlDelay == 0 && vortex == null && (litter || (!canopy && state.isAir()))) {
                boolean sand = ground.is(Blocks.SAND) || ground.is(Blocks.RED_SAND);
                boolean clay = ground.is(BlockTags.TERRACOTTA);
                if (!litter && !sand && !clay) continue;
                if (RANDOM.nextInt(litter ? 5 : 36) != 0 || level.isRainingAt(pos)
                        || !chunk.getBlockState(pos.above()).isAir()) continue;
                Kind kind;
                if (litter) {
                    kind = Kind.LITTER;
                } else if (sand && shore(level, pos)) {
                    kind = Kind.SHORE;
                } else {
                    if (settings.dustDevils == 0 || !hotDesert(level, pos)) continue;
                    kind = Kind.DUST;
                }
                int amount = kind.amount();
                if (amount == 0) continue;
                Wind wind = outdoors(level, pos);
                if (wind.speed() < kind.minSpeed) continue;
                vortex = new Vortex(pos, wind, kind);
                WindDebris.spin(client, vortex, reduced, clay || ground.is(Blocks.RED_SAND));
                swirlDelay = vortex.duration + (80 + RANDOM.nextInt(130)) * 100 / amount;
            }
            if (petalDelay > 0 && swirlDelay > 0) return;
        }
    }

    private static boolean hotDesert(ClientLevel level, BlockPos pos) {
        var biome = level.getBiome(pos);
        if (level.getRainLevel(1) > 0.05f || (!biome.is(Biomes.DESERT) && !biome.is(BiomeTags.IS_BADLANDS))
                || !level.canSeeSky(pos)) return false;
        var air = WindField.conditions(level, pos, 0);
        return air.heating() > 0.4 && air.temperature() >= 30;
    }

    enum Kind {
        LITTER(3.5, 108), SHORE(5, 88), DUST(2, 146);

        final double minSpeed;
        final int baseTicks;

        Kind(double minSpeed, int baseTicks) {
            this.minSpeed = minSpeed;
            this.baseTicks = baseTicks;
        }

        int amount() {
            return switch (this) {
                case LITTER -> WindSettings.INSTANCE.litterSwirls;
                case SHORE -> WindSettings.INSTANCE.sandSwirls;
                case DUST -> WindSettings.INSTANCE.dustDevils;
            };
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
        final Kind kind;
        final BlockPos source;
        boolean finished;
        final int duration;
        Vec3 center;
        Wind wind;
        int age;
        double spin;
        double rise;

        Vortex(BlockPos pos, Wind wind, Kind kind) {
            this.kind = kind;
            source = pos.immutable();
            this.wind = wind;
            center = Vec3.atBottomCenterOf(pos).add(0, 0.13, 0);
            rise = Math.clamp(wind.lift() / 0.048, 0, 1);
            duration = kind.baseTicks + (int) (Math.min(40, wind.speed()) * 0.8 + 34 * rise);
        }

        boolean tick(ClientLevel level) {
            if (++age >= duration || kind.amount() == 0) return false;
            BlockPos pos = BlockPos.containing(center);
            var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            if (chunk == null) return false;
            if (kind == Kind.LITTER) {
                var origin = level.getChunkSource().getChunkNow(source.getX() >> 4, source.getZ() >> 4);
                if (origin == null || !origin.getBlockState(source).is(Blocks.LEAF_LITTER)) return false;
            }
            if (age % 5 == 0) {
                if (kind == Kind.DUST && !hotDesert(level, pos)) return false;
                wind = outdoors(level, pos);
            }
            double strength = Math.min(1, wind.speed() / 40);
            rise += (Math.clamp(wind.lift() / 0.048, 0, 1) - rise) * 0.12;
            spin += 0.14 + 0.17 * strength + 0.065 * rise;
            double drift = Math.min(0.18, wind.speed() * 0.0043) * (1 + 0.35 * rise);
            double heading = Math.atan2(wind.z(), wind.x()) + 0.56 * Math.sin(age * 0.081);
            if (kind == Kind.LITTER) {
                // Approach a moving point downwind without leaving the source patch.
                double sway = Math.min(2.5, drift * 24) * (0.79 + 0.21 * Math.sin(spin * 0.47));
                Vec3 target = Vec3.atBottomCenterOf(source).add(sway * Math.cos(heading), 0.13, sway * Math.sin(heading));
                center = center.lerp(target, 0.09);
            } else {
                center = center.add(drift * Math.cos(heading), 0, drift * Math.sin(heading));
            }
            int top = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX() & 15, pos.getZ() & 15);
            if (Math.abs(top + 1 - center.y) < 1.6) center = center.add(0, (top + 1.13 - center.y) * 0.22, 0);
            return true;
        }
    }
}
