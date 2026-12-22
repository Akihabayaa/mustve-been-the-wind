package com.example.dynamicwind;

import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

public final class WindField {
    private WindField() {}

    public static Wind at(Entity entity, float partialTick) {
        Level level = entity.level();
        var pos = entity.blockPosition();
        if (level.dimension() != Level.OVERWORLD || !level.canSeeSky(pos) || entity.isInWater()) {
            return Wind.CALM;
        }
        var biome = level.getBiome(pos);
        double exposure = 1;
        if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_MOUNTAIN)) exposure = 1.35;
        else if (biome.is(BiomeTags.IS_BEACH) || biome.is(BiomeTags.IS_HILL)) exposure = 1.15;
        else if (biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_JUNGLE)
                || biome.is(BiomeTags.IS_TAIGA)) exposure = 0.6;
        return Wind.sample(entity.getX(), entity.getY(), entity.getZ(),
            level.getGameTime() + (double) partialTick, exposure, level.getSeaLevel());
    }
}
