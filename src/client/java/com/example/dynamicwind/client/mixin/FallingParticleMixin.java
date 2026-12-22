package com.example.dynamicwind.client.mixin;

import com.example.dynamicwind.client.WindParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.FallingLeavesParticle;
import net.minecraft.client.particle.FallingParticle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FallingParticle.class)
abstract class FallingParticleMixin extends SingleQuadParticle {
    protected FallingParticleMixin(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
        super(level, x, y, z, sprite);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void wind$moveLeaves(CallbackInfo ci) {
        if (!((Object) this instanceof FallingLeavesParticle)) return;
        double amount = WindParticles.leafInfluence();
        if (amount <= 0) return;
        var wind = WindParticles.leafWind(level, x, y, z);
        // Model units are 10 blocks/second. Approach the air speed in ticks while
        // keeping vanilla gravity, flutter, collision and removal logic intact.
        double response = Math.clamp(wind.speed() / 70, 0, 0.42) * amount;
        xd += (wind.x() * 0.5 * amount - xd) * response;
        zd += (wind.z() * 0.5 * amount - zd) * response;
    }
}
