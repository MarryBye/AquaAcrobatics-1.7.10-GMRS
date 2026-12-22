package com.marrybye.oceansandcaves.common.block;

import java.util.Random;

import net.minecraft.block.BlockSlab;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class BlockMangroveSlab extends BlockSlab {

    public BlockMangroveSlab(boolean isDouble) {
        super(isDouble, Material.wood);
        this.useNeighborBrightness = !isDouble;
        setHardness(2.0F);
        setResistance(3.0F);
        setStepSound(soundTypeWood);
        if (!isDouble) {
            setCreativeTab(com.marrybye.oceansandcaves.common.AquaCreativeTab.INSTANCE);
        }
    }

    @Override
    public String func_150002_b(int meta) {
        return "tile.mangrove_slab";
    }

    @Override
    public int damageDropped(int meta) {
        return 0;
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return Item.getItemFromBlock(ModBlocks.mangroveSlab);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public Item getItem(World world, int x, int y, int z) {
        return Item.getItemFromBlock(ModBlocks.mangroveSlab);
    }

    @Override
    protected ItemStack createStackedBlock(int meta) {
        return new ItemStack(ModBlocks.mangroveSlab, 1, 0);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        return ModBlocks.mangrovePlanks.getIcon(side, 0);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        // Icons come from BlockMangrovePlanks.
    }
}
