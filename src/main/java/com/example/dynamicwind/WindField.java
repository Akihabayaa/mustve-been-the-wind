package com.example.dynamicwind;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

public final class WindField {
    private WindField() {}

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
        var biome = level.getBiome(pos);
        double exposure = 1;
        if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_MOUNTAIN)) exposure = 1.35;
        else if (biome.is(BiomeTags.IS_BEACH) || biome.is(BiomeTags.IS_HILL)) exposure = 1.15;
        else if (biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_JUNGLE)
                || biome.is(BiomeTags.IS_TAIGA)) exposure = 0.6;
        return Wind.sample(x, y, z,
            level.getGameTime() + (double) partialTick, exposure, level.getSeaLevel());
    }
}
