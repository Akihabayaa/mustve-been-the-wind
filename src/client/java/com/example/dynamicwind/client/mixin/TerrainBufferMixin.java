package com.example.dynamicwind.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import net.minecraft.client.renderer.DynamicGpuData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(DynamicGpuData.class)
abstract class TerrainBufferMixin {
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE",
        target = "Lcom/mojang/blaze3d/buffers/Std140SizeCalculator;putIVec2()Lcom/mojang/blaze3d/buffers/Std140SizeCalculator;"))
    private static Std140SizeCalculator wind$size(Std140SizeCalculator size) {
        return size.putVec2().putVec4().putVec4().putVec4();
    }
}
