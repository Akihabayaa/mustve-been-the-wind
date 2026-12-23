package com.example.dynamicwind.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ShaderManager.class)
abstract class TerrainShaderMixin {
    @Unique private static final String WIND_FIELDS = """
            vec2 WindVelocity;
            vec4 PlantStrength;
            vec4 WindMotion;
            vec4 WindOrigin;
            #define DYNAMIC_WIND
            """;

    @ModifyExpressionValue(method = "loadInclude", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/packs/resources/Resource;readAllAsString()Ljava/lang/String;"))
    private static String wind$terrainUniform(String source, Identifier file) {
        String anchor = switch (file.toString()) {
            case "minecraft:shaders/include/terrainglobals.glsl" -> "ivec2 TextureSize;";
            case "sodium:shaders/include/globals.glsl" -> "bool u_UseRGSS;";
            default -> null;
        };
        return anchor == null ? source : source.replace(anchor, anchor + "\n" + WIND_FIELDS);
    }

    @ModifyExpressionValue(method = "loadShader", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/packs/resources/Resource;readAllAsString()Ljava/lang/String;"))
    private static String wind$bendPlants(String source, Identifier file) {
        boolean sodium = file.toString().equals("sodium:shaders/blocks/block_layer_opaque.vsh");
        if (!sodium && !file.toString().equals("minecraft:shaders/core/terrain.vsh")) return source;
        boolean packed = !sodium && source.contains("vec3 pos = vertexData.position +");
        String position = packed ? "vertexData.position" : "Position";
        String anchor = sodium ? "vec3 position = (_vert_position + translation) - u_CameraOffset;"
            : "vec3 pos = " + position + " + (ChunkPosition - CameraBlockPos) + CameraOffset;";
        if (!source.contains(anchor)) return source;
        String color = sodium ? "_vert_color" : packed ? "vertexData.color" : "Color";
        String point = sodium ? "_vert_position + translation" : position + " + vec3(ChunkPosition - CameraBlockPos)";
        // Work in camera-relative block coordinates. WindOrigin restores the phases
        // of the fixed spatial terms without evaluating large world positions in GLSL.
        String code = """
            #ifdef DYNAMIC_WIND
            int windTag = int(round(%s.a * 255.0));
            if (windTag == 248 || windTag == 249 || (windTag >= 252 && windTag <= 254)) {
                vec3 p = %s;
                vec3 offsetWind = vec3(0.0);
                float phase = WindMotion.z;
                float speed = length(WindVelocity);
                vec2 dir = WindVelocity / max(0.001, speed);
                if (windTag == 252) {
                    vec3 pivot = floor(p - vec3(0, 0.01, 0)) + vec3(0.5, 1.0, 0.5);
                    vec3 d = p - pivot;
                    float t = phase * 697.0 + dot(pivot.xz, vec2(0.81, 0.37)) + WindOrigin.x;
                    float a = WindMotion.x * smoothstep(0.6, 2.5, speed)
                        * (0.068 + 0.105 * sin(t) + 0.022 * sin(t * 2.0));
                    float along = dot(d.xz, dir);
                    offsetWind.xz = dir * (along * (cos(a) - 1.0) - d.y * sin(a));
                    offsetWind.y = along * sin(a) + d.y * (cos(a) - 1.0);
                } else {
                    float weight = windTag == 254 ? 0.145 * PlantStrength.x :
                        windTag == 253 ? 0.065 * PlantStrength.y :
                        (windTag == 249 ? 0.075 : 0.16) * PlantStrength.z;
                    float travel = WindMotion.y - 0.42 * dot(p.xz, dir);
                    float swell = sin(travel + 0.35 * sin(dot(p.xz, vec2(0.13, 0.17)) + WindOrigin.y));
                    float flutter = sin(phase * 823.0 - dot(p, vec3(1.61, 0.69, 1.28)) - WindOrigin.z);
                    float bend = 0.63 + 0.13 * flutter + 0.35 * PlantStrength.w * swell;
                    offsetWind.xz = dir * weight * min(1.4, speed * 0.85) * bend;
                }
                %s += offsetWind;
            }
            #endif
            """.formatted(color, point, sodium ? "position" : "pos");
        // Indigo 10 passes the vertex alpha through to the cutout test.
        // Restore opacity once the wind marker has been read.
        if (packed) code = code.replace("vec3 offsetWind =", "vertexData.color.a = 1.0;\nvec3 offsetWind =");
        return source.replace(anchor, anchor + "\n" + code);
    }
}
