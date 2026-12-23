package com.example.dynamicwind.client.mixin;

import com.example.dynamicwind.Wind;
import com.example.dynamicwind.WindField;
import com.example.dynamicwind.client.WindSettings;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.datafixers.util.Pair;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.AbstractSignRenderer;
import net.minecraft.client.renderer.blockentity.state.HangingSignRenderState;
import net.minecraft.client.renderer.blockentity.state.SignRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSignRenderer.class)
abstract class HangingSignWindMixin {
    @Unique
    private static final RenderStateDataKey<Pair<MovingBlockRenderState, Quaternionf>> WIND_SIGN =
        RenderStateDataKey.create();

    @Inject(method = "extractRenderState(Lnet/minecraft/world/level/block/entity/SignBlockEntity;Lnet/minecraft/client/renderer/blockentity/state/SignRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V",
        at = @At("TAIL"))
    private void wind$extract(SignBlockEntity sign, SignRenderState state, float partialTick, Vec3 camera,
                              ModelFeatureRenderer.CrumblingOverlay overlay, CallbackInfo ci) {
        if (!(state instanceof HangingSignRenderState) || !(sign.getLevel() instanceof ClientLevel level)) return;
        BlockPos pos = sign.getBlockPos();
        MovingBlockRenderState model = new MovingBlockRenderState();
        model.randomSeedPos = pos;
        model.blockPos = pos;
        model.blockState = sign.getBlockState();
        model.biome = level.getBiome(pos);
        model.lightEngine = level.getLightEngine();
        model.cardinalLighting = level.cardinalLighting();
        ((FabricRenderState) state).setData(WIND_SIGN, Pair.of(model, wind$rotation(level, pos, model.blockState, partialTick)));
    }

    @Unique
    private static Quaternionf wind$rotation(ClientLevel level, BlockPos pos, BlockState block, float partialTick) {
        Quaternionf result = new Quaternionf();
        double gain = WindSettings.signSwing();
        // The beam above a ceiling sign blocks direct sky even outdoors.
        if (gain <= 0 || level.getBrightness(LightLayer.SKY, pos) < 10 || !block.getFluidState().isEmpty()) return result;
        Wind wind = WindField.forecast(level, pos, 0);
        double gust = Math.clamp((wind.speed() - 6) / 17, 0, 1);
        if (gust == 0) return result;
        double yaw = Math.toRadians(block.getBlock() instanceof WallHangingSignBlock
            ? block.getValue(WallHangingSignBlock.FACING).toYRot()
            : RotationSegment.convertToDegrees(block.getValue(CeilingHangingSignBlock.ROTATION)));
        double sin = Math.sin(yaw), cos = Math.cos(yaw);
        double pressure = wind.z() * cos - wind.x() * sin;
        double time = level.getGameTime() + (double) partialTick;
        double phase = pos.getX() * 0.23 + pos.getZ() * 0.19;
        double swing = 0.18 + 0.15 * Math.sin(time * 0.19 + phase) + 0.049 * Math.cos(time * 0.31 - phase);
        float tilt = (float) (-Math.tanh(pressure) * swing * gust * gain);
        return result.rotationAxis(tilt, (float) cos, 0, (float) sin);
    }

    @WrapMethod(method = "submit(Lnet/minecraft/client/renderer/blockentity/state/SignRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V")
    private void wind$submit(SignRenderState state, PoseStack pose, SubmitNodeCollector collector,
                             CameraRenderState camera, Operation<Void> original) {
        var sign = ((FabricRenderState) state).getData(WIND_SIGN);
        if (sign == null) {
            original.call(state, pose, collector, camera);
            return;
        }
        pose.pushPose();
        try {
            // Rotate the baked block and both text faces around one top hinge.
            pose.translate(0.5f, 0.9375f, 0.5f);
            pose.rotate(sign.getSecond());
            pose.translate(-0.5f, -0.9375f, -0.5f);
            collector.submitMovingBlock(pose, sign.getFirst(), 0);
            original.call(state, pose, collector, camera);
        } finally {
            pose.popPose();
        }
    }
}
