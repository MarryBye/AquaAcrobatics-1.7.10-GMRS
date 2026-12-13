package com.marrybye.aquaacrobatics.mixins.early.minecraft.client;

import net.minecraft.block.Block;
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

import com.marrybye.aquaacrobatics.client.render.WaterCellRenderer;
import com.marrybye.aquaacrobatics.client.render.WaterShaderCompat;
import com.marrybye.aquaacrobatics.common.fluid.FluidlogManager;
import com.marrybye.aquaacrobatics.config.ConfigHandler;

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

        if (WaterCellRenderer.shouldRenderWaterCell(block, this.blockAccess)) {
            short previous = WaterShaderCompat.begin();
            try {
                WaterCellRenderer.render(Tessellator.instance, this.blockAccess, x, y, z);
            } finally {
                WaterShaderCompat.end(previous);
            }
            return;
        }

        // Solid waterloggable blocks (fences, slabs, stairs, chests, ...) render their own solid geometry in pass 0
        // and only emit their waterlogged water volume in pass 1.
        if (ForgeHooksClient.getWorldRenderPass() == 1 && block.getRenderBlockPass() == 0
            && FluidlogManager.enabled()
            && FluidlogManager.isFluidloggable(block)) {
            boolean rendered = false;
            if ((ConfigHandler.fluidlogConfig == null || ConfigHandler.fluidlogConfig.renderWater)
                && FluidlogManager.getWaterLevel(this.blockAccess, x, y, z) >= 0) {
                short previous = WaterShaderCompat.begin();
                try {
                    rendered = WaterCellRenderer.render(Tessellator.instance, this.blockAccess, x, y, z);
                } finally {
                    WaterShaderCompat.end(previous);
                }
            }
            cir.setReturnValue(rendered);
        }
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
