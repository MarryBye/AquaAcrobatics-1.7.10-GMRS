package com.marrybye.oceansandcaves.common.block;

import net.minecraft.block.BlockFenceGate;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;

import com.marrybye.oceansandcaves.common.AquaCreativeTab;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class BlockMangroveFenceGate extends BlockFenceGate {

    @SideOnly(Side.CLIENT)
    private IIcon icon;

    public BlockMangroveFenceGate() {
        super();
        setCreativeTab(AquaCreativeTab.INSTANCE);
        setHardness(2.128F);
        setResistance(3.0F);
        setStepSound(soundTypeWood);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        icon = register.registerIcon("oceansandcaves:mangrove_planks");
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        return icon;
    }
}
