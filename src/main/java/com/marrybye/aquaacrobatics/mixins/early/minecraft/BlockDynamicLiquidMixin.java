package com.marrybye.aquaacrobatics.mixins.early.minecraft;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDynamicLiquid;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.marrybye.aquaacrobatics.common.fluid.FluidlogManager;

@Mixin(BlockDynamicLiquid.class)
public abstract class BlockDynamicLiquidMixin extends BlockLiquid {

    @Unique
    private static final ThreadLocal<Boolean> aqua$drainingWaterlog = ThreadLocal.withInitial(() -> Boolean.FALSE);

    protected BlockDynamicLiquidMixin(Material material) {
        super(material);
    }

    @Inject(method = "updateTick", at = @At("HEAD"))
    private void aqua$resetDraining(World world, int x, int y, int z, Random random, CallbackInfo ci) {
        aqua$drainingWaterlog.set(Boolean.FALSE);
    }

    @Inject(method = "updateTick", at = @At("RETURN"))
    private void aqua$clearDraining(World world, int x, int y, int z, Random random, CallbackInfo ci) {
        aqua$drainingWaterlog.set(Boolean.FALSE);
    }

    /**
     * A liquid block would be placed into the target cell. For fences, slabs and stairs the water has to live beside
     * the block instead, at the exact liquid level the vanilla algorithm computed.
     */
    @Inject(method = "func_149813_h", at = @At("HEAD"), cancellable = true)
    private void aqua$waterlogFlow(World world, int x, int y, int z, int meta, CallbackInfo ci) {
        if (getMaterial() != Material.water) return;
        // After a waterlogged cell has drained, the vanilla method still tries to push a level 7 block into the cell
        // below. That would recreate water under a fence that has just become dry.
        if (Boolean.TRUE.equals(aqua$drainingWaterlog.get())) {
            ci.cancel();
            return;
        }
        if (FluidlogManager.onWaterFlow(world, x, y, z, meta)) ci.cancel();
    }

    /**
     * Waterloggable blocks do not block the liquid path. Water can therefore flow into them and continue on the
     * other side instead of stopping at the fence.
     */
    @Inject(method = "func_149807_p", at = @At("HEAD"), cancellable = true)
    private void aqua$allowFlowThrough(World world, int x, int y, int z, CallbackInfoReturnable<Boolean> cir) {
        if (getMaterial() != Material.water || !FluidlogManager.enabled()) return;
        if (FluidlogManager.isFluidloggable(world.getBlock(x, y, z))) cir.setReturnValue(false);
    }

    /**
     * A cell that already contains water is updated by its own tick, exactly like a normal liquid block. Do not let a
     * neighbour overwrite it with a weaker level.
     */
    @Inject(method = "func_149809_q", at = @At("HEAD"), cancellable = true)
    private void aqua$canFlowIntoWaterlogged(World world, int x, int y, int z, CallbackInfoReturnable<Boolean> cir) {
        if (getMaterial() != Material.water || !FluidlogManager.enabled()) return;
        Block block = world.getBlock(x, y, z);
        if (!FluidlogManager.isFluidloggable(block)) return;
        cir.setReturnValue(!FluidlogManager.isWaterlogged(world, x, y, z));
    }

    /**
     * The vanilla liquid would turn itself into a static water block. In a waterloggable cell the water stays in the
     * cell and is ticked by {@link FluidlogManager} instead.
     */
    @Inject(method = "func_149811_n", at = @At("HEAD"), cancellable = true)
    private void aqua$keepWaterloggedBlock(World world, int x, int y, int z, CallbackInfo ci) {
        if (getMaterial() == Material.water && world.getBlock(x, y, z)
            .getMaterial() != Material.water && FluidlogManager.isWaterlogged(world, x, y, z)) ci.cancel();
    }

    /**
     * The dynamic liquid writes its new level into block metadata. The metadata of a fence or slab belongs to the
     * block, so write it into the fluid log instead.
     */
    @WrapOperation(
        method = "updateTick",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;setBlockMetadataWithNotify(IIIII)Z"))
    private boolean aqua$setWaterloggedLevel(World world, int x, int y, int z, int meta, int flags,
        Operation<Boolean> original) {
        if (getMaterial() == Material.water && world.getBlock(x, y, z)
            .getMaterial() != Material.water && FluidlogManager.isWaterlogged(world, x, y, z)) {
            FluidlogManager.setWaterLevel(world, x, y, z, meta);
            return true;
        }
        return original.call(world, x, y, z, meta, flags);
    }

    /**
     * When a flowing waterlogged cell drains, remove the water but keep the fence or slab in place.
     */
    @WrapOperation(
        method = "updateTick",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;setBlockToAir(III)Z"))
    private boolean aqua$drainWaterloggedBlock(World world, int x, int y, int z, Operation<Boolean> original) {
        if (getMaterial() == Material.water && world.getBlock(x, y, z)
            .getMaterial() != Material.water && FluidlogManager.isWaterlogged(world, x, y, z)) {
            FluidlogManager.setWaterLevel(world, x, y, z, -1);
            aqua$drainingWaterlog.set(Boolean.TRUE);
            return true;
        }
        return original.call(world, x, y, z);
    }
}
