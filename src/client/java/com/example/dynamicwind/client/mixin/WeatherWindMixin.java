package com.example.dynamicwind.client.mixin;

import com.example.dynamicwind.WindField;
import com.example.dynamicwind.client.WindWeather;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.client.renderer.WeatherEffectRenderer.ColumnInstance;
import net.minecraft.client.renderer.state.level.WeatherRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WeatherEffectRenderer.class)
abstract class WeatherWindMixin {
    @Unique private float wind$slopeX, wind$slopeZ;

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void wind$weather(ClientLevel level, float partial, Vec3 eye, WeatherRenderState state, CallbackInfo ci) {
        wind$slopeX = wind$slopeZ = 0;
        if (level.dimension() != Level.OVERWORLD || state.intensity <= 0) return;
        if (WindWeather.replaceSnow()) state.snowColumns.clear();
        if (state.rainColumns.isEmpty() || !WindWeather.rainEnabled()) return;
        var air = WindField.forecast(level, BlockPos.containing(eye), 0);
        float storm = level.getThunderLevel(partial);
        double scale = Math.min(0.23 + storm * 0.06, 5.5 / Math.max(1, air.speed()));
        wind$slopeX = (float) (air.x() * scale);
        wind$slopeZ = (float) (air.z() * scale);

        // Add an offset second layer on a stable subset of rainy columns as thunder builds.
        if (storm <= 0) return;
        int count = state.rainColumns.size();
        for (int i = 0; i < count; i++) {
            var c = state.rainColumns.get(i);
            if (((c.x() * 37 + c.z() * 103) & 255) < 144 * storm) {
                state.rainColumns.add(new ColumnInstance(c.x(), c.z(), c.bottomY(), c.topY(),
                    c.uOffset() + 0.47f, c.vOffset() + 0.31f, c.lightCoords()));
            }
        }
    }

    // Keep each column's bottom at the original impact point on the terrain.
    @WrapOperation(method = "prepareInstances", at = @At(value = "INVOKE",
        target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;addVertex(FFF)Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
    private VertexConsumer wind$angle(VertexConsumer vertices, float x, float y, float z,
            Operation<VertexConsumer> original, @Local ColumnInstance column,
            @Local(argsOnly = true) Vec3 eye, @Local(argsOnly = true, ordinal = 0) float opacity) {
        // Vanilla passes 1 for rain and 0.8 for snow.
        if (opacity == 1 && (wind$slopeX != 0 || wind$slopeZ != 0)) {
            float height = (float) (y + eye.y - column.bottomY());
            x -= height * wind$slopeX;
            z -= height * wind$slopeZ;
        }
        return original.call(vertices, x, y, z);
    }
}
