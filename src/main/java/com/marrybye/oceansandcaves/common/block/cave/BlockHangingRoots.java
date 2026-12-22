package com.marrybye.oceansandcaves.common.block.cave;

import java.util.ArrayList;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.IShearable;
import net.minecraftforge.common.util.ForgeDirection;

/** Hanging roots: dropped only by shears. */
public class BlockHangingRoots extends BlockCaveModel implements IShearable {

    public BlockHangingRoots() {
        super(CaveMaterial.WATER_PLANT, "hanging_roots", "hanging_roots");
        setStepSound(CaveSound.HANGING_ROOTS);
        setPixelBounds(12.0D, 10.0D, 16.0D);
    }

    @Override
    public String getModel(IBlockAccess world, int x, int y, int z, int meta) {
        return "hanging_roots";
    }

    @Override
    public double getMaxOffset() {
        return 0.25D;
    }

    @Override
    public boolean isReplaceable(IBlockAccess world, int x, int y, int z) {
        return true;
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        return super.canPlaceBlockAt(world, x, y, z) && canBlockStay(world, x, y, z);
    }

    @Override
    public boolean canBlockStay(World world, int x, int y, int z) {
        return world.getBlock(x, y + 1, z)
            .isSideSolid(world, x, y + 1, z, ForgeDirection.DOWN);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbour) {
        if (!world.isRemote && !canBlockStay(world, x, y, z)) world.func_147480_a(x, y, z, true);
    }

    @Override
    public int quantityDropped(java.util.Random random) {
        return 0;
    }

    @Override
    public boolean isShearable(ItemStack item, IBlockAccess world, int x, int y, int z) {
        return true;
    }

    @Override
    public ArrayList<ItemStack> onSheared(ItemStack item, IBlockAccess world, int x, int y, int z, int fortune) {
        ArrayList<ItemStack> drops = new ArrayList<>();
        drops.add(new ItemStack(this));
        return drops;
    }
}
