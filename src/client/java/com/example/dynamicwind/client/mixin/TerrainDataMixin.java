package com.example.dynamicwind.client.mixin;

import com.example.dynamicwind.client.WindSettings;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.buffers.Std140Builder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.client.renderer.DynamicGpuData$TerrainTransform")
abstract class TerrainDataMixin {
    @ModifyExpressionValue(method = "write", at = @At(value = "INVOKE",
        target = "Lcom/mojang/blaze3d/buffers/Std140Builder;putIVec2(II)Lcom/mojang/blaze3d/buffers/Std140Builder;"))
    private Std140Builder wind$write(Std140Builder data) {
        WindSettings.INSTANCE.writeTerrain(data);
        return data;
    }
}
