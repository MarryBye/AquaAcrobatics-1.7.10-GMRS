package com.marrybye.aquaacrobatics.common.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Conduit block. All activation, range, effect, attack and animation logic lives in {@link TileEntityConduit}; the
 * block is waterloggable through {@code FluidlogManager} and can be harvested by hand.
 */
public class BlockConduit extends Block {

    @SideOnly(Side.CLIENT)
    private IIcon icon;

    public BlockConduit() {
        super(Material.rock);
        setHardness(3.0F);
        setResistance(6.0F);
        setStepSound(soundTypeStone);
        setLightLevel(1.0F);
        setBlockBounds(5.0F / 16.0F, 5.0F / 16.0F, 5.0F / 16.0F, 11.0F / 16.0F, 11.0F / 16.0F, 11.0F / 16.0F);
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
        return AquaRenderTypes.conduit;
    }

    @Override
    public TileEntity createTileEntity(World world, int meta) {
        return new TileEntityConduit();
    }

    @Override
    public boolean hasTileEntity(int metadata) {
        return true;
    }

    @Override
    public boolean canHarvestBlock(net.minecraft.entity.player.EntityPlayer player, int metadata) {
        return true;
    }

    public static boolean isFrameComplete(World world, int x, int y, int z) {
        return TileEntityConduit.isFrameComplete(world, x, y, z);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        icon = register.registerIcon("aquaacrobatics:conduit");
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        return icon;
    }
}
