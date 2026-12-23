package com.example.dynamicwind.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ShaderManager.class)
abstract class TerrainShaderMixin {
    @ModifyExpressionValue(method = "loadInclude", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/packs/resources/Resource;readAllAsString()Ljava/lang/String;"))
    private static String wind$terrainUniform(String source, Identifier file) {
        if (!file.getPath().endsWith("terrainglobals.glsl")) return source;
        return source.replace("ivec2 TextureSize;", """
            ivec2 TextureSize;
                vec2 WindVelocity;
                vec4 PlantStrength;
                vec4 BlockStrength;
            #define DYNAMIC_WIND
            """);
    }

    @ModifyExpressionValue(method = "loadShader", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/packs/resources/Resource;readAllAsString()Ljava/lang/String;"))
    private static String wind$bendPlants(String source, Identifier file) {
        if (!file.toString().equals("minecraft:shaders/core/terrain.vsh")) return source;
        String anchor = "gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);";
        if (!source.contains("vec3 pos = Position + (ChunkPosition - CameraBlockPos) + CameraOffset;")
                || !source.contains("in vec4 Color;")) return source;
        return source.replace(anchor, """
            #ifdef DYNAMIC_WIND
            int windTag = int(round(Color.a * 255.0));
            if (windTag >= 248 && windTag <= 254) {
                vec3 p = Position + vec3(ChunkPosition);
                float phase = GameTime * 6.2831853;
                float speed = length(WindVelocity);
                vec2 dir = WindVelocity / max(0.001, speed);
                if (windTag == 252) {
                    // Keep the chain attached by rotating all faces around its upper end.
                    vec3 pivot = floor(p - vec3(0, 0.01, 0)) + vec3(0.5, 1.0, 0.5);
                    vec3 d = p - pivot;
                    float t = phase * 697.0 + dot(pivot.xz, vec2(0.81, 0.37));
                    float a = BlockStrength.x * smoothstep(0.6, 2.5, speed)
                        * (0.068 + 0.105 * sin(t) + 0.022 * sin(t * 2.0));
                    float along = dot(d.xz, dir);
                    pos.xz += dir * (along * (cos(a) - 1.0) - d.y * sin(a));
                    pos.y += along * sin(a) + d.y * (cos(a) - 1.0);
                } else if (windTag == 250 || windTag == 251) {
                    float ripple = sin(phase * 482.0 - dot(p, vec3(1.7, 0.8, 1.1)));
                    pos.xz += dir * BlockStrength.y * smoothstep(0.25, 2.0, speed)
                        * (0.017 + 0.015 * ripple) * (windTag == 250 ? 0.35 : 1.0);
                } else {
                    float weight = windTag == 254 ? 0.145 * PlantStrength.x :
                        windTag == 253 ? 0.065 * PlantStrength.y :
                        (windTag == 249 ? 0.075 : 0.16) * PlantStrength.z;
                    float travel = dot(p.xz, dir);
                    float swell = sin(phase * 411.0 - 0.42 * travel + 0.35 * sin(dot(p.xz, vec2(0.13, 0.17))));
                    float flutter = sin(phase * 823.0 - dot(p, vec3(1.61, 0.69, 1.28)));
                    float bend = 0.63 + 0.13 * flutter + 0.35 * PlantStrength.w * swell;
                    pos.xz += dir * weight * min(1.4, speed * 0.85) * bend;
                }
            }
            #endif
            """ + anchor);
    }
}
