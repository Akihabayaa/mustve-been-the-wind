package com.example.dynamicwind.client;

import com.example.dynamicwind.Wind;
import com.example.dynamicwind.WindField;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

public final class WindWeather {
    private static final RandomSource RNG = RandomSource.create();

    private WindWeather() {}

    public static boolean rainEnabled() {
        return WindBiomes.SETTINGS.rain;
    }

    public static boolean replaceSnow() {
        return WindBiomes.SETTINGS.snowfall && Minecraft.getInstance().options.particles().get() != ParticleStatus.MINIMAL;
    }

    public static void tick(Minecraft client) {
        var level = client.level;
        var camera = client.getCameraEntity();
        if (level == null || level.dimension() != Level.OVERWORLD || camera == null || client.isPaused()) return;
        float rain = level.getRainLevel(1);
        var particles = client.options.particles().get();
        if (rain <= 0 || particles == ParticleStatus.MINIMAL) return;
        boolean snow = replaceSnow();
        boolean sand = WindBiomes.SETTINGS.sandstorms;
        if (!snow && !sand) return;

        // A shared wind sample and bounded attempts per tick, independent of frame rate.
        Wind wind = null;
        float storm = level.getThunderLevel(1);
        float rate = rain * (6 + 5 * storm) * (particles == ParticleStatus.DECREASED ? 0.5f : 1);
        int attempts = (int) (rate + RNG.nextFloat());
        for (int i = 0; i < attempts; i++) {
            double x = camera.getX() + RNG.nextDouble() * 22 - 11;
            double z = camera.getZ() + RNG.nextDouble() * 22 - 11;
            var column = BlockPos.containing(x, camera.getEyeY(), z);
            var chunk = level.getChunkSource().getChunkNow(column.getX() >> 4, column.getZ() >> 4);
            if (chunk == null) continue;
            var weather = level.getPrecipitationAt(column);
            if (weather == Biome.Precipitation.RAIN) continue;
            int floor = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX() & 15, column.getZ() & 15) + 1;
            double y;
            Kind kind;
            int rgb = 0xffffff;
            if (weather == Biome.Precipitation.SNOW) {
                if (!snow) continue;
                y = camera.getEyeY() + RNG.nextDouble() * 12 - 4;
                if (y <= floor) continue;
                kind = Kind.FLAKE;
            } else {
                if (!sand || level.getBiome(column).value().hasPrecipitation()
                        || floor <= level.getMinY() || Math.abs(floor - camera.getY()) > 14) continue;
                var surface = column.atY(floor - 1);
                var state = chunk.getBlockState(surface);
                if (!state.getFluidState().isEmpty()) continue;
                MapColor color = state.getMapColor(level, surface);
                if (color == MapColor.NONE) continue;
                kind = RNG.nextInt(90) == 0 ? Kind.SHRUB : Kind.DUST;
                if (kind == Kind.DUST) rgb = color.col;
                y = floor + 0.3 + RNG.nextDouble() * (kind == Kind.SHRUB ? 0.5 : 3.2 + storm);
            }
            if (wind == null) wind = WindField.forecast(level, camera.blockPosition(), 0);
            client.particleEngine.add(new WeatherParticle(client, kind, x, y, z, wind, rgb, storm));
        }
    }

    private enum Kind { FLAKE, DUST, SHRUB }

    private static final class WeatherParticle extends SingleQuadParticle {
        private final Kind kind;
        private final float opacity, spin;
        private final double phase;

        WeatherParticle(Minecraft client, Kind kind, double x, double y, double z, Wind wind, int color, float storm) {
            super(client.level, x, y, z, client.getAtlasManager()
                .getAtlasOrThrow(kind == Kind.SHRUB ? AtlasIds.BLOCKS : AtlasIds.PARTICLES)
                .getSprite(Identifier.withDefaultNamespace(switch (kind) {
                    case FLAKE -> "generic_5";
                    case DUST -> "big_smoke_3";
                    case SHRUB -> "block/dead_bush";
                })));
            this.kind = kind;
            phase = random.nextDouble() * Math.TAU;
            roll = oRoll = (float) phase;
            boolean snow = kind == Kind.FLAKE;
            boolean shrub = kind == Kind.SHRUB;
            lifetime = snow ? 115 : 35 + random.nextInt(22);
            quadSize = (snow ? 0.052f : shrub ? 0.31f : 0.53f) * (0.65f + random.nextFloat() * 0.7f);
            opacity = snow ? 0.90f : shrub ? 0.98f : 0.22f;
            spin = (random.nextBoolean() ? 1 : -1) * (snow ? 0.019f : shrub ? 0.19f : 0.04f);
            alpha = 0;
            setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f);
            setSize(0.06f, 0.06f);
            follow(wind, 1);
            yd = snow ? -0.07 - random.nextDouble() * 0.042 - 0.012 * storm : -0.004;
        }

        private void follow(Wind wind, double response) {
            double drag = kind == Kind.FLAKE ? Math.min(0.035, 0.85 / Math.max(1, wind.speed()))
                : Math.min(0.32, 6 / Math.max(1, wind.speed()));
            xd += (wind.x() * drag - xd) * response;
            zd += (wind.z() * drag - zd) * response;
        }

        @Override
        public void tick() {
            if (++age >= lifetime || onGround || level.getRainLevel(1) <= 0) {
                remove();
                return;
            }
            xo = x;
            yo = y;
            zo = z;
            oRoll = roll;
            roll += spin;
            if (age % 10 == 0) follow(WindParticles.leafWind(level, x, y, z), 0.55);
            alpha = opacity * Math.min(1, Math.min(age, lifetime - age) / 8f);
            double sway = phase + age * 0.12;
            if (kind == Kind.FLAKE) move(xd + 0.014 * Math.cos(sway), yd, zd + 0.014 * Math.sin(sway));
            else move(xd, yd + (kind == Kind.SHRUB ? 0.06 : 0.027) * Math.sin(sway * 2), zd);
        }

        @Override
        protected Layer getLayer() {
            return kind == Kind.SHRUB ? Layer.TRANSLUCENT_TERRAIN : Layer.TRANSLUCENT;
        }
    }
}
