package com.example.dynamicwind.mixin;

import com.example.dynamicwind.Wind;
import com.example.dynamicwind.WindField;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
abstract class FlightMixin {
    @ModifyReturnValue(method = "updateFallFlyingMovement", at = @At("RETURN"))
    private Vec3 wind$glide(Vec3 velocity) {
        if (!((Object) this instanceof Player player)) return velocity;
        Wind wind = WindField.at(player, 0);
        if (wind == Wind.CALM) return velocity;
        double factor = wind.speedFactor(velocity.x, velocity.z);
        double lift = wind.lift() * Math.clamp(1 - velocity.y / 0.2, 0, 1);
        return new Vec3(velocity.x * factor, velocity.y + lift, velocity.z * factor);
    }
}
