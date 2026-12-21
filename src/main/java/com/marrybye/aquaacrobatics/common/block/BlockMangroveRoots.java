package com.marrybye.aquaacrobatics.common.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Mangrove roots (waterloggable through FluidlogManager). Renders with side and top textures like the 26.4
 * {@code MangroveRootsBlock}; non-occluding so adjacent roots do not show hidden faces.
 */
public class BlockMangroveRoots extends Block {

    @SideOnly(Side.CLIENT)
    private IIcon sideIcon;
    @SideOnly(Side.CLIENT)
    private IIcon topIcon;

    public BlockMangroveRoots() {
        super(Material.wood);
        setHardness(0.7F);
        setResistance(0.7F);
        setStepSound(soundTypeWood);
        setLightOpacity(1);
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        sideIcon = register.registerIcon("aquaacrobatics:mangrove_roots_side");
        topIcon = register.registerIcon("aquaacrobatics:mangrove_roots_top");
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        return side == 0 || side == 1 ? topIcon : sideIcon;
    }
}
