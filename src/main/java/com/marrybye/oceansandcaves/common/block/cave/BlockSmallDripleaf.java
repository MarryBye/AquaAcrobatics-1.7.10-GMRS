package com.marrybye.oceansandcaves.common.block.cave;

import java.util.ArrayList;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.IShearable;

import com.marrybye.oceansandcaves.common.fluid.FluidlogManager;

/**
 * Small dripleaf, two blocks high. The low two bits of the metadata are the facing, bit 2 marks the upper half. Only
 * shears drop it.
 */
public class BlockSmallDripleaf extends BlockCaveModel implements IGrowable, IShearable {

    public static final int UPPER = 4;

    public BlockSmallDripleaf() {
        super(CaveMaterial.WATER_PLANT, "small_dripleaf_top", null);
        setStepSound(CaveSound.SMALL_DRIPLEAF);
        setPixelBounds(12.0D, 0.0D, 13.0D);
    }

    private static boolean isUpper(int meta) {
        return (meta & UPPER) != 0;
    }

    @Override
    public String getModel(IBlockAccess world, int x, int y, int z, int meta) {
        return world == null || isUpper(meta) ? "small_dripleaf_top" : "small_dripleaf_bottom";
    }

    @Override
    public int getModelRotation(int meta) {
        return BlockBigDripleaf.modelRotation(meta);
    }

    @Override
    public double getMaxOffset() {
        return 0.25D;
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        return y < 255 && super.canPlaceBlockAt(world, x, y, z)
            && world.getBlock(x, y + 1, z)
                .isReplaceable(world, x, y + 1, z)
            && canStandOn(world, x, y, z);
    }

    private static boolean canStandOn(World world, int x, int y, int z) {
        return CavePlants.supportsSmallDripleaf(world.getBlock(x, y - 1, z))
            || FluidlogManager.getEffectiveLiquidLevel(world, x, y, z) == 0
                && CavePlants.supportsVegetation(world, x, y - 1, z);
    }

    @Override
    public boolean canBlockStay(World world, int x, int y, int z) {
        if (isUpper(world.getBlockMetadata(x, y, z))) {
            return world.getBlock(x, y - 1, z) == this && !isUpper(world.getBlockMetadata(x, y - 1, z));
        }
        return world.getBlock(x, y + 1, z) == this && canStandOn(world, x, y, z);
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        int facing = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) + 2 & 3;
        world.setBlockMetadataWithNotify(x, y, z, facing, 2);
        world.setBlock(x, y + 1, z, this, facing | UPPER, 3);
    }

    /** The other half is placed right after this one, so the check waits for a tick. */
    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbour) {
        if (!world.isRemote && !canBlockStay(world, x, y, z)) world.scheduleBlockUpdate(x, y, z, this, 1);
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        if (world.isRemote || canBlockStay(world, x, y, z)) return;
        Block left = FluidlogManager.getWaterLevel(world, x, y, z) >= 0 ? Blocks.water : Blocks.air;
        world.setBlock(x, y, z, left, 0, 3);
    }

    @Override
    public int quantityDropped(Random random) {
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

    @Override
    public boolean func_149851_a(World world, int x, int y, int z, boolean isClient) {
        return canBlockStay(world, x, y, z);
    }

    @Override
    public boolean func_149852_a(World world, Random random, int x, int y, int z) {
        return true;
    }

    @Override
    public void func_149853_b(World world, Random random, int x, int y, int z) {
        int meta = world.getBlockMetadata(x, y, z);
        int bottom = isUpper(meta) ? y - 1 : y;
        BlockBigDripleaf.placeRandomHeight(world, random, x, bottom, z, meta & 3);
    }
}
