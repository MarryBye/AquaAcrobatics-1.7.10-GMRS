package com.marrybye.aquaacrobatics.mixins.early.minecraft;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.marrybye.aquaacrobatics.common.fluid.FluidlogManager;

@Mixin(World.class)
public class WorldMixin {

    @Unique
    private int aqua$depth;
    @Unique
    private Block[] aqua$prevBlocks = new Block[16];
    @Unique
    private int[] aqua$prevMetas = new int[16];
    @Unique
    private boolean[] aqua$prevWaterlogged = new boolean[16];
    @Unique
    private int[] aqua$prevWaterLevels = new int[16];

    @Inject(method = "handleMaterialAcceleration", require = 0, at = @At("HEAD"), cancellable = true)
    private void aqua$waterloggedAcceleration(AxisAlignedBB box, Material material, Entity entity,
        CallbackInfoReturnable<Boolean> cir) {
        if (material == Material.water && FluidlogManager.isAnyWaterloggedInAABB((World) (Object) this, box)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "setBlock", require = 0, at = @At("HEAD"), cancellable = true)
    private void aqua$captureBlockBeforeSet(int x, int y, int z, Block block, int meta, int flags,
        CallbackInfoReturnable<Boolean> cir) {
        World world = (World) (Object) this;
        Block previous = world.getBlock(x, y, z);
        int previousMeta = world.getBlockMetadata(x, y, z);

        // Low-level atomic replacement (matches 1.13+ FluidState): when a source-waterlogged block is replaced with
        // air (broken), substitute water BEFORE Blocks.air is ever written to the chunk on either client or server.
        // This eliminates the 1-tick air flicker completely, preserves breakBlock() cleanup, and lets bubble columns
        // reform seamlessly when soul sand or magma sits below.
        if (block != null && block.getMaterial() == Material.air
            && previous != null
            && previous != block
            && FluidlogManager.isFluidloggable(previous)
            && FluidlogManager.getWaterLevel(world, x, y, z) == 0) {
            FluidlogManager.discardWaterlog(world, x, y, z);
            Block replacement = world.isRemote ? Blocks.water : Blocks.flowing_water;
            cir.setReturnValue(world.setBlock(x, y, z, replacement, 0, flags));
            return;
        }

        int idx = this.aqua$depth++;
        if (idx >= this.aqua$prevBlocks.length) {
            int newLen = this.aqua$prevBlocks.length * 2;
            this.aqua$prevBlocks = java.util.Arrays.copyOf(this.aqua$prevBlocks, newLen);
            this.aqua$prevMetas = java.util.Arrays.copyOf(this.aqua$prevMetas, newLen);
            this.aqua$prevWaterlogged = java.util.Arrays.copyOf(this.aqua$prevWaterlogged, newLen);
            this.aqua$prevWaterLevels = java.util.Arrays.copyOf(this.aqua$prevWaterLevels, newLen);
        }

        this.aqua$prevBlocks[idx] = previous;
        this.aqua$prevMetas[idx] = previousMeta;
        com.marrybye.aquaacrobatics.common.fluid.FluidlogData fdata = FluidlogManager.enabled()
            ? FluidlogManager.getData(world)
            : null;
        int prevLevel = (fdata == null || fdata.isEmpty()) ? -1
            : fdata.level(com.marrybye.aquaacrobatics.common.fluid.FluidlogData.key(x, y, z));
        if (!world.isRemote && prevLevel >= 0 && !FluidlogManager.isFluidloggable(previous)) {
            // Data left by an older save, or by a block that has already disappeared. Never let it waterlog a new
            // block that is placed in the same cell later.
            FluidlogManager.discardWaterlog(world, x, y, z);
            this.aqua$prevWaterlogged[idx] = false;
            this.aqua$prevWaterLevels[idx] = -1;
        } else {
            this.aqua$prevWaterlogged[idx] = prevLevel >= 0;
            this.aqua$prevWaterLevels[idx] = prevLevel;
        }

        // Pre-mark fluidlog data before chunk rebuild when placing a waterloggable block into source water / bubble
        // column, so the very first rendered frame on the client already has the water volume baked in.
        boolean sourceWater = previous != null
            && (previous == com.marrybye.aquaacrobatics.common.block.ModBlocks.bubbleColumn
                || (previous.getMaterial() == Material.water && previousMeta == 0));
        if (block != null && previous != block && FluidlogManager.isFluidloggable(block) && sourceWater) {
            FluidlogManager.preMarkWaterlogged(world, x, y, z, 0);
        }
    }

    @Inject(method = "setBlock", require = 0, at = @At("RETURN"))
    private void aqua$afterSetBlock(int x, int y, int z, Block block, int meta, int flags,
        CallbackInfoReturnable<Boolean> cir) {
        if (this.aqua$depth <= 0) return;
        int idx = --this.aqua$depth;
        Block previous = this.aqua$prevBlocks[idx];
        int previousMeta = this.aqua$prevMetas[idx];
        boolean wasWaterlogged = this.aqua$prevWaterlogged[idx];
        int previousWaterLevel = this.aqua$prevWaterLevels[idx];
        this.aqua$prevBlocks[idx] = null;
        this.aqua$prevWaterlogged[idx] = false;
        this.aqua$prevWaterLevels[idx] = -1;

        if (cir.getReturnValue() == null || !cir.getReturnValue()) return;
        if (block == null) return;

        World world = (World) (Object) this;
        boolean sourceWater = previous != null
            && (previous == com.marrybye.aquaacrobatics.common.block.ModBlocks.bubbleColumn
                || (previous.getMaterial() == Material.water && previousMeta == 0));

        if (previous != null && previous != block) {
            if (wasWaterlogged) {
                if (FluidlogManager.isFluidloggable(block)) {
                    // Replacing a waterloggable block with another one keeps the water in the cell.
                    FluidlogManager.setWaterLevel(world, x, y, z, previousWaterLevel);
                } else {
                    FluidlogManager.setWaterLevel(world, x, y, z, -1);
                }
            } else if (FluidlogManager.isFluidloggable(block) && sourceWater) {
                FluidlogManager.setWaterLevel(world, x, y, z, 0);
            }
        }

        if (!world.isRemote) {
            FluidlogManager.scheduleAround(world, x, y, z);
            if (block.getMaterial() == Material.air) {
                FluidlogManager.onAirOpened(world, x, y, z);
            }
        }
        if (world.isRemote) return;

        if (!com.marrybye.aquaacrobatics.common.block.BlockBubbleColumn.isEnabled()) return;
        if (block == com.marrybye.aquaacrobatics.common.block.ModBlocks.bubbleColumn) return;

        boolean sourceChanged = com.marrybye.aquaacrobatics.common.block.BlockBubbleColumn.isBubbleUpSource(block)
            || com.marrybye.aquaacrobatics.common.block.BlockBubbleColumn.isBubbleDownSource(block)
            || com.marrybye.aquaacrobatics.common.block.BlockBubbleColumn.isBubbleUpSource(previous)
            || com.marrybye.aquaacrobatics.common.block.BlockBubbleColumn.isBubbleDownSource(previous);
        if (sourceChanged) {
            com.marrybye.aquaacrobatics.common.block.BlockBubbleColumn.updateColumn(world, x, y + 1, z);
        } else if ((block == Blocks.water || block == Blocks.flowing_water) && meta == 0 && y > 0) {
            Block below = world.getBlock(x, y - 1, z);
            if (below == com.marrybye.aquaacrobatics.common.block.ModBlocks.bubbleColumn
                || com.marrybye.aquaacrobatics.common.block.BlockBubbleColumn.isBubbleUpSource(below)
                || com.marrybye.aquaacrobatics.common.block.BlockBubbleColumn.isBubbleDownSource(below)) {
                com.marrybye.aquaacrobatics.common.block.BlockBubbleColumn.updateColumn(world, x, y, z);
            }
        } else if (previous == com.marrybye.aquaacrobatics.common.block.ModBlocks.bubbleColumn) {
            // Column was interrupted (e.g. solid block placed inside it); update the cells above it.
            com.marrybye.aquaacrobatics.common.block.BlockBubbleColumn.updateColumn(world, x, y + 1, z);
        }
    }

    @Inject(method = "isMaterialInBB", require = 0, at = @At("HEAD"), cancellable = true)
    private void aqua$waterloggedInBB(AxisAlignedBB box, Material material, CallbackInfoReturnable<Boolean> cir) {
        if (material == Material.water && FluidlogManager.isAnyWaterloggedInAABB((World) (Object) this, box)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "isAABBInMaterial", require = 0, at = @At("HEAD"), cancellable = true)
    private void aqua$waterloggedInAABB(AxisAlignedBB box, Material material, CallbackInfoReturnable<Boolean> cir) {
        if (material == Material.water && FluidlogManager.isAnyWaterloggedInAABB((World) (Object) this, box)) {
            cir.setReturnValue(true);
        }
    }
}
