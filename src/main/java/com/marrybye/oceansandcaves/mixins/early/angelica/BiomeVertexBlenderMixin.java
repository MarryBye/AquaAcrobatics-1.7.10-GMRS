package com.marrybye.oceansandcaves.mixins.early.angelica;

import net.minecraft.world.IBlockAccess;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.marrybye.oceansandcaves.client.SulfurWater;
import com.marrybye.oceansandcaves.config.ConfigHandler;

/**
 * Angelica answers {@code colorMultiplier} of water from its own biome blend and colours every vertex again later. Only
 * biomes count there, so sulfur water had the colour of the land above it and the old water colours had no effect.
 */
@Pseudo
@Mixin(targets = "com.gtnewhorizons.angelica.rendering.celeritas.BiomeVertexBlender", remap = false)
public class BiomeVertexBlenderMixin {

    /** The value that lets the block compute its own colour. */
    @Unique
    private static final long aqua$NOT_BLENDED = -1L;

    @Inject(method = "smoothColor", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void aqua$keepOwnWaterColor(IBlockAccess world, @Coerce Object type, int x, int y, int z,
        CallbackInfoReturnable<Long> cir) {
        if (!"WATER".equals(((Enum<?>) type).name())) return;
        if (!ConfigHandler.BlocksConfig.newWaterColors || SulfurWater.isTinted(x, y, z)) {
            cir.setReturnValue(aqua$NOT_BLENDED);
        }
    }
}
