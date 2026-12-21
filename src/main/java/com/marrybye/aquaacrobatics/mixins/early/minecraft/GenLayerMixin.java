package com.marrybye.aquaacrobatics.mixins.early.minecraft;

import net.minecraft.world.WorldType;
import net.minecraft.world.gen.layer.GenLayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.marrybye.aquaacrobatics.common.world.AquaBiomes;
import com.marrybye.aquaacrobatics.common.world.GenLayerAquaOceans;
import com.marrybye.aquaacrobatics.config.ConfigHandler;

@Mixin(GenLayer.class)
public class GenLayerMixin {

    @Inject(method = "initializeAllBiomeGenerators", at = @At("RETURN"), cancellable = true)
    private static void aqua$replaceOceans(long seed, WorldType type, CallbackInfoReturnable<GenLayer[]> callback) {
        if (!AquaBiomes.isInitialised()) return;
        if (!ConfigHandler.OceanConfig.generateOceans && !ConfigHandler.OceanConfig.generateMangroveSwamps) return;
        GenLayer[] layers = callback.getReturnValue();
        if (layers == null || layers.length < 3) return;
        callback.setReturnValue(GenLayerAquaOceans.apply(seed, layers));
    }
}
