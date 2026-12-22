package com.example.dynamicwind.client.mixin;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.object.banner.BannerFlagModel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BannerFlagModel.class)
abstract class BannerFlagMixin {
    @Shadow @Final private ModelPart flag;

    @Inject(method = "setupAnim(Ljava/lang/Float;)V", at = @At("TAIL"))
    private void wind$applyTilt(Float phase, CallbackInfo ci) {
        // Inventory previews and sheltered banners retain their vanilla phase.
        if (phase >= 1.99f && phase <= 4.01f) flag.xRot = phase - 3.0f;
    }
}
