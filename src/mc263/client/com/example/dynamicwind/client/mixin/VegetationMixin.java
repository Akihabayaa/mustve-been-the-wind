package com.example.dynamicwind.client.mixin;

import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import com.example.dynamicwind.client.WindVertices;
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
        int tags = WindVertices.tags(blockState, level, pos, quad::y);
        if (tags == 0) return;
        for (int i = 0; i < 4; i++) quad.color(i, WindVertices.color(tags, i, quad.color(i)));
    }
}
