package com.marrybye.oceansandcaves.common.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.marrybye.oceansandcaves.common.item.ModItems;
import com.marrybye.oceansandcaves.common.world.WorldGenMangroveTree;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Mangrove propagule. Bit 3 of the metadata marks a hanging propagule (attached under mangrove leaves) and bits 0-2
 * store age 0..4 (26.4 {@code MangrovePropaguleBlock}). Planted propagules grow a mangrove tree and are waterloggable
 * through FluidlogManager.
 */
public class BlockMangrovePropagule extends Block implements IGrowable {

    public static final int HANGING = 8;
    public static final int AGE_MASK = 7;
    public static final int MAX_AGE = 4;
    private static final int[] SHAPE_MIN_Y = { 13, 10, 7, 3, 0 };

    @SideOnly(Side.CLIENT)
    private IIcon icon;
    @SideOnly(Side.CLIENT)
    private IIcon hangingIcon;

    public BlockMangrovePropagule() {
        super(Material.rock);
        setHardness(0.0F);
        setStepSound(soundTypeGrass);
        setLightOpacity(0);
        setTickRandomly(true);
    }

    public static boolean isHanging(int meta) {
        return (meta & HANGING) != 0;
    }

    public static int age(int meta) {
        int value = meta & AGE_MASK;
        return value > MAX_AGE ? MAX_AGE : value;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public int getRenderType() {
        return 1;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return null;
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        int meta = world.getBlockMetadata(x, y, z);
        setBlockBounds(7.0F / 16.0F, 0.0F, 7.0F / 16.0F, 9.0F / 16.0F, 1.0F, 9.0F / 16.0F);
        if (isHanging(meta)) {
            int minY = SHAPE_MIN_Y[age(meta)];
            setBlockBounds(7.0F / 16.0F, minY / 16.0F, 7.0F / 16.0F, 9.0F / 16.0F, 1.0F, 9.0F / 16.0F);
        }
    }

    @Override
    public AxisAlignedBB getSelectedBoundingBoxFromPool(World world, int x, int y, int z) {
        setBlockBoundsBasedOnState(world, x, y, z);
        return AxisAlignedBB.getBoundingBox(x + minX, y + minY, z + minZ, x + maxX, y + maxY, z + maxZ);
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        return canBlockStay(world, x, y, z);
    }

    @Override
    public boolean canBlockStay(World world, int x, int y, int z) {
        // Before the block is placed world metadata belongs to whatever occupied the cell before; only trust the
        // hanging bit once this block itself is there.
        boolean hanging = world.getBlock(x, y, z) == this && isHanging(world.getBlockMetadata(x, y, z));
        if (hanging) {
            return world.getBlock(x, y + 1, z) == ModBlocks.mangroveLeaves;
        }
        if (y <= 0) return false;
        Block below = world.getBlock(x, y - 1, z);
        return below.isSideSolid(world, x, y - 1, z, ForgeDirection.UP) || below == Blocks.clay
            || below == ModBlocks.mud;
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        if (!world.isRemote && !canBlockStay(world, x, y, z)) {
            dropBlockAsItem(world, x, y, z, world.getBlockMetadata(x, y, z), 0);
            world.setBlockToAir(x, y, z);
        }
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbour) {
        if (world.isRemote) return;
        if (!canBlockStay(world, x, y, z)) {
            dropBlockAsItem(world, x, y, z, world.getBlockMetadata(x, y, z), 0);
            world.setBlockToAir(x, y, z);
        }
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        if (world.isRemote) return;
        int meta = world.getBlockMetadata(x, y, z);
        if (isHanging(meta)) {
            int age = age(meta);
            if (age < MAX_AGE) {
                world.setBlockMetadataWithNotify(x, y, z, HANGING | (age + 1), 2);
            }
            return;
        }
        if (random.nextInt(7) == 0 && world.getBlockLightValue(x, y + 1, z) >= 8) {
            growTree(world, x, y, z, random);
        }
    }

    private boolean growTree(World world, int x, int y, int z, Random random) {
        if (!WorldGenMangroveTree.generateTree(world, random, x, y, z)) {
            return false;
        }
        return true;
    }

    @Override
    public boolean func_149851_a(World world, int x, int y, int z, boolean isClient) {
        int meta = world.getBlockMetadata(x, y, z);
        return !isHanging(meta) || age(meta) < MAX_AGE;
    }

    @Override
    public boolean func_149852_a(World world, Random random, int x, int y, int z) {
        return true;
    }

    @Override
    public void func_149853_b(World world, Random random, int x, int y, int z) {
        if (world.isRemote) return;
        int meta = world.getBlockMetadata(x, y, z);
        if (isHanging(meta)) {
            int age = age(meta);
            if (age < MAX_AGE) {
                world.setBlockMetadataWithNotify(x, y, z, HANGING | (age + 1), 2);
            }
        } else {
            growTree(world, x, y, z, random);
        }
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        if (!isHanging(meta)) return ModItems.mangrovePropagule;
        return age(meta) >= MAX_AGE ? ModItems.mangrovePropagule : null;
    }

    @Override
    public int damageDropped(int meta) {
        return 0;
    }

    @Override
    public int quantityDropped(Random random) {
        return 1;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        icon = register.registerIcon("oceansandcaves:mangrove_propagule");
        hangingIcon = register.registerIcon("oceansandcaves:mangrove_propagule_hanging");
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        return isHanging(meta) ? hangingIcon : icon;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side) {
        return getIcon(side, world.getBlockMetadata(x, y, z));
    }
}
