package com.marrybye.aquaacrobatics.common.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.marrybye.aquaacrobatics.common.item.ModItems;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class BlockSeaLantern extends Block {

    @SideOnly(Side.CLIENT)
    private IIcon icon;

    public BlockSeaLantern() {
        super(Material.glass);
        setHardness(0.3F);
        setResistance(1.5F);
        setStepSound(soundTypeGlass);
        setLightLevel(1.0F);
    }

    @Override
    public boolean canSilkHarvest(World world, EntityPlayer player, int x, int y, int z, int metadata) {
        return true;
    }

    @Override
    protected ItemStack createStackedBlock(int meta) {
        return new ItemStack(this, 1, meta);
    }

    /** 26.4 sea lantern loot: 2-3 prismarine crystals, with the uniform Fortune bonus capped at 5. */
    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return ModItems.prismarineCrystals;
    }

    @Override
    public int quantityDropped(int meta, int fortune, Random random) {
        int count = 2 + random.nextInt(2);
        if (fortune > 0) {
            count += random.nextInt(fortune + 1);
        }
        return Math.min(5, count);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        icon = register.registerIcon("aquaacrobatics:sea_lantern");
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        return icon;
    }
}
