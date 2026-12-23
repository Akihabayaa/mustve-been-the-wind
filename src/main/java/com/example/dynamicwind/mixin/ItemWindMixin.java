package com.example.dynamicwind.mixin;

import com.example.dynamicwind.GameplayWind;
import com.example.dynamicwind.Wind;
import com.example.dynamicwind.WindField;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
abstract class ItemWindMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void wind$drift(CallbackInfo ci) {
        if (!GameplayWind.items()) return;
        var item = (ItemEntity) (Object) this;
        if (!(item.level() instanceof ServerLevel level) || !GameplayWind.allowed(level)
                || item.onGround() || item.noPhysics || item.isNoGravity() || item.isInLava()
                || item.isInWater() || item.getItem().isEmpty()) return;
        Wind wind = WindField.at(item, 0);
        if (wind == Wind.CALM) return;
        // Keep vanilla gravity and settling. Only lateral motion changes, with bounded acceleration.
        double factor = 0.006 / Math.max(1, wind.speed() / 25);
        item.setDeltaMovement(item.getDeltaMovement().add(wind.x() * factor, 0, wind.z() * factor));
        if ((item.tickCount & 3) == 0) item.needsSync = true;
    }
}
