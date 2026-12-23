package com.example.dynamicwind.client.mixin;

import com.example.dynamicwind.MustVeBeenTheWind;
import com.example.dynamicwind.client.WindSettings;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

/** Publish optional uniforms when Iris builds a pack, leaving its terrain program intact. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.uniforms.CommonUniforms", remap = false)
abstract class IrisWindMixin {
    @Inject(method = "addNonDynamicUniforms", at = @At("TAIL"), require = 0)
    private static void wind$uniforms(@Coerce Object holder, @Coerce Object ids, @Coerce Object directives,
                                     @Coerce Object notifier, CallbackInfo ci) {
        try {
            // Resolve the optional API at pack creation only. Frame updates use ordinary suppliers.
            var type = Class.forName("net.irisshaders.iris.gl.uniform.UniformHolder");
            var frequency = Class.forName("net.irisshaders.iris.gl.uniform.UniformUpdateFrequency");
            var update = frequency.getField("PER_FRAME").get(null);
            var register = type.getMethod("uniform4f", frequency, String.class, Supplier.class);
            register.invoke(holder, update, "mbtwWind", (Supplier<Vector4f>) WindSettings.INSTANCE::packWind);
            register.invoke(holder, update, "mbtwPlants", (Supplier<Vector4f>) WindSettings.INSTANCE::packPlants);
        } catch (ReflectiveOperationException e) {
            MustVeBeenTheWind.LOGGER.warn("Iris wind uniforms unavailable", e);
        }
    }
}
