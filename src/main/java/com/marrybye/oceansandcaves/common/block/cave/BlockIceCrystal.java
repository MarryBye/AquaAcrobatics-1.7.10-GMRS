package com.marrybye.oceansandcaves.common.block.cave;

import net.minecraft.block.Block;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

/**
 * Ice crystal and its glowing kind of the hot caves. The metadata is the side it grows out of, numbered like the sides
 * of a block.
 */
public class BlockIceCrystal extends BlockCaveModel {

    /** Quarter turns around X and Y for each side, from the 26.4 blockstate. */
    private static final int[] ROTATION = { 2, 0, 1, 1 | 2 << 2, 1 | 3 << 2, 1 | 1 << 2 };

    private final String name;

    public BlockIceCrystal(String name, int light) {
        super(CaveMaterial.ICE_DECORATION, name, name);
        this.name = name;
        setHardness(1.5F);
        setResistance(2.5F);
        setHarvestLevel("pickaxe", 0);
        setLightLevel((light + 0.1F) / 15.0F);
        setStepSound(CaveSound.ICE_CRYSTAL);
    }

    @Override
    public String getModel(IBlockAccess world, int x, int y, int z, int meta) {
        return name;
    }

    @Override
    public int getModelRotation(int meta) {
        return ROTATION[Math.min(meta, 5)];
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        float height = 7.0F / 16.0F;
        float low = 3.0F / 16.0F;
        float high = 13.0F / 16.0F;
        switch (world.getBlockMetadata(x, y, z)) {
            case 0 -> setBlockBounds(low, 1.0F - height, low, high, 1.0F, high);
            case 2 -> setBlockBounds(low, low, 1.0F - height, high, high, 1.0F);
            case 3 -> setBlockBounds(low, low, 0.0F, high, high, height);
            case 4 -> setBlockBounds(1.0F - height, low, low, 1.0F, high, high);
            case 5 -> setBlockBounds(0.0F, low, low, height, high, high);
            default -> setBlockBounds(low, 0.0F, low, high, height, high);
        }
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        setBlockBoundsBasedOnState(world, x, y, z);
        return AxisAlignedBB.getBoundingBox(x + minX, y + minY, z + minZ, x + maxX, y + maxY, z + maxZ);
    }

    @Override
    public boolean getBlocksMovement(IBlockAccess world, int x, int y, int z) {
        return false;
    }

    private static boolean isAttached(World world, int x, int y, int z, int side) {
        ForgeDirection out = ForgeDirection.getOrientation(side);
        int bx = x - out.offsetX;
        int by = y - out.offsetY;
        int bz = z - out.offsetZ;
        return world.getBlock(bx, by, bz)
            .isSideSolid(world, bx, by, bz, out);
    }

    @Override
    public boolean canPlaceBlockOnSide(World world, int x, int y, int z, int side) {
        return super.canPlaceBlockOnSide(world, x, y, z, side) && isAttached(world, x, y, z, side);
    }

    @Override
    public int onBlockPlaced(World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ, int meta) {
        return side;
    }

    @Override
    public boolean canBlockStay(World world, int x, int y, int z) {
        return isAttached(world, x, y, z, world.getBlockMetadata(x, y, z));
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbour) {
        if (!world.isRemote && !canBlockStay(world, x, y, z)) world.func_147480_a(x, y, z, true);
    }
}
