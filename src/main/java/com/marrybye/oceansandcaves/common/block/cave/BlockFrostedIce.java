package com.marrybye.oceansandcaves.common.block.cave;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockIce;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** 26.4 {@code FrostedIceBlock}: ice under a cold sulfur cube that melts away again. */
public class BlockFrostedIce extends BlockIce {

    private static final int MAX_AGE = 3;

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public BlockFrostedIce() {
        setHardness(0.5F);
        setStepSound(soundTypeGlass);
        setBlockName("frosted_ice");
        setTickRandomly(false);
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        super.onBlockAdded(world, x, y, z);
        world.scheduleBlockUpdate(x, y, z, this, MathHelper.getRandomIntegerInRange(world.rand, 60, 120));
    }

    private void schedule(World world, int x, int y, int z, Random random) {
        world.scheduleBlockUpdate(x, y, z, this, MathHelper.getRandomIntegerInRange(random, 20, 40));
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        if (world.isRemote) return;
        boolean warm = (random.nextInt(3) == 0 || fewerNeighbours(world, x, y, z, 4))
            && world.getBlockLightValue(x, y, z) > 11 - world.getBlockMetadata(x, y, z) - getLightOpacity();
        if (!warm || !meltSlightly(world, x, y, z)) {
            schedule(world, x, y, z, random);
            return;
        }
        for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
            int nx = x + side.offsetX;
            int ny = y + side.offsetY;
            int nz = z + side.offsetZ;
            if (isHere(world, nx, ny, nz) && !meltSlightly(world, nx, ny, nz)) schedule(world, nx, ny, nz, random);
        }
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbour) {
        if (neighbour == this && !world.isRemote && fewerNeighbours(world, x, y, z, 2)) melt(world, x, y, z);
    }

    private boolean isHere(World world, int x, int y, int z) {
        return world.blockExists(x, y, z) && world.getBlock(x, y, z) == this;
    }

    private boolean fewerNeighbours(World world, int x, int y, int z, int limit) {
        int found = 0;
        for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
            if (isHere(world, x + side.offsetX, y + side.offsetY, z + side.offsetZ) && ++found >= limit) return false;
        }
        return true;
    }

    /** @return true when nothing is left of the ice */
    private boolean meltSlightly(World world, int x, int y, int z) {
        int age = world.getBlockMetadata(x, y, z);
        if (age < MAX_AGE) {
            world.setBlockMetadataWithNotify(x, y, z, age + 1, 2);
            return false;
        }
        melt(world, x, y, z);
        return true;
    }

    private static void melt(World world, int x, int y, int z) {
        if (world.provider.isHellWorld) world.setBlockToAir(x, y, z);
        else world.setBlock(x, y, z, Blocks.water, 0, 3);
    }

    /** Nothing drops, not even with silk touch. */
    @Override
    protected boolean canSilkHarvest() {
        return false;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public Item getItem(World world, int x, int y, int z) {
        return null;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        icons = new IIcon[MAX_AGE + 1];
        for (int age = 0; age <= MAX_AGE; age++) {
            icons[age] = register.registerIcon("oceansandcaves:frosted_ice_" + age);
        }
        blockIcon = icons[0];
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        return icons[meta & MAX_AGE];
    }
}
