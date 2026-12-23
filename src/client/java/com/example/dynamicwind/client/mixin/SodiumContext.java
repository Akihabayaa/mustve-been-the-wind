package com.example.dynamicwind.client.mixin;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.model.AbstractBlockRenderContext", remap = false)
public interface SodiumContext {
    @Accessor("state") BlockState wind$getState();
    @Accessor("level") BlockAndTintGetter wind$getLevel();
    @Accessor("pos") BlockPos wind$getPos();
}
