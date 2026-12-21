package com.marrybye.aquaacrobatics.common.block;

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

public class BlockMudBrickSlab extends BlockSlab {

    public BlockMudBrickSlab(boolean isDouble) {
        super(isDouble, Material.rock);
        this.useNeighborBrightness = !isDouble;
        setHardness(1.5F);
        setResistance(3.0F);
        setStepSound(soundTypeStone);
        if (!isDouble) {
            setCreativeTab(com.marrybye.aquaacrobatics.common.AquaCreativeTab.INSTANCE);
        }
    }

    @Override
    public String func_150002_b(int meta) {
        return "tile.mud_brick_slab";
    }

    @Override
    public int damageDropped(int meta) {
        return 0;
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return Item.getItemFromBlock(ModBlocks.mudBrickSlab);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public Item getItem(World world, int x, int y, int z) {
        return Item.getItemFromBlock(ModBlocks.mudBrickSlab);
    }

    @Override
    protected ItemStack createStackedBlock(int meta) {
        return new ItemStack(ModBlocks.mudBrickSlab, 1, 0);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        return ModBlocks.mudBricks.getIcon(side, 0);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        // Icons come from BlockMudBricks.
    }
}
