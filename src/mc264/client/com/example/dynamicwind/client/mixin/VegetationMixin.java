package com.example.dynamicwind.client.mixin;

import com.example.dynamicwind.client.WindVertices;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Indigo 10 has a separate terrain renderer and stores colors on baked vertices. */
@Pseudo
@Mixin(targets = "net.fabricmc.fabric.impl.client.indigo.renderer.render.TerrainAltModelBlockRendererImpl", remap = false)
abstract class VegetationMixin {
    @Unique private BlockState wind$state;
    @Unique private BlockAndTintGetter wind$level;
    @Unique private BlockPos wind$pos;

    @Inject(method = "tesselateBlock(FFFLnet/minecraft/client/renderer/block/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/client/renderer/block/dispatch/BlockStateModel;J)V", at = @At("HEAD"))
    private void wind$begin(float x, float y, float z, BlockAndTintGetter level, BlockPos pos,
                            BlockState state, BlockStateModel model, long seed, CallbackInfo ci) {
        wind$state = state;
        wind$level = level;
        wind$pos = pos;
    }

    @Inject(method = "transform", at = @At("RETURN"))
    private void wind$markTips(MutableQuadView quad, CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValueZ()) return;
        int tags = WindVertices.tags(wind$state, wind$level, wind$pos, quad::y);
        if (tags == 0) return;
        for (int i = 0; i < 4; i++) quad.color(i, WindVertices.color(tags, i, quad.color(i)));
    }
}
