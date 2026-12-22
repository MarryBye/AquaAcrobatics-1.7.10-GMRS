package com.marrybye.oceansandcaves.common.block;

import net.minecraft.block.BlockRotatedPillar;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Rotated pillar block used by the mangrove log, stripped mangrove log and muddy mangrove roots. Metadata bits 2-3
 * store the axis exactly like the vanilla log renderer (render type 31).
 */
public class BlockMangroveLog extends BlockRotatedPillar {

    private final String sideTexture;
    private final String topTexture;

    @SideOnly(Side.CLIENT)
    private IIcon sideIcon;

    public BlockMangroveLog(String name, String sideTexture, String topTexture, float hardness, float resistance) {
        super(Material.wood);
        this.sideTexture = sideTexture;
        this.topTexture = topTexture;
        setBlockName(name);
        setHardness(hardness);
        setResistance(resistance);
        setStepSound(soundTypeWood);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        this.sideIcon = register.registerIcon(sideTexture);
        this.field_150164_N = register.registerIcon(topTexture);
    }

    @SideOnly(Side.CLIENT)
    @Override
    protected IIcon getSideIcon(int meta) {
        return this.sideIcon;
    }
}
