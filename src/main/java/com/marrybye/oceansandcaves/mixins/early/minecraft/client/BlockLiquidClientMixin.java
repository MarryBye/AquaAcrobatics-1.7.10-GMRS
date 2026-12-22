package com.marrybye.oceansandcaves.mixins.early.minecraft.client;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.world.IBlockAccess;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.marrybye.oceansandcaves.biome.BiomeWaterFogColors;
import com.marrybye.oceansandcaves.client.SulfurWater;
import com.marrybye.oceansandcaves.common.fluid.FluidlogManager;
import com.marrybye.oceansandcaves.config.ConfigHandler;

/**
 * The mod ships the 1.13+ grey water textures for both vanilla and modded renderers. When the old colour option is
 * selected, multiply them by the colour of the old blue texture so the old look is preserved.
 */
@Mixin(BlockLiquid.class)
public abstract class BlockLiquidClientMixin extends Block {

    /** Old water_still colour divided by the grey channel value of the new texture. */
    @Unique
    private static final int aqua$LEGACY_RED = 0x3B;
    @Unique
    private static final int aqua$LEGACY_GREEN = 0x77;
    @Unique
    private static final int aqua$LEGACY_BLUE = 0xFF;

    private BlockLiquidClientMixin(Material material) {
        super(material);
    }

    /** Colour of a water block that is drawn as an item. */
    @Override
    public int getRenderColor(int meta) {
        return this.getMaterial() == Material.water ? BiomeWaterFogColors.getItemWaterColor()
            : super.getRenderColor(meta);
    }

    @Inject(method = "colorMultiplier", at = @At("HEAD"), cancellable = true)
    private void aqua$blendedWaterColor(IBlockAccess world, int x, int y, int z, CallbackInfoReturnable<Integer> cir) {
        if (!ConfigHandler.BlocksConfig.newWaterColors) return;
        if (((BlockLiquid) (Object) this).getMaterial() != Material.water) return;
        cir.setReturnValue(SulfurWater.tint(BiomeWaterFogColors.getBlendedWaterColor(world, x, y, z), x, y, z));
    }

    @Inject(method = "colorMultiplier", at = @At("RETURN"), cancellable = true)
    private void aqua$legacyWaterTint(IBlockAccess world, int x, int y, int z, CallbackInfoReturnable<Integer> cir) {
        if (ConfigHandler.BlocksConfig.newWaterColors) return;
        if (((BlockLiquid) (Object) this).getMaterial() != Material.water) return;

        int color = cir.getReturnValue();
        int red = (((color >> 16) & 255) * aqua$LEGACY_RED) / 255;
        int green = (((color >> 8) & 255) * aqua$LEGACY_GREEN) / 255;
        int blue = ((color & 255) * aqua$LEGACY_BLUE) / 255;
        cir.setReturnValue((red << 16) | (green << 8) | blue);
    }

    /**
     * Keeps water surfaces from turning into walls inside water.
     *
     * <p>
     * 1.7.10 water has no notion of a water-filled neighbour: a water block next to a fence or slab sees a non-water
     * block and renders a face on that seam. In Java Edition the waterlogged cell holds the same fluid, so the face is
     * culled and the water volume stays continuous. That seam is the visible "water wall" around every waterlogged
     * block; the cell renders its own water volume instead. {@code shouldSideBeRendered} is client-only in 1.7.10,
     * so this injection must stay in a client-side mixin class or the dedicated server rejects it.
     */
    @Inject(method = "shouldSideBeRendered", require = 0, at = @At("HEAD"), cancellable = true)
    private void aqua$hideWaterFaces(IBlockAccess access, int x, int y, int z, int side,
        CallbackInfoReturnable<Boolean> cir) {
        if (((BlockLiquid) (Object) this).getMaterial() != Material.water) return;
        Material material = access.getBlock(x, y, z)
            .getMaterial();
        if (material == Material.ice || material == Material.packedIce) {
            cir.setReturnValue(false);
            return;
        }
        if (ConfigHandler.FluidlogConfig.renderWater && material != Material.water
            && material != Material.air
            && FluidlogManager.getWaterLevel(access, x, y, z) >= 0) {
            cir.setReturnValue(false);
        }
    }
}
