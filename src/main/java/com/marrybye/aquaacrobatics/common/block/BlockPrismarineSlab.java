package com.marrybye.aquaacrobatics.common.block;

import java.util.List;
import java.util.Random;

import net.minecraft.block.BlockSlab;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Prismarine slabs with the three prismarine variants stored in metadata 0..2. One single instance and one double
 * instance are registered; the double block uses the same visual variants and drops two single slabs.
 */
public class BlockPrismarineSlab extends BlockSlab {

    public static final String[] VARIANT_NAMES = { "prismarine", "prismarine_bricks", "dark_prismarine" };

    public BlockPrismarineSlab(boolean isDouble) {
        super(isDouble, Material.rock);
        this.useNeighborBrightness = !isDouble;
        setHardness(1.5F);
        setResistance(10.0F);
        setStepSound(soundTypeStone);
        if (!isDouble) {
            setCreativeTab(com.marrybye.aquaacrobatics.common.AquaCreativeTab.INSTANCE);
        }
    }

    @Override
    public String func_150002_b(int meta) {
        int safe = meta & 7;
        if (safe >= VARIANT_NAMES.length) safe = 0;
        return super.getUnlocalizedName() + "." + VARIANT_NAMES[safe];
    }

    @Override
    public int damageDropped(int meta) {
        return meta & 7;
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return Item.getItemFromBlock(ModBlocks.prismarineSlab);
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    @Override
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        if (this.field_150004_a) return;
        for (int meta = 0; meta < 3; meta++) {
            list.add(new ItemStack(item, 1, meta));
        }
    }

    @SideOnly(Side.CLIENT)
    @Override
    public Item getItem(net.minecraft.world.World world, int x, int y, int z) {
        return Item.getItemFromBlock(ModBlocks.prismarineSlab);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        return ModBlocks.prismarine.getIcon(side, meta & 7);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        // Icons come from BlockPrismarine; intentionally no own textures.
    }
}
