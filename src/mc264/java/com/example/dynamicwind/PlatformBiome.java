package com.example.dynamicwind;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.LevelChunk;

final class PlatformBiome {
    static Holder<Biome> at(LevelChunk chunk, int x, int y, int z) {
        return chunk.getBiome(x, y, z);
    }
}
