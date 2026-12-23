package com.example.dynamicwind.client.mixin;

import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.fabricmc.fabric.impl.client.indigo.renderer.render.AltModelBlockRendererImpl", remap = false)
abstract class VegetationMixin {
    @Shadow private BlockState blockState;
    @Shadow private BlockAndTintGetter level;
    @Shadow private BlockPos pos;

    @Inject(method = "transform", at = @At("RETURN"))
    private void wind$markTips(MutableQuadView quad, CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValueZ()) return;
        boolean vine = blockState.is(Blocks.VINE) || blockState.is(Blocks.CAVE_VINES)
            || blockState.is(Blocks.CAVE_VINES_PLANT);
        boolean tall = blockState.is(Blocks.TALL_GRASS) || blockState.is(Blocks.LARGE_FERN);
        boolean grass = tall || blockState.is(Blocks.SHORT_GRASS) || blockState.is(Blocks.FERN);
        boolean lantern = blockState.getBlock() instanceof LanternBlock && blockState.getValue(LanternBlock.HANGING)
            && blockState.getFluidState().isEmpty();
        boolean web = blockState.is(Blocks.COBWEB);
        if (!vine && !grass && !lantern && !web && !blockState.is(BlockTags.CROPS)) return;
        if (web && !level.canSeeSky(pos)) return;
        if (lantern && level.getBrightness(LightLayer.SKY, pos) < 10) return;

        float low = Math.min(Math.min(quad.y(0), quad.y(1)), Math.min(quad.y(2), quad.y(3)));
        float high = Math.max(Math.max(quad.y(0), quad.y(1)), Math.max(quad.y(2), quad.y(3)));
        if (!lantern && high == low) return;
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
        for (int i = 0; i < 4; i++) {
            int tag;
            if (lantern) tag = 252;
            else if (web) tag = quad.y(i) == low ? 251 : 250;
            else if (tall && (upper ? quad.y(i) == low : quad.y(i) == high)) tag = 249;
            else if (connected || quad.y(i) == (vine ? low : high)) tag = vine ? 253 : grass ? 248 : 254;
            else continue;
            quad.color(i, (quad.color(i) & 0xFFFFFF) | (tag << 24));
        }
    }
}
