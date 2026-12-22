package com.example.dynamicwind.client;

import com.example.dynamicwind.MustVeBeenTheWind;
import com.example.dynamicwind.Wind;
import com.example.dynamicwind.WindField;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.data.AtlasIds;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;

public final class WindBiomes {
    private static final RandomSource RANDOM = RandomSource.create();
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
        .resolve("mustve-been-the-wind-biomes.json");
    static final Settings SETTINGS = load();

    enum Effect {
        SAND("Desert sand", 0xf7d590, 0.115f),
        SNOW("Drifting snow", 0xf0faff, 0.055f),
        LEAVES("Forest leaves", 0xafc362, 0.116f),
        PETALS("Cherry petals", 0xffffff, 0.092f),
        DUST("Badlands dust", 0xd98958, 0.13f);

        final String label;
        final int tint;
        final float size;

        Effect(String label, int tint, float size) {
            this.label = label;
            this.tint = tint;
            this.size = size;
        }

        Identifier sprite() {
            return switch (this) {
                case SAND -> MustVeBeenTheWind.id("sand_grains");
                case PETALS -> MustVeBeenTheWind.id("pink_petal");
                case LEAVES -> Identifier.withDefaultNamespace("leaf_" + RANDOM.nextInt(12));
                case SNOW -> Identifier.withDefaultNamespace("generic_5");
                case DUST -> Identifier.withDefaultNamespace("generic_7");
            };
        }
    }

    static final class Settings {
        EnumMap<Effect, Integer> density = new EnumMap<>(Effect.class);
        boolean smoke = true;
        WeatherOptions weather = new WeatherOptions();

        int density(Effect type) {
            Integer value = density.get(type);
            return value == null ? 100 : Math.clamp(value, 0, 200);
        }
    }

    public static boolean smokeEnabled() {
        return SETTINGS.smoke;
    }

    private static Settings load() {
        if (Files.isRegularFile(FILE)) {
            try (var reader = Files.newBufferedReader(FILE)) {
                var data = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
                Settings config = JSON.fromJson(data, Settings.class);
                if (config != null && config.density != null && config.weather != null) {
                    if (!data.has("weather")) {
                        config.weather.migrate(WeatherOptions.Effect.RAIN, !data.has("rain") || data.get("rain").getAsBoolean());
                        config.weather.migrate(WeatherOptions.Effect.SNOW, !data.has("snowfall") || data.get("snowfall").getAsBoolean());
                        boolean sand = !data.has("sandstorms") || data.get("sandstorms").getAsBoolean();
                        config.weather.migrate(WeatherOptions.Effect.SAND, sand);
                        config.weather.migrate(WeatherOptions.Effect.SHRUB, sand);
                    }
                    return config;
                }
            } catch (IOException | JsonParseException | IllegalStateException e) {
                MustVeBeenTheWind.LOGGER.warn("Could not read biome effects settings", e);
            }
        }
        return new Settings();
    }

    static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, JSON.toJson(SETTINGS));
        } catch (IOException e) {
            MustVeBeenTheWind.LOGGER.warn("Could not save biome effects settings", e);
        }
    }

    public static void tick(Minecraft client) {
        var level = client.level;
        var player = client.player;
        if (level == null || player == null || level.dimension() != Level.OVERWORLD || client.isPaused()) return;
        ParticleStatus setting = client.options.particles().get();
        if (setting == ParticleStatus.MINIMAL || (setting == ParticleStatus.DECREASED && RANDOM.nextBoolean())) return;

        // Only one candidate per tick. The surface and the biome are read from a loaded chunk.
        int x = player.getBlockX() + RANDOM.nextInt(25) - 12;
        int z = player.getBlockZ() + RANDOM.nextInt(25) - 12;
        var chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
        if (chunk == null) return;
        int floor = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, z & 15) + 1;
        if (Math.abs(floor - player.getY()) > 18 || floor <= level.getMinY()) return;
        var ground = new BlockPos(x, floor, z);
        var biome = level.getBiome(ground);
        Effect type;
        if (biome.is(Biomes.CHERRY_GROVE)) type = Effect.PETALS;
        else if (biome.is(Biomes.DESERT)) type = Effect.SAND;
        else if (biome.is(BiomeTags.IS_BADLANDS)) type = Effect.DUST;
        else if (biome.value().hasPrecipitation() && biome.value().coldEnoughToSnow(ground, level.getSeaLevel())) type = Effect.SNOW;
        else if (biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_TAIGA) || biome.is(BiomeTags.IS_JUNGLE)) type = Effect.LEAVES;
        else return;

        int density = SETTINGS.density(type);
        if (level.getRainLevel(1) > 0 && (type == Effect.SNOW || type == Effect.SAND || type == Effect.DUST)) return;
        if (density == 0) return;
        boolean low = type == Effect.SAND || type == Effect.DUST;
        if (low && !chunk.getBlockState(ground.below()).getFluidState().isEmpty()) return;
        double y = low ? floor + 0.15 + RANDOM.nextDouble() * 1.65
            : player.getY() + 1.4 + RANDOM.nextDouble() * 5;
        BlockPos at = BlockPos.containing(x, y, z);
        if (!chunk.getBlockState(at).isAir() || level.getBrightness(LightLayer.SKY, at) < 9) return;
        Wind wind = WindField.forecast(level, at, 0);
        double chance = Math.clamp((wind.speed() - (low ? 3 : 1)) / 42, 0, 0.42);
        if (RANDOM.nextDouble() >= chance * density / 100) return;
        client.particleEngine.add(new Drift(client, type, x + 0.5, y, z + 0.5, wind));
    }

    private static final class Drift extends SingleQuadParticle {
        private final Effect type;
        private final float opacity;
        private final double phase;

        Drift(Minecraft client, Effect type, double x, double y, double z, Wind wind) {
            super(client.level, x, y, z, client.getAtlasManager()
                .getAtlasOrThrow(AtlasIds.PARTICLES).getSprite(type.sprite()));
            this.type = type;
            phase = random.nextDouble() * Math.TAU;
            lifetime = 38 + random.nextInt(27);
            setSize(0.06f, 0.06f);
            quadSize = type.size * (0.7f + random.nextFloat() * 0.6f);
            setColor((type.tint >> 16) / 255f, (type.tint >> 8 & 255) / 255f, (type.tint & 255) / 255f);
            opacity = type == Effect.DUST ? 0.38f : 0.9f;
            alpha = 0;
            double drag = Math.min(0.42, 0.17 * 24 / Math.max(1, wind.speed()));
            xd = wind.x() * drag;
            zd = wind.z() * drag;
            yd = switch (type) {
                case SAND, DUST -> -0.003;
                case SNOW -> -0.048;
                default -> -0.033;
            } + wind.lift() * 0.6;
        }

        @Override
        public void tick() {
            if (++age >= lifetime || onGround || SETTINGS.density(type) == 0) {
                remove();
                return;
            }
            xo = x;
            yo = y;
            zo = z;
            oRoll = roll;
            roll += 0.12f;
            alpha = opacity * Math.min(1, Math.min(age, lifetime - age) / 9f);
            move(xd, yd + 0.024 * Math.sin(age * 0.24 + phase), zd);
        }

        @Override
        protected Layer getLayer() {
            return Layer.TRANSLUCENT;
        }
    }
}
