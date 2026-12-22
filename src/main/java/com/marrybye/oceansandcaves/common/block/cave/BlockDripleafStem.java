package com.marrybye.oceansandcaves.common.block.cave;

import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** Stem of the big dripleaf; the low two bits are the facing, like those of the leaf. */
public class BlockDripleafStem extends BlockCaveModel implements IGrowable {

    public BlockDripleafStem() {
        super(CaveMaterial.WATER_PLANT, "big_dripleaf_stem", null);
        setHardness(0.1F);
        setStepSound(CaveSound.BIG_DRIPLEAF);
    }

    @Override
    public String getModel(IBlockAccess world, int x, int y, int z, int meta) {
        return "big_dripleaf_stem";
    }

    @Override
    public int getModelRotation(int meta) {
        return BlockBigDripleaf.modelRotation(meta);
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        float[] centre = BlockBigDripleaf.stemCentre(world.getBlockMetadata(x, y, z));
        float half = 3.0F / 16.0F;
        setBlockBounds(centre[0] - half, 0.0F, centre[1] - half, centre[0] + half, 1.0F, centre[1] + half);
    }

    @Override
    public boolean canBlockStay(World world, int x, int y, int z) {
        Block above = world.getBlock(x, y + 1, z);
        return (above == this || above == CaveBlocks.bigDripleaf)
            && (world.getBlock(x, y - 1, z) == this || CavePlants.supportsBigDripleaf(world, x, y - 1, z));
    }

    /** The leaf above is placed after its stem, so the check waits for a tick. */
    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbour) {
        if (!world.isRemote && !canBlockStay(world, x, y, z)) world.scheduleBlockUpdate(x, y, z, this, 1);
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        if (!world.isRemote && !canBlockStay(world, x, y, z)) world.func_147480_a(x, y, z, true);
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return Item.getItemFromBlock(CaveBlocks.bigDripleaf);
    }

    @Override
    public Item getItem(World world, int x, int y, int z) {
        return Item.getItemFromBlock(CaveBlocks.bigDripleaf);
    }

    @SuppressWarnings("rawtypes")
    @Override
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {}

    private int findLeaf(World world, int x, int y, int z) {
        while (world.getBlock(x, y, z) == this) y++;
        return world.getBlock(x, y, z) == CaveBlocks.bigDripleaf ? y : -1;
    }

    @Override
    public boolean func_149851_a(World world, int x, int y, int z, boolean isClient) {
        int leaf = findLeaf(world, x, y, z);
        return leaf > 0 && BlockBigDripleaf.canGrowInto(world, x, leaf + 1, z);
    }

    @Override
    public boolean func_149852_a(World world, Random random, int x, int y, int z) {
        return true;
    }

    @Override
    public void func_149853_b(World world, Random random, int x, int y, int z) {
        int leaf = findLeaf(world, x, y, z);
        if (leaf > 0) BlockBigDripleaf.growUp(world, x, leaf, z);
    }
}
