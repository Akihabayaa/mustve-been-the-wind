package com.example.dynamicwind.client.mixin;

import com.example.dynamicwind.client.WindParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.FallingLeavesParticle;
import net.minecraft.client.particle.FallingParticle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FallingParticle.class)
abstract class FallingParticleMixin extends SingleQuadParticle implements WindParticles.Carried {
    @Unique private WindParticles.Motion wind$path;
    @Unique private double wind$driftX, wind$driftZ;

    protected FallingParticleMixin(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
        super(level, x, y, z, sprite);
    }

    @Override
    public void wind$carry(WindParticles.Motion path) {
        wind$path = path;
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void wind$moveLeaves(CallbackInfo ci) {
        if (wind$path == null) {
            if ((Object) this instanceof FallingLeavesParticle) {
                var wind = WindParticles.leafWind(level, x, y, z);
                // Replace just our previous contribution. Vanilla keeps its swirl and gravity.
                double scale = 0.017 / Math.max(1, wind.speed() / 16);
                double dx = (wind.x() * scale - wind$driftX) * 0.13;
                double dz = (wind.z() * scale - wind$driftZ) * 0.13;
                xd += dx;
                zd += dz;
                wind$driftX += dx;
                wind$driftZ += dz;
            }
            return;
        }
        ci.cancel();
        if (onGround || ++age >= wind$path.duration()) {
            remove();
            return;
        }
        xo = x;
        yo = y;
        zo = z;
        oRoll = roll;
        roll += 0.14f;
        var next = wind$path.position(age);
        move(next.x - x, next.y - y, next.z - z);
        if (Math.abs(next.x - x) + Math.abs(next.z - z) > 0.1) remove();
    }
}
