package com.example.dynamicwind.client.mixin;

import com.example.dynamicwind.client.WindSettings;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.buffers.Std140Builder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.UniformBufferManager$GlobalUniforms", remap = false)
abstract class SodiumUniformMixin {
    // Sodium 0.9.x reserves 256 bytes. Its last int ends at byte 200.
    @ModifyExpressionValue(method = "write", at = @At(value = "INVOKE",
        target = "Lcom/mojang/blaze3d/buffers/Std140Builder;putInt(I)Lcom/mojang/blaze3d/buffers/Std140Builder;"))
    private Std140Builder wind$write(Std140Builder data) {
        WindSettings.INSTANCE.writeTerrain(data, true);
        return data;
    }
}
