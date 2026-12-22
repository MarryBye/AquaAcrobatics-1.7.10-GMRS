package com.marrybye.oceansandcaves.mixins.early.minecraft;

import net.minecraft.block.Block;
import net.minecraft.block.BlockSponge;
import net.minecraft.block.material.Material;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;

/**
 * Makes the vanilla sponge absorb water like the sponge of this mod and turn into it once it is wet. The vanilla class
 * overrides neither method, so they are added to it and no other block is touched.
 */
@Mixin(BlockSponge.class)
public abstract class BlockSpongeMixin extends Block {

    private BlockSpongeMixin(Material material) {
        super(material);
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        super.onBlockAdded(world, x, y, z);
        com.marrybye.oceansandcaves.common.block.BlockSponge.handleSpongeAdded(world, x, y, z);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbour) {
        super.onNeighborBlockChange(world, x, y, z, neighbour);
        com.marrybye.oceansandcaves.common.block.BlockSponge.handleSpongeNeighborChange(world, x, y, z);
    }
}
