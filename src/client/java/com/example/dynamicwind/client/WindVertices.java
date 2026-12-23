package com.example.dynamicwind.client;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;

/** Both mesh builders use the same alpha markers on cutout geometry. */
public final class WindVertices {
    private WindVertices() {}

    public interface Heights {
        float windY(int index);
    }

    public static int tags(BlockState blockState, BlockAndTintGetter level, BlockPos pos, Heights quad) {
        boolean vine = blockState.is(Blocks.VINE) || blockState.is(Blocks.CAVE_VINES)
            || blockState.is(Blocks.CAVE_VINES_PLANT);
        boolean tall = blockState.is(Blocks.TALL_GRASS) || blockState.is(Blocks.LARGE_FERN);
        boolean grass = tall || blockState.is(Blocks.SHORT_GRASS) || blockState.is(Blocks.FERN);
        boolean lantern = blockState.getBlock() instanceof LanternBlock && blockState.getValue(LanternBlock.HANGING)
            && blockState.getFluidState().isEmpty();
        if (!vine && !grass && !lantern && !blockState.is(BlockTags.CROPS)) return 0;
        if (lantern && level.getBrightness(LightLayer.SKY, pos) < 10) return 0;

        float low = Math.min(Math.min(quad.windY(0), quad.windY(1)), Math.min(quad.windY(2), quad.windY(3)));
        float high = Math.max(Math.max(quad.windY(0), quad.windY(1)), Math.max(quad.windY(2), quad.windY(3)));
        if (!lantern && high == low) return 0;
        // Adjacent vine segments must displace both sides of their shared edge.
        boolean connected = false;
        if (vine) {
            BlockState above = level.getBlockState(pos.above());
            connected = blockState.is(Blocks.VINE) ? above.is(Blocks.VINE)
                : above.is(Blocks.CAVE_VINES_PLANT);
        }
        // Tag cutout vertices. Give both sides of a tall plant's seam the same weight.
        boolean upper = tall && blockState.getValue(net.minecraft.world.level.block.DoublePlantBlock.HALF)
            == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER;
        int tags = 0;
        for (int i = 0; i < 4; i++) {
            int tag;
            if (lantern) tag = 252;
            else if (tall && (upper ? quad.windY(i) == low : quad.windY(i) == high)) tag = 249;
            else if (connected || quad.windY(i) == (vine ? low : high)) tag = vine ? 253 : grass ? 248 : 254;
            else continue;
            tags |= tag << (i * 8);
        }
        return tags;
    }

    public static int color(int tags, int i, int original) {
        int tag = tags >>> (8 * i) & 255;
        return tag == 0 ? original : (original & 0xFFFFFF) | (tag << 24);
    }
}
