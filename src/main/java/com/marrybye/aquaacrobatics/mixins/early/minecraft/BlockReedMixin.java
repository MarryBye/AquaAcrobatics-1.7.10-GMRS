package com.marrybye.aquaacrobatics.mixins.early.minecraft;

import net.minecraft.block.Block;
import net.minecraft.block.BlockReed;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.marrybye.aquaacrobatics.common.fluid.FluidlogManager;
import com.marrybye.aquaacrobatics.config.ConfigHandler;

@Mixin(BlockReed.class)
public abstract class BlockReedMixin {

    @Inject(method = "canPlaceBlockAt", at = @At("RETURN"), cancellable = true)
    private void aqua$allowWaterloggedHydration(World world, int x, int y, int z, CallbackInfoReturnable<Boolean> cir) {
        if (Boolean.TRUE.equals(cir.getReturnValue())) return;
        if (!ConfigHandler.FluidlogConfig.farmlandHydration || !FluidlogManager.enabled()) return;
        Block soil = world.getBlock(x, y - 1, z);
        if (soil != Blocks.grass && soil != Blocks.dirt && soil != Blocks.sand) return;
        if (FluidlogManager.isWaterlogged(world, x - 1, y - 1, z)
            || FluidlogManager.isWaterlogged(world, x + 1, y - 1, z)
            || FluidlogManager.isWaterlogged(world, x, y - 1, z - 1)
            || FluidlogManager.isWaterlogged(world, x, y - 1, z + 1)) {
            cir.setReturnValue(true);
        }
    }
}
