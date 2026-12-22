package com.marrybye.oceansandcaves.mixins.early.minecraft.client;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCauldron;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.client.ForgeHooksClient;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.marrybye.oceansandcaves.biome.BiomeWaterFogColors;
import com.marrybye.oceansandcaves.client.render.FluidlogRenderState;
import com.marrybye.oceansandcaves.client.render.WaterCellRenderer;
import com.marrybye.oceansandcaves.client.render.WaterShaderCompat;
import com.marrybye.oceansandcaves.common.fluid.FluidlogManager;
import com.marrybye.oceansandcaves.config.ConfigHandler;

@Mixin(RenderBlocks.class)
public abstract class RenderBlocksMixin {

    @Shadow
    public IBlockAccess blockAccess;

    /**
     * Emits the water volume for underwater plants, bubble columns and waterlogged solid blocks directly into the
     * translucent chunk mesh with the vanilla water shader material id, so lighting, depth, waves and shader
     * reflections match normal water blocks.
     */
    @Inject(method = "renderBlockByRenderType", at = @At("HEAD"), cancellable = true)
    private void aqua$renderWaterCell(Block block, int x, int y, int z, CallbackInfoReturnable<Boolean> cir) {
        if (!WaterCellRenderer.isChunkRender(this.blockAccess)) return;
        int pass = ForgeHooksClient.getWorldRenderPass();

        // Underwater plants and bubble columns keep their cutout geometry in pass 0 (with alpha test and depth
        // writes) and only emit their water volume in pass 1. In pass 1 skip the cross geometry and draw the water
        // cell alone, so the translucent water surface blends over the already depth-tested plant at every angle
        // instead of depending on per-block draw order in the non-depth-writing translucent pass.
        if (WaterCellRenderer.shouldRenderWaterCell(block, this.blockAccess)) {
            if (pass != 1) return;
            FluidlogRenderState.clear();
            boolean rendered = false;
            if (ConfigHandler.FluidlogConfig.renderWater) {
                Tessellator tessellator = com.marrybye.oceansandcaves.client.render.TessellatorAccess.current();
                short previous = WaterShaderCompat.begin(tessellator);
                try {
                    rendered = WaterCellRenderer.render(tessellator, this.blockAccess, x, y, z);
                } finally {
                    WaterShaderCompat.end(tessellator, previous);
                }
            }
            cir.setReturnValue(rendered);
            return;
        }

        // Solid waterloggable blocks (fences, slabs, stairs, chests, ...) render their own solid geometry in pass 0
        // and only emit their waterlogged water volume in pass 1.
        if (pass == 1 && block.getRenderBlockPass() == 0
            && FluidlogManager.enabled()
            && FluidlogManager.isFluidloggable(block)) {
            if (FluidlogRenderState.isNaturalPass1(block)) {
                FluidlogRenderState.clear();
                return;
            }
            FluidlogRenderState.clear();
            boolean rendered = false;
            if (ConfigHandler.FluidlogConfig.renderWater
                && FluidlogManager.getWaterLevel(this.blockAccess, x, y, z) >= 0) {
                Tessellator tessellator = com.marrybye.oceansandcaves.client.render.TessellatorAccess.current();
                short previous = WaterShaderCompat.begin(tessellator);
                try {
                    rendered = WaterCellRenderer.render(tessellator, this.blockAccess, x, y, z);
                } finally {
                    WaterShaderCompat.end(tessellator, previous);
                }
            }
            cir.setReturnValue(rendered);
        }
    }

    /** Vanilla draws the water of a cauldron untinted, which would show the grey texture. */
    @Inject(
        method = "renderBlockCauldron",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/block/BlockLiquid;getLiquidIcon(Ljava/lang/String;)Lnet/minecraft/util/IIcon;"))
    private void aqua$tintCauldronWater(BlockCauldron cauldron, int x, int y, int z,
        CallbackInfoReturnable<Boolean> cir) {
        com.marrybye.oceansandcaves.client.render.TessellatorAccess.current()
            .setColorOpaque_I(
                ConfigHandler.BlocksConfig.newWaterColors
                    ? BiomeWaterFogColors.getBlendedWaterColor(this.blockAccess, x, y, z)
                    : BiomeWaterFogColors.LEGACY_WATER_COLOR);
    }

    /**
     * Vanilla reads liquid heights from the metadata of whatever block sits next to water. Kelp metadata is an age,
     * not a liquid level, so the water surface around it dips. Delegate water height to the shared water-cell rules
     * which keep liquid metadata for real liquids and use source height for plants and waterlogged blocks.
     */
    @Inject(method = "getLiquidHeight", at = @At("HEAD"), cancellable = true)
    private void aqua$getWaterHeight(int x, int y, int z, Material material, CallbackInfoReturnable<Float> cir) {
        if (material != Material.water || this.blockAccess == null) return;
        cir.setReturnValue(WaterCellRenderer.getWaterHeight(this.blockAccess, x, y, z));
    }
}
