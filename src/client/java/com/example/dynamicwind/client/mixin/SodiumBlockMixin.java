package com.example.dynamicwind.client.mixin;

import com.example.dynamicwind.client.WindVertices;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.HangingSignBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer", remap = false)
abstract class SodiumBlockMixin {
    @Unique private int wind$tags;

    // The block entity renderer already draws the sign, chains and lettering together.
    @Inject(method = "renderModel", at = @At("HEAD"), cancellable = true)
    private void wind$deferSign(BlockStateModel model, BlockState state, BlockPos pos, BlockPos origin, CallbackInfo ci) {
        if (state.getBlock() instanceof HangingSignBlock) ci.cancel();
    }

    @Inject(method = "bufferQuad", at = @At("HEAD"))
    private void wind$tags(@Coerce Object quad, float[] light, @Coerce Object material, CallbackInfo ci) {
        var ctx = (SodiumContext) this;
        wind$tags = WindVertices.tags(ctx.wind$getState(), ctx.wind$getLevel(), ctx.wind$getPos(),
            (WindVertices.Heights) quad);
    }

    @ModifyExpressionValue(method = "bufferQuad", at = @At(value = "INVOKE",
        target = "Lnet/caffeinemc/mods/sodium/client/render/model/MutableQuadViewImpl;baseColor(I)I"))
    private int wind$vertex(int color, @Local(ordinal = 1) int vertex) {
        return WindVertices.color(wind$tags, vertex, color);
    }
}
