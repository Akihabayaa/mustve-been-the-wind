package com.example.dynamicwind.client.mixin;

import com.example.dynamicwind.Wind;
import com.example.dynamicwind.WindField;
import net.minecraft.client.renderer.blockentity.BannerRenderer;
import net.minecraft.client.renderer.blockentity.state.BannerRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BannerRenderer.class)
abstract class BannerWindMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/level/block/entity/BannerBlockEntity;Lnet/minecraft/client/renderer/blockentity/state/BannerRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V",
        at = @At("TAIL"))
    private void wind$extractFlag(BannerBlockEntity banner, BannerRenderState state, float partialTick,
                                  Vec3 camera, ModelFeatureRenderer.CrumblingOverlay overlay, CallbackInfo ci) {
        var level = banner.getLevel();
        double amount = com.example.dynamicwind.client.WindSettings.bannerSwing();
        if (level == null || amount == 0) return;
        Wind wind = WindField.at(level, banner.getBlockPos());
        if (wind.speed() < 0.01) return;

        var block = banner.getBlockState();
        boolean wall = state.attachmentType == BannerBlock.AttachmentType.WALL;
        double yaw = Math.toRadians(wall ? block.getValue(WallBannerBlock.FACING).toYRot()
            : RotationSegment.convertToDegrees(block.getValue(BannerBlock.ROTATION)));
        // Negative model X rotation lifts the cloth toward its painted face.
        double normal = wind.z() * Math.cos(yaw) - wind.x() * Math.sin(yaw);
        double phase = state.phase * Math.TAU;
        double ripple = 0.0314 * Math.cos(phase) + Math.min(1, wind.speed() / 15)
            * (0.079 * Math.sin(phase * 5) + 0.036 * Math.sin(phase * 9));
        double tilt = -0.0393 - 0.85 * Math.tanh(normal * 0.62) + ripple;
        tilt = Math.clamp(-0.0393 + amount * (tilt + 0.0393), -1.35, 1.35);
        if (wall) tilt = Math.min(-0.006, tilt);

        // The renderer queues the same Float for every cloth layer. Vanilla reserves
        // [0, 1] for its phase, so pass the final tilt outside that range without
        // storing per-banner data on a shared model or touching the support pole.
        state.phase = 3.0f + (float) tilt;
    }
}
