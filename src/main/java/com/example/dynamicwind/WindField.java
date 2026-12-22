package com.example.dynamicwind;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;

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
        if (level.dimension() != Level.OVERWORLD || !level.canSeeSky(pos)) {
            return Wind.CALM;
        }
        return sample(level, pos, x, y, z, partialTick);
    }

    private static Wind sample(Level level, BlockPos pos, double x, double y, double z, float offset) {
        if (level.dimension() != Level.OVERWORLD) return Wind.CALM;
        Wind manual = override;
        if (manual != null) return manual;
        // A forecast beyond the view distance uses neutral exposure and never loads terrain.
        double exposure = level.getChunkSource().getChunk(pos.getX() >> 4, pos.getZ() >> 4,
            ChunkStatus.FULL, false) == null ? 1 : exposure(level, pos);
        return Wind.sample(x, y, z, level.getGameTime() + (double) offset, exposure, level.getSeaLevel(),
            level.getRainLevel(1), level.getThunderLevel(1));
    }

    private static double exposure(Level level, BlockPos pos) {
        var biome = level.getBiome(pos);
        double exposure = 1;
        if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_MOUNTAIN)) exposure = 1.35;
        else if (biome.is(BiomeTags.IS_BEACH) || biome.is(BiomeTags.IS_HILL)) exposure = 1.15;
        else if (biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_JUNGLE)
                || biome.is(BiomeTags.IS_TAIGA)) exposure = 0.6;
        return exposure;
    }
}
