package com.marrybye.aquaacrobatics.mixins.early.minecraft;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.marrybye.aquaacrobatics.common.fluid.FluidlogManager;
import com.marrybye.aquaacrobatics.config.ConfigHandler;

@Mixin(BlockLiquid.class)
public abstract class BlockLiquidMixin extends Block {

    public BlockLiquidMixin(Material p_i45394_1_) {
        super(p_i45394_1_);
    }

    @Override
    public int getLightOpacity(IBlockAccess world, int x, int y, int z) {
        if (ConfigHandler.BlocksConfig.brighterWater && this.getMaterial() == Material.water) return 1;
        else return super.getLightOpacity(world, x, y, z);
    }

    /**
     * Makes the vanilla liquid algorithm see the water stored inside fences, slabs and stairs as a liquid level.
     */
    @Inject(method = "func_149804_e", require = 0, at = @At("HEAD"), cancellable = true)
    private void aqua$waterloggedLevel(World world, int x, int y, int z, CallbackInfoReturnable<Integer> cir) {
        if (getMaterial() != Material.water) return;
        Block block = world.getBlock(x, y, z);
        if (block.getMaterial() == Material.water) {
            // Water plants and bubble columns are source cells too; their metadata is an age, not a liquid level.
            if (!(block instanceof BlockLiquid)) cir.setReturnValue(0);
            return;
        }
        int level = FluidlogManager.getWaterLevel(world, x, y, z);
        if (level >= 0) cir.setReturnValue(level);
    }

    @Inject(method = "getEffectiveFlowDecay", require = 0, at = @At("HEAD"), cancellable = true)
    private void aqua$waterloggedEffectiveLevel(IBlockAccess access, int x, int y, int z,
        CallbackInfoReturnable<Integer> cir) {
        if (getMaterial() != Material.water) return;
        Block block = access.getBlock(x, y, z);
        if (block.getMaterial() == Material.water) {
            if (!(block instanceof BlockLiquid)) cir.setReturnValue(0);
            return;
        }
        int level = FluidlogManager.getWaterLevel(access, x, y, z);
        if (level >= 0) cir.setReturnValue(level >= 8 ? 0 : level);
    }

    /**
     * The vanilla flow vector reads block metadata, which belongs to the fence or slab, not to the water. Compute the
     * vector from the stored liquid level instead.
     */
    @Inject(method = "getFlowVector", require = 0, at = @At("HEAD"), cancellable = true)
    private void aqua$waterloggedFlowVector(IBlockAccess access, int x, int y, int z,
        CallbackInfoReturnable<Vec3> cir) {
        if (getMaterial() != Material.water) return;
        if (access.getBlock(x, y, z)
            .getMaterial() == Material.water) return;
        if (FluidlogManager.getWaterLevel(access, x, y, z) >= 0) {
            cir.setReturnValue(FluidlogManager.getFlowVector(access, x, y, z));
        }
    }
}
