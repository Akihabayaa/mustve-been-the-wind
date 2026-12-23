package com.example.dynamicwind;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

import static com.example.dynamicwind.GameplayWind.enabled;
import static com.example.dynamicwind.WindRule.*;

public final class WindField {
    private WindField() {}

    // A single immutable snapshot is shared with the integrated server for this session.
    private static volatile Wind override;

    public static void setOverride(Wind wind) {
        override = wind;
    }

    public static String weather(Level level) {
        if (level.dimension() != Level.OVERWORLD) return "No wind";
        if (override != null) return "Manual";
        return level.getThunderLevel(1) > 0.05 ? "Thunder"
            : level.getRainLevel(1) > 0.05 ? "Rain" : "Clear";
    }

    public static Wind forecast(Level level, BlockPos pos, int seconds) {
        return sample(level, pos, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, seconds * 20);
    }

    public static Wind at(Entity entity, float partialTick) {
        if (entity.isInWater()) return Wind.CALM;
        return at(entity.level(), entity.blockPosition(), entity.getX(), entity.getY(), entity.getZ(), partialTick);
    }

    public static Wind at(Level level, BlockPos pos) {
        return at(level, pos, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 0);
    }

    private static Wind at(Level level, BlockPos pos, double x, double y, double z, float partialTick) {
        if (level.dimension() != Level.OVERWORLD || pos.getY() < level.getMinY()) return Wind.CALM;
        var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null) return Wind.CALM;
        int disabled = GameplayWind.disabledMask();
        if ((disabled & STRUCTURE_MASK) == STRUCTURE_MASK) {
            return level.canSeeSky(pos) ? sample(level, pos, x, y, z, partialTick) : Wind.CALM;
        }
        // A glass ceiling lets skylight through but still blocks the wind.
        boolean sky = chunk.hasPrimedHeightmap(Heightmap.Types.MOTION_BLOCKING)
            ? chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX() & 15, pos.getZ() & 15) <= pos.getY()
            : level.canSeeSky(pos);
        if (!sky && !OPENINGS.enabled(disabled) && !TUNNELS.enabled(disabled)) return Wind.CALM;
        Wind incident = sample(level, pos, x, y, z, partialTick);
        if (incident == Wind.CALM || pos.getY() > level.getMaxY()) return incident;
        return StructureWind.apply(level, pos, incident, level.getGameTime(), sky, disabled);
    }

    private static Wind sample(Level level, BlockPos pos, double x, double y, double z, float offset) {
        if (level.dimension() != Level.OVERWORLD) return Wind.CALM;
        Wind manual = override;
        if (manual != null) return manual;
        var biome = surfaceBiome(level, pos);
        Atmosphere air = atmosphere(level, biome, x, y, z, offset);
        boolean weather = enabled(WEATHER);
        Wind base = Wind.sample(x, y, z, level.getGameTime() + (double) offset,
            biome == null || !enabled(BIOMES) ? 1 : exposure(biome), level.getSeaLevel(),
            weather ? level.getRainLevel(1) : 0, weather ? level.getThunderLevel(1) : 0,
            enabled(ALTITUDE), enabled(GUSTS), enabled(HIGHWAYS), enabled(THERMALS));
        Wind regional = air.apply(base, enabled(BELTS), enabled(CORIOLIS), enabled(PRESSURE), enabled(TEMPERATURE));
        return biome == null || !enabled(TERRAIN) ? regional
            : TerrainWind.apply(level, pos, regional, enabled(COASTS) ? air.heating() : 0);
    }

    public static Atmosphere conditions(Level level, BlockPos pos, int seconds) {
        return atmosphere(level, surfaceBiome(level, pos), pos.getX() + 0.5, pos.getY() + 0.5,
            pos.getZ() + 0.5, seconds * 20);
    }

    private static Atmosphere atmosphere(Level level, Holder<Biome> biome, double x, double y,
                                          double z, float offset) {
        return Atmosphere.at(x, y, z, level.getGameTime() + (double) offset,
            level.getOverworldClockTime() + (double) offset,
            biome == null ? 0.8 : biome.value().getBaseTemperature(), level.getSeaLevel(),
            enabled(WEATHER) ? level.getRainLevel(1) : 0, enabled(WEATHER) ? level.getThunderLevel(1) : 0,
            biome != null && biome.is(BiomeTags.IS_OCEAN));
    }

    // Sample the surface even when the map is set to a high altitude. Read only loaded
    // chunks, including at the edge of the forecast or server simulation distance.
    private static Holder<Biome> surfaceBiome(Level level, BlockPos pos) {
        int x = pos.getX(), z = pos.getZ();
        var chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
        if (chunk == null || !chunk.hasPrimedHeightmap(Heightmap.Types.MOTION_BLOCKING)) return null;
        int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, z & 15);
        return chunk.getNoiseBiome(x >> 2, y >> 2, z >> 2);
    }

    private static double exposure(Holder<Biome> biome) {
        double exposure = 1;
        if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_MOUNTAIN)) exposure = 1.35;
        else if (biome.is(BiomeTags.IS_BEACH) || biome.is(BiomeTags.IS_HILL)) exposure = 1.15;
        else if (biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_JUNGLE)
                || biome.is(BiomeTags.IS_TAIGA)) exposure = 0.6;
        return exposure;
    }
}
