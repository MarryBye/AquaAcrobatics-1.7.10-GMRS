package com.marrybye.oceansandcaves.common.block.cave;

import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.world.cave.WorldGenAzaleaTree;

/** Azalea (meta 0) and flowering azalea (meta 1). Bone meal grows the azalea tree. */
public class BlockAzalea extends BlockCaveModel implements IGrowable {

    public static final int FLOWERING = 1;

    public BlockAzalea() {
        super(Material.plants, "azalea_top", null);
        setStepSound(CaveSound.AZALEA);
    }

    @Override
    public String getModel(IBlockAccess world, int x, int y, int z, int meta) {
        return (meta & FLOWERING) != 0 ? "flowering_azalea" : "azalea";
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return AxisAlignedBB.getBoundingBox(x, y + 0.5D, z, x + 1.0D, y + 1.0D, z + 1.0D);
    }

    @Override
    @SuppressWarnings("rawtypes")
    public void addCollisionBoxesToList(World world, int x, int y, int z, AxisAlignedBB mask, List list,
        Entity entity) {
        addBox(AxisAlignedBB.getBoundingBox(x, y + 0.5D, z, x + 1.0D, y + 1.0D, z + 1.0D), mask, list);
        addBox(AxisAlignedBB.getBoundingBox(x + 0.375D, y, z + 0.375D, x + 0.625D, y + 0.5D, z + 0.625D), mask, list);
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    private static void addBox(AxisAlignedBB box, AxisAlignedBB mask, List list) {
        if (mask.intersectsWith(box)) list.add(box);
    }

    @Override
    public boolean getBlocksMovement(IBlockAccess world, int x, int y, int z) {
        return false;
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        return super.canPlaceBlockAt(world, x, y, z) && canBlockStay(world, x, y, z);
    }

    @Override
    public boolean canBlockStay(World world, int x, int y, int z) {
        return CavePlants.supportsAzalea(world, x, y - 1, z);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbour) {
        if (!world.isRemote && !canBlockStay(world, x, y, z)) world.func_147480_a(x, y, z, true);
    }

    @Override
    public int damageDropped(int meta) {
        return meta & FLOWERING;
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    @Override
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        list.add(new ItemStack(item, 1, 0));
        list.add(new ItemStack(item, 1, FLOWERING));
    }

    @Override
    public boolean func_149851_a(World world, int x, int y, int z, boolean isClient) {
        return !world.getBlock(x, y + 1, z)
            .getMaterial()
            .isLiquid();
    }

    @Override
    public boolean func_149852_a(World world, Random random, int x, int y, int z) {
        return random.nextFloat() < 0.45F;
    }

    @Override
    public void func_149853_b(World world, Random random, int x, int y, int z) {
        int meta = world.getBlockMetadata(x, y, z);
        world.setBlock(x, y, z, net.minecraft.init.Blocks.air, 0, 4);
        if (!WorldGenAzaleaTree.grow(world, random, x, y, z)) world.setBlock(x, y, z, this, meta, 4);
    }
}
