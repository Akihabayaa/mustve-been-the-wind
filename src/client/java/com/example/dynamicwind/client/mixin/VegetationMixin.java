package com.example.dynamicwind.client.mixin;

import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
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
        if (!vine && !blockState.is(BlockTags.CROPS)) return;

        float low = Math.min(Math.min(quad.y(0), quad.y(1)), Math.min(quad.y(2), quad.y(3)));
        float high = Math.max(Math.max(quad.y(0), quad.y(1)), Math.max(quad.y(2), quad.y(3)));
        if (high == low) return;
        // Adjacent vine segments must displace both sides of their shared edge.
        boolean connected = false;
        if (vine) {
            BlockState above = level.getBlockState(pos.above());
            connected = blockState.is(Blocks.VINE) ? above.is(Blocks.VINE)
                : above.is(Blocks.CAVE_VINES_PLANT);
        }
        // Reserve two nearly opaque alpha values on cutout geometry. Roots stay fixed.
        for (int i = 0; i < 4; i++) {
            if (connected || quad.y(i) == (vine ? low : high)) {
                quad.color(i, (quad.color(i) & 0xFFFFFF) | ((vine ? 253 : 254) << 24));
            }
        }
    }
}
