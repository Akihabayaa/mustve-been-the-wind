package com.example.dynamicwind.mixin;

import com.example.dynamicwind.GameplayWind;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ThrowableProjectile.class)
abstract class ThrownWindMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void wind$drift(CallbackInfo ci) {
        GameplayWind.deflect((ThrowableProjectile) (Object) this);
    }
}
