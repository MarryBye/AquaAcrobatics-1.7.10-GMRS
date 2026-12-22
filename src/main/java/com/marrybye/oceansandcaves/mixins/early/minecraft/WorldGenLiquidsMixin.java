package com.marrybye.oceansandcaves.mixins.early.minecraft;

import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenLiquids;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;

/**
 * Springs start to flow on the next ticks, like 26.4 {@code SpringFeature}. Vanilla lets them run to the end inside the
 * population of the chunk, which is slow in large caves and can reach chunks that do not exist yet.
 */
@Mixin(WorldGenLiquids.class)
public class WorldGenLiquidsMixin {

    @WrapWithCondition(
        method = "generate",
        at = @At(value = "FIELD", target = "Lnet/minecraft/world/World;scheduledUpdatesAreImmediate:Z"),
        require = 0)
    private boolean aqua$flowLater(World world, boolean immediate) {
        return !immediate;
    }
}
