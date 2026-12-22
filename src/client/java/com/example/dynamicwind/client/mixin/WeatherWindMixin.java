package com.example.dynamicwind.client.mixin;

import com.example.dynamicwind.WindField;
import com.example.dynamicwind.client.WeatherOptions;
import com.example.dynamicwind.client.WeatherOptions.Effect;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ParticleStatus;
import java.util.IdentityHashMap;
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

    @Unique private final IdentityHashMap<ColumnInstance, WeatherOptions.Style> wind$styles = new IdentityHashMap<>();

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void wind$weather(ClientLevel level, float partial, Vec3 eye, WeatherRenderState state, CallbackInfo ci) {
        wind$styles.clear();
        if (level.dimension() != Level.OVERWORLD || state.intensity <= 0) return;
        var options = WeatherOptions.current();
        float storm = level.getThunderLevel(partial);
        boolean thunder = storm >= 0.5f;
        var pos = new BlockPos.MutableBlockPos();
        int y = (int) Math.floor(eye.y);
        if (Minecraft.getInstance().options.particles().get() != ParticleStatus.MINIMAL) {
            state.snowColumns.removeIf(c -> options.at(level, pos.set(c.x(), y, c.z()), thunder, Effect.SNOW).enabled());
        }
        if (state.rainColumns.isEmpty()) return;
        var air = WindField.forecast(level, BlockPos.containing(eye), 0);
        double scale = Math.min(0.23 + storm * 0.06, 5.5 / Math.max(1, air.speed()));
        wind$slopeX = (float) (air.x() * scale);
        wind$slopeZ = (float) (air.z() * scale);

        // A stable spatial threshold prevents rain columns flickering between frames.
        var rain = state.rainColumns;
        int original = rain.size();
        for (int i = 0; i < original; i++) {
            var c = rain.get(i);
            var style = options.at(level, pos.set(c.x(), y, c.z()), thunder, Effect.RAIN);
            if (!style.enabled()) continue;
            double count = style.density() * 0.01 * (1 + 0.56 * storm);
            int hash = c.x() * 0x1f1f1f1f ^ c.z() * 0x7feb352d;
            double fraction = ((hash ^ (hash >>> 16)) & 65535) / 65536.0;
            if (fraction >= count) {
                rain.set(i, null);
                continue;
            }
            wind$styles.put(c, style);
            for (int n = 1; n + fraction < count; n++) {
                var copy = new ColumnInstance(c.x(), c.z(), c.bottomY(), c.topY(),
                    c.uOffset() + 0.47f * n, c.vOffset() + 0.31f * n, c.lightCoords());
                rain.add(copy);
                wind$styles.put(copy, style);
            }
        }
        rain.removeIf(java.util.Objects::isNull);
    }

    // Keep each column's bottom at the original impact point on the terrain.
    @WrapOperation(method = "prepareInstances", at = @At(value = "INVOKE",
        target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;addVertex(FFF)Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
    private VertexConsumer wind$angle(VertexConsumer vertices, float x, float y, float z,
            Operation<VertexConsumer> original, @Local ColumnInstance column,
            @Local(argsOnly = true) Vec3 eye) {
        var style = wind$styles.get(column);
        if (style != null) {
            float width = style.size() * 0.01f;
            float cx = (float) (column.x() + 0.5 - eye.x);
            float cz = (float) (column.z() + 0.5 - eye.z);
            x = cx + (x - cx) * width;
            z = cz + (z - cz) * width;
            float height = (float) (y + eye.y - column.bottomY());
            x -= height * wind$slopeX;
            z -= height * wind$slopeZ;
        }
        return original.call(vertices, x, y, z);
    }
}
