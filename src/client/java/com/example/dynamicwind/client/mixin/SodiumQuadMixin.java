package com.example.dynamicwind.client.mixin;

import com.example.dynamicwind.client.WindVertices;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.model.QuadViewImpl", remap = false)
abstract class SodiumQuadMixin implements WindVertices.Heights {
    @Shadow public abstract float sodium$getY(int index);

    @Override public float windY(int index) { return sodium$getY(index); }
}
