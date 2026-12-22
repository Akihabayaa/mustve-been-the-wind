package com.example.dynamicwind.client;

import com.example.dynamicwind.Wind;
import com.example.dynamicwind.MustVeBeenTheWind;
import com.example.dynamicwind.client.WeatherOptions.Effect;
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

    public static void tick(Minecraft client) {
        var level = client.level;
        var camera = client.getCameraEntity();
        if (level == null || level.dimension() != Level.OVERWORLD || camera == null || client.isPaused()) return;
        float rain = level.getRainLevel(1);
        var particles = client.options.particles().get();
        if (rain <= 0 || particles == ParticleStatus.MINIMAL) return;
        float storm = level.getThunderLevel(1);
        boolean thunder = storm >= 0.5f;
        float rate = rain * (6 + 5 * storm) * (particles == ParticleStatus.DECREASED ? 0.5f : 1);
        var options = WeatherOptions.current();
        Wind wind = null;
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
            if (wind == null) wind = WindField.forecast(level, camera.blockPosition(), 0);
            if (weather == Biome.Precipitation.SNOW) {
                var style = options.at(level, column, thunder, Effect.SNOW);
                int flakes = amount(style, 1);
                for (int j = 0; j < flakes; j++) {
                    double y = camera.getEyeY() + RNG.nextDouble() * 12 - 4;
                    if (y > floor) emit(client, Kind.FLAKE, column, y, wind, 0xffffff, storm, style);
                }
                continue;
            }
            if (level.getBiome(column).value().hasPrecipitation()
                    || floor <= level.getMinY() || Math.abs(floor - camera.getY()) > 14) continue;
            var surface = column.atY(floor - 1);
            var state = chunk.getBlockState(surface);
            if (!state.getFluidState().isEmpty()) continue;
            var color = state.getMapColor(level, surface);
            if (color == MapColor.NONE) continue;

            // Multiple small sprays share one loaded column, ground tint and wind sample.
            var sand = options.at(level, column, thunder, Effect.SAND);
            int sprays = amount(sand, 4);
            for (int j = 0; j < sprays; j++) {
                double h = RNG.nextDouble();
                double y = floor + 0.12 + h * h * (3.4 + storm);
                emit(client, Kind.DUST, column, y, wind, color.col, storm, sand);
            }
            var shrub = options.at(level, column, thunder, Effect.SHRUB);
            if (amount(shrub, 1f / 115) > 0) {
                emit(client, Kind.SHRUB, column, floor + 0.25, wind, 0xffffff, storm, shrub);
            }
        }
    }

    private static int amount(WeatherOptions.Style style, float base) {
        return style.enabled() ? (int) (base * style.density() * 0.01f + RNG.nextFloat()) : 0;
    }

    private static void emit(Minecraft client, Kind kind, BlockPos column, double y, Wind wind,
                             int color, float storm, WeatherOptions.Style style) {
        client.particleEngine.add(new WeatherParticle(client, kind, column.getX() + RNG.nextDouble(), y,
            column.getZ() + RNG.nextDouble(), wind, color, storm, style.size() * 0.01f));
    }

    private enum Kind { FLAKE, DUST, SHRUB }

    private static final class WeatherParticle extends SingleQuadParticle {
        private final Kind kind;
        private final float opacity, spin;
        private final double phase;

        WeatherParticle(Minecraft client, Kind kind, double x, double y, double z, Wind wind, int color, float storm, float size) {
            super(client.level, x, y, z, client.getAtlasManager()
                .getAtlasOrThrow(kind == Kind.SHRUB ? AtlasIds.BLOCKS : AtlasIds.PARTICLES)
                .getSprite(switch (kind) {
                    case FLAKE -> Identifier.withDefaultNamespace("generic_5");
                    case DUST -> MustVeBeenTheWind.id("sand_grains");
                    case SHRUB -> Identifier.withDefaultNamespace("block/dead_bush");
                }));
            this.kind = kind;
            phase = random.nextDouble() * Math.TAU;
            roll = oRoll = (float) phase;
            boolean snow = kind == Kind.FLAKE;
            boolean shrub = kind == Kind.SHRUB;
            lifetime = snow ? 115 : shrub ? 90 : 22 + random.nextInt(14);
            quadSize = size * (snow ? 0.052f : shrub ? 0.32f : 0.071f) * (0.65f + random.nextFloat() * 0.7f);
            opacity = snow ? 0.90f : shrub ? 0.98f : 0.95f;
            spin = (random.nextBoolean() ? 1 : -1) * (snow ? 0.019f : shrub ? 0.19f : 0.04f);
            alpha = 0;
            float light = kind == Kind.DUST ? 0.84f + random.nextFloat() * 0.16f : 1;
            setColor((color >> 16 & 255) * light / 255f, (color >> 8 & 255) * light / 255f,
                (color & 255) * light / 255f);
            setSize(0.06f, 0.06f);
            follow(wind, 1);
            yd = snow ? -0.07 - random.nextDouble() * 0.042 - 0.012 * storm : -0.004;
        }

        private void follow(Wind wind, double response) {
            double drag = kind == Kind.FLAKE ? Math.min(0.035, 0.85 / Math.max(1, wind.speed()))
                : Math.min(0.32, 6 / Math.max(1, wind.speed()));
            if (kind == Kind.SHRUB) drag *= 0.38;
            if (kind == Kind.DUST) drag *= 0.78 + 0.22 * Math.sin(phase);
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
            if (kind == Kind.DUST) {
                var viewer = Minecraft.getInstance().getCameraEntity();
                if (viewer != null) {
                    double d2 = viewer.distanceToSqr(x, y - viewer.getEyeHeight(), z);
                    alpha *= (float) Math.clamp((d2 - 0.36) / 2.2, 0, 1);
                }
            }
            double sway = phase + age * 0.12;
            if (kind == Kind.FLAKE) move(xd + 0.014 * Math.cos(sway), yd, zd + 0.014 * Math.sin(sway));
            else if (kind == Kind.SHRUB) rollOnGround();
            else move(xd, yd + 0.038 * Math.sin(sway * 2), zd);
        }

        private void rollOnGround() {
            var next = BlockPos.containing(x + xd, y, z + zd);
            var chunk = level.getChunkSource().getChunkNow(next.getX() >> 4, next.getZ() >> 4);
            if (chunk == null) { remove(); return; }
            int floor = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, next.getX() & 15, next.getZ() & 15) + 1;
            if (Math.abs(floor + quadSize - y) > 1.2 || !chunk.getBlockState(next.atY(floor - 1)).getFluidState().isEmpty()) {
                remove();
                return;
            }
            double distance = Math.hypot(xd, zd);
            roll = oRoll + (float) Math.copySign(distance / quadSize, spin);
            double hop = 0.08 * Math.abs(Math.sin(roll * 1.5));
            setPos(x + xd, floor + quadSize * 0.76 + hop, z + zd);
        }

        @Override
        protected Layer getLayer() {
            return kind == Kind.SHRUB ? Layer.TRANSLUCENT_TERRAIN : Layer.TRANSLUCENT;
        }
    }
}
