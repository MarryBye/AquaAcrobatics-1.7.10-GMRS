package com.marrybye.aquaacrobatics.common.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** 26.4 Blue Ice: packed-ice family block with a friction of 0.989. */
public class BlockBlueIce extends Block {

    @SideOnly(Side.CLIENT)
    private IIcon icon;

    public BlockBlueIce() {
        super(Material.packedIce);
        setHardness(2.8F);
        setResistance(2.8F);
        setStepSound(soundTypeGlass);
        this.slipperiness = 0.989F;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        icon = register.registerIcon("aquaacrobatics:blue_ice");
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        return icon;
    }
}
