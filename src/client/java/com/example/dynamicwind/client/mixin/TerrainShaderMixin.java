package com.example.dynamicwind.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ShaderManager.class)
abstract class TerrainShaderMixin {
    @ModifyExpressionValue(method = "loadShader", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/packs/resources/Resource;readAllAsString()Ljava/lang/String;"))
    private static String wind$bendPlants(String source, Identifier file) {
        if (!file.toString().equals("minecraft:shaders/core/terrain.vsh")) return source;
        String anchor = "gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);";
        if (!source.contains("vec3 pos = Position + (ChunkPosition - CameraBlockPos) + CameraOffset;")
                || !source.contains("in vec4 Color;")) return source;
        return source.replace(anchor, """
            int windTag = int(round(Color.a * 255.0));
            if (windTag == 254 || windTag == 253) {
                vec3 p = Position + vec3(ChunkPosition);
                float phase = GameTime * 6.2831853;
                float angle = phase * 2.0 + 0.8 * sin(phase * 7.0 + p.z / 600.0)
                    + 0.55 * cos(p.x / 440.0 - phase * 4.0);
                float gust = 0.80 + 0.18 * sin(phase * 48.0 - p.x / 35.0)
                    + 0.12 * cos(phase * 83.0 + p.z / 28.0);
                float wave = 0.68 + 0.32 * sin(611.0 * phase - dot(p, vec3(0.41, 0.69, 0.28)));
                float heightScale = clamp(0.65 + (p.y - 63.0) / 190.0, 0.25, 1.45);
                pos.xz += vec2(cos(angle), sin(angle)) * gust * wave * heightScale
                    * (windTag == 254 ? 0.145 : 0.065);
            }
            """ + anchor);
    }
}
