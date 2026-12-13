package com.marrybye.aquaacrobatics.common.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.marrybye.aquaacrobatics.common.item.ModItems;
import com.marrybye.aquaacrobatics.common.util.WaterHelper;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class BlockKelp extends Block implements IWaterCellBlock {

    public static final int MAX_AGE = 15;

    @SideOnly(Side.CLIENT)
    private IIcon plantIcon;
    @SideOnly(Side.CLIENT)
    private IIcon topIcon;

    public BlockKelp() {
        super(Material.water);
        setHardness(0.0F);
        setStepSound(soundTypeGrass);
        setBlockBounds(0.1F, 0.0F, 0.1F, 0.9F, 1.0F, 0.9F);
        setTickRandomly(true);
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
    public int getRenderBlockPass() {
        return 1;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return null;
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        return canBlockStay(world, x, y, z);
    }

    @Override
    public boolean canBlockStay(World world, int x, int y, int z) {
        Block below = world.getBlock(x, y - 1, z);
        if (!WaterHelper.isTouchingWater(world, x, y, z)) return false;
        return below == this || below == Blocks.sand
            || below == Blocks.dirt
            || below == Blocks.gravel
            || below == Blocks.clay
            || below.isSideSolid(world, x, y - 1, z, net.minecraftforge.common.util.ForgeDirection.UP);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbour) {
        if (!canBlockStay(world, x, y, z)) {
            dropBlockAsItem(world, x, y, z, world.getBlockMetadata(x, y, z), 0);
            world.setBlock(x, y, z, WaterHelper.isTouchingWater(world, x, y, z) ? Blocks.water : Blocks.air, 0, 2);
        }
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        int meta = world.getBlockMetadata(x, y, z);
        Block above = world.getBlock(x, y + 1, z);
        if (meta >= MAX_AGE || (above != Blocks.water && above != Blocks.flowing_water)) return;
        world.setBlock(x, y + 1, z, this, meta + 1, 2);
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        if (!world.isRemote && !canBlockStay(world, x, y, z)) {
            dropBlockAsItem(world, x, y, z, world.getBlockMetadata(x, y, z), 0);
            world.setBlock(x, y, z, WaterHelper.isTouchingWater(world, x, y, z) ? Blocks.water : Blocks.air, 0, 2);
        }
    }

    @Override
    public boolean removedByPlayer(World world, net.minecraft.entity.player.EntityPlayer player, int x, int y, int z,
        boolean willHarvest) {
        Block replacement = WaterHelper.isTouchingWater(world, x, y, z) ? Blocks.water : Blocks.air;
        return world.setBlock(x, y, z, replacement, 0, 3);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        for (int above = y + 1; above < world.getHeight() && world.getBlock(x, above, z) == this; above++) {
            dropBlockAsItem(world, x, above, z, world.getBlockMetadata(x, above, z), 0);
            world.setBlock(x, above, z, Blocks.water, 0, 2);
        }
        super.breakBlock(world, x, y, z, block, meta);
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return ModItems.kelp;
    }

    @Override
    public int quantityDropped(Random random) {
        return 1;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public String getItemIconName() {
        return "aquaacrobatics:kelp";
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        plantIcon = register.registerIcon("aquaacrobatics:kelp_plant");
        topIcon = register.registerIcon("aquaacrobatics:kelp");
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        return plantIcon;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side) {
        return world.getBlock(x, y + 1, z) == this ? plantIcon : topIcon;
    }

    @Override
    public int getLightOpacity(IBlockAccess world, int x, int y, int z) {
        return 1;
    }
}
