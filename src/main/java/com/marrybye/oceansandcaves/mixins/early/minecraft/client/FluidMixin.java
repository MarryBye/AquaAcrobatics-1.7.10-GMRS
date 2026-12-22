package com.marrybye.oceansandcaves.mixins.early.minecraft.client;

import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.marrybye.oceansandcaves.biome.BiomeWaterFogColors;

/** The water texture is grey, so tanks and other fluid displays need a tint to show blue water. */
@Mixin(value = Fluid.class, remap = false)
public abstract class FluidMixin {

    @Inject(method = "getColor()I", at = @At("HEAD"), cancellable = true)
    private void aqua$waterColor(CallbackInfoReturnable<Integer> cir) {
        if ((Object) this == FluidRegistry.WATER) cir.setReturnValue(BiomeWaterFogColors.getItemWaterColor());
    }
}
