package com.example.dynamicwind.mixin;

import com.example.dynamicwind.GameplayWind;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractArrow.class)
abstract class ArrowWindMixin {
    @Shadow protected abstract boolean isInGround();

    @Inject(method = "tick", at = @At("HEAD"))
    private void wind$drift(CallbackInfo ci) {
        var arrow = (AbstractArrow) (Object) this;
        if (!isInGround() && !arrow.isNoPhysics()) GameplayWind.deflect(arrow);
    }
}
