package com.example.dynamicwind.mixin;

import com.example.dynamicwind.GameplayWind;
import com.example.dynamicwind.Wind;
import com.example.dynamicwind.WindField;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FireBlock.class)
abstract class FireWindMixin {
    // Redirect a fraction of vanilla's upwind ember trials. Keep the original spread gate,
    // fire age, ignition odds, rain, biome, difficulty and placement logic in FireBlock.tick.
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/core/BlockPos$MutableBlockPos;setWithOffset(Lnet/minecraft/core/Vec3i;III)Lnet/minecraft/core/BlockPos$MutableBlockPos;"))
    private BlockPos.MutableBlockPos wind$ember(BlockPos.MutableBlockPos candidate, BlockState state,
            ServerLevel level, BlockPos source, RandomSource random, @Share("air") LocalRef<Wind> air) {
        if (!GameplayWind.fire()) return candidate;
        if (air.get() == null) {
            air.set(GameplayWind.allowed(level) ? WindField.at(level, source) : Wind.CALM);
        }
        Wind wind = air.get();
        double speed = wind.speed();
        if (speed < 4 || candidate.getY() < source.getY()) return candidate;
        double alignment = (candidate.getX() - source.getX()) * wind.x()
            + (candidate.getZ() - source.getZ()) * wind.z();
        if (alignment >= 0 || random.nextDouble() >= Math.min(0.7, speed / 42)) return candidate;

        int reach = speed >= 20 && random.nextBoolean() ? 3 : 2;
        double norm = Math.max(Math.abs(wind.x()), Math.abs(wind.z()));
        int dy = candidate.getY() - source.getY();
        var probe = new BlockPos.MutableBlockPos();
        for (int step = 1; step <= reach; step++) {
            probe.setWithOffset(source, (int) Math.round(step * wind.x() / norm),
                Math.round((float) dy * step / reach), (int) Math.round(step * wind.z() / norm));
            if (!level.getWorldBorder().isWithinBounds(probe) || level.isOutsideBuildHeight(probe)
                    || level.getChunkSource().getChunkNow(probe.getX() >> 4, probe.getZ() >> 4) == null
                    || !level.isEmptyBlock(probe)) return candidate;
        }
        if (level.canSpreadFireAround(probe)) candidate.set(probe);
        return candidate;
    }
}
