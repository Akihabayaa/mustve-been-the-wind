package com.example.dynamicwind.client.mixin;

import com.example.dynamicwind.MustVeBeenTheWind;
import com.example.dynamicwind.client.WindSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.player.PlayerSkin;
import com.example.dynamicwind.Wind;
import com.example.dynamicwind.WindField;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
abstract class CapeMixin {
    @Inject(method = "extractCapeState", at = @At("TAIL"))
    private void wind$flutter(Avatar avatar, AvatarRenderState state, float partialTick, CallbackInfo ci) {
        if (WindSettings.INSTANCE.testCape && avatar == Minecraft.getInstance().player) {
            PlayerSkin skin = state.skin;
            var cape = new ClientAsset.ResourceTexture(MustVeBeenTheWind.id("test_cape"));
            state.skin = new PlayerSkin(skin.body(), cape, skin.elytra(), skin.model(), skin.secure());
            state.showCape = true;
        }
        if (!state.showCape || WindSettings.capeSwing() == 0) return;
        Wind wind = WindField.at(avatar, partialTick);
        double yaw = Math.toRadians(state.bodyRot);
        double back = wind.x() * Math.sin(yaw) - wind.z() * Math.cos(yaw);
        double side = wind.x() * Math.cos(yaw) + wind.z() * Math.sin(yaw);
        double flutter = Math.sin((avatar.tickCount + partialTick) * 0.37);
        // Bound cloth rotation in a storm even when a strong lane crosses a mountain.
        double scale = WindSettings.capeSwing() / Math.max(1, wind.speed() / 24);
        state.capeLean += (float) (Math.max(0, back) * scale * 30);
        state.capeLean2 -= (float) (side * scale * (24 + 4 * flutter));
        state.capeFlap += (float) (Math.hypot(wind.x(), wind.z()) * scale * (5 + 3 * flutter));
    }
}
