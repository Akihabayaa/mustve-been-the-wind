package com.example.dynamicwind.client.mixin;

import com.example.dynamicwind.Wind;
import com.example.dynamicwind.WindField;
import com.example.dynamicwind.client.WindBiomes;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.CampfireSmokeParticle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CampfireSmokeParticle.class)
abstract class CampfireSmokeMixin extends SingleQuadParticle {
    @Unique private Wind wind$sample = Wind.CALM;
    @Unique private double wind$dx, wind$dz;

    protected CampfireSmokeMixin(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
        super(level, x, y, z, sprite);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void wind$drift(CallbackInfo ci) {
        if (!WindBiomes.smokeEnabled()) wind$sample = Wind.CALM;
        else if (age % 8 == 0) wind$sample = WindField.at(level, BlockPos.containing(x, y, z));
        // Let the hot plume climb first. Blend only the added component into vanilla's jitter.
        double scale = Math.min(1, age / 22.0) * 0.09 / Math.max(1, wind$sample.speed() / 26);
        double dx = (wind$sample.x() * scale - wind$dx) * 0.16;
        double dz = (wind$sample.z() * scale - wind$dz) * 0.16;
        xd += dx;
        zd += dz;
        wind$dx += dx;
        wind$dz += dz;
    }
}
