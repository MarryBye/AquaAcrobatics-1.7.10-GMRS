package com.marrybye.oceansandcaves.common.block.cave;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.block.AquaRenderTypes;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Base of the cave blocks that are not full cubes. */
public abstract class BlockCaveModel extends Block implements ICaveModel {

    private final String particle;
    private final String itemTexture;
    @SideOnly(Side.CLIENT)
    private IIcon particleIcon;

    /**
     * @param particle    block texture of the breaking particles
     * @param itemTexture flat texture of the item, or null to show the model in the inventory
     */
    protected BlockCaveModel(Material material, String particle, String itemTexture) {
        super(material);
        this.particle = particle;
        this.itemTexture = itemTexture;
        setLightOpacity(0);
    }

    protected final void setPixelBounds(double width, double minY, double maxY) {
        float side = (float) ((16.0D - width) / 32.0D);
        setBlockBounds(side, (float) (minY / 16.0D), side, 1.0F - side, (float) (maxY / 16.0D), 1.0F - side);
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
        return itemTexture == null ? AquaRenderTypes.caveModel : AquaRenderTypes.caveModelFlatItem;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return null;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public AxisAlignedBB getSelectedBoundingBoxFromPool(World world, int x, int y, int z) {
        setBlockBoundsBasedOnState(world, x, y, z);
        return AxisAlignedBB.getBoundingBox(x + minX, y + minY, z + minZ, x + maxX, y + maxY, z + maxZ);
    }

    @Override
    public boolean getBlocksMovement(IBlockAccess world, int x, int y, int z) {
        return true;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public String getItemIconName() {
        return itemTexture == null ? null : "oceansandcaves:" + itemTexture;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        particleIcon = register.registerIcon("oceansandcaves:" + particle);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        return particleIcon;
    }
}
