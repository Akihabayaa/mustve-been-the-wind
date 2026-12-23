package com.example.dynamicwind.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.world.level.block.HangingSignBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SectionCompiler.class)
abstract class HangingSignChunkMixin {
    // Vanilla 26.3 bakes the board and chains into terrain. Keep the block entity
    // and fluid pass intact, but let the sign renderer draw this model dynamically.
    @WrapOperation(method = "compile", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;getRenderShape()Lnet/minecraft/world/level/block/RenderShape;"))
    private RenderShape wind$deferHangingSign(BlockState state, Operation<RenderShape> original) {
        return state.getBlock() instanceof HangingSignBlock ? RenderShape.INVISIBLE : original.call(state);
    }
}
