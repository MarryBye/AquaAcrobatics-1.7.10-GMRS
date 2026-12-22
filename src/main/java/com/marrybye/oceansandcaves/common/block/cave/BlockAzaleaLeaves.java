package com.marrybye.oceansandcaves.common.block.cave;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.block.BlockLeaves;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Leaves of the azalea tree, meta 1 with flowers. They keep their own colour in every biome. */
public class BlockAzaleaLeaves extends BlockLeaves {

    private static final String[] NAMES = { "azalea", "flowering_azalea" };
    private static final float[] STICK_CHANCE = { 0.02F, 0.022222223F, 0.025F, 0.033333335F, 0.1F };

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public BlockAzaleaLeaves() {
        setStepSound(CaveSound.AZALEA_LEAVES);
    }

    @Override
    public String[] func_150125_e() {
        return NAMES;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public boolean shouldSideBeRendered(IBlockAccess world, int x, int y, int z, int side) {
        return !world.getBlock(x, y, z)
            .isOpaqueCube();
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        icons = new IIcon[] { register.registerIcon("oceansandcaves:azalea_leaves"),
            register.registerIcon("oceansandcaves:flowering_azalea_leaves") };
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        return icons[meta & 1];
    }

    @SideOnly(Side.CLIENT)
    @Override
    public int getBlockColor() {
        return 0xFFFFFF;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public int getRenderColor(int meta) {
        return 0xFFFFFF;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public int colorMultiplier(IBlockAccess world, int x, int y, int z) {
        return 0xFFFFFF;
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return Item.getItemFromBlock(CaveBlocks.azalea);
    }

    @Override
    public int damageDropped(int meta) {
        return meta & 1;
    }

    @Override
    public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int meta, int fortune) {
        ArrayList<ItemStack> drops = super.getDrops(world, x, y, z, meta, fortune);
        if (world.rand.nextFloat() < STICK_CHANCE[MathHelper.clamp_int(fortune, 0, STICK_CHANCE.length - 1)]) {
            drops.add(new ItemStack(Items.stick, 1 + world.rand.nextInt(2)));
        }
        return drops;
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    @Override
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        list.add(new ItemStack(item, 1, 0));
        list.add(new ItemStack(item, 1, 1));
    }
}
