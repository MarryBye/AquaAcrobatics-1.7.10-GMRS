package com.marrybye.oceansandcaves.common.block.cave;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.marrybye.oceansandcaves.common.entity.EntityFallingStalactite;
import com.marrybye.oceansandcaves.common.entity.EntityThrownTrident;
import com.marrybye.oceansandcaves.common.fluid.FluidlogManager;

/**
 * 26.4 {@code SpeleothemBlock}: stalactites and stalagmites of pointed dripstone and icicles. Bit 3 of the metadata is
 * set when the tip points up, the low bits hold the thickness.
 */
public abstract class BlockSpeleothem extends BlockCaveModel {

    public static final int UP = 8;
    public static final int TIP = 0;
    public static final int TIP_MERGE = 1;
    public static final int FRUSTUM = 2;
    public static final int MIDDLE = 3;
    public static final int BASE = 4;

    private static final int[] WIDTH = { 6, 6, 8, 10, 12 };
    private static final float GROWTH_CHANCE = 0.011377778F;
    private static final int SHAKE_HEIGHT = 16;
    private static final double MIN_TRIDENT_SPEED = 0.6D;

    protected BlockSpeleothem(Material material, String particle, String itemTexture) {
        super(material, particle, itemTexture);
        setTickRandomly(true);
    }

    public static int thickness(int meta) {
        return Math.min(meta & 7, BASE);
    }

    public static boolean pointsUp(int meta) {
        return (meta & UP) != 0;
    }

    public static boolean isTip(int meta, boolean includeMerged) {
        int thickness = thickness(meta);
        return thickness == TIP || includeMerged && thickness == TIP_MERGE;
    }

    /** The block a stalactite grows from. */
    protected abstract Block growsFrom();

    /** Longest stalactite that still grows. */
    protected abstract int maxGrowthLength();

    protected abstract boolean growsStalagmites();

    /** Sound of a stalactite that hits the ground. */
    public abstract String getLandingSound();

    @Override
    public double getMaxOffset() {
        return 2.0D / 16.0D;
    }

    private boolean isPointing(IBlockAccess world, int x, int y, int z, boolean up) {
        return world.getBlock(x, y, z) == this && pointsUp(world.getBlockMetadata(x, y, z)) == up;
    }

    public final boolean isValidPlacement(World world, int x, int y, int z, boolean up) {
        int behind = up ? y - 1 : y + 1;
        return world.getBlock(x, behind, z)
            .isSideSolid(world, x, behind, z, up ? ForgeDirection.UP : ForgeDirection.DOWN)
            || isPointing(world, x, behind, z, up);
    }

    public final int calculateMeta(World world, int x, int y, int z, boolean up, boolean merge) {
        int direction = up ? UP : 0;
        int front = up ? y + 1 : y - 1;
        if (isPointing(world, x, front, z, !up)) {
            boolean merged = merge || thickness(world.getBlockMetadata(x, front, z)) == TIP_MERGE;
            return direction | (merged ? TIP_MERGE : TIP);
        }
        if (!isPointing(world, x, front, z, up)) return direction | TIP;
        if (isTip(world.getBlockMetadata(x, front, z), true)) return direction | FRUSTUM;
        return direction | (isPointing(world, x, up ? y - 1 : y + 1, z, up) ? MIDDLE : BASE);
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        return super.canPlaceBlockAt(world, x, y, z)
            && (isValidPlacement(world, x, y, z, false) || isValidPlacement(world, x, y, z, true));
    }

    @Override
    public boolean canBlockStay(World world, int x, int y, int z) {
        return isValidPlacement(world, x, y, z, pointsUp(world.getBlockMetadata(x, y, z)));
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbour) {
        if (world.isRemote) return;
        int meta = world.getBlockMetadata(x, y, z);
        boolean up = pointsUp(meta);
        if (!canBlockStay(world, x, y, z)) {
            world.scheduleBlockUpdate(x, y, z, this, up ? 1 : 2);
            return;
        }
        int updated = calculateMeta(world, x, y, z, up, thickness(meta) == TIP_MERGE);
        if (updated != meta) world.setBlockMetadataWithNotify(x, y, z, updated, 3);
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        if (world.isRemote) return;
        int meta = world.getBlockMetadata(x, y, z);
        if (!canBlockStay(world, x, y, z)) {
            if (pointsUp(meta)) world.func_147480_a(x, y, z, true);
            else dropStalactite(world, x, y, z);
            return;
        }
        randomTick(world, x, y, z, meta, random);
    }

    protected void randomTick(World world, int x, int y, int z, int meta, Random random) {
        if (random.nextFloat() < GROWTH_CHANCE && isStalactiteRoot(world, x, y, z, meta)) grow(world, x, y, z, random);
    }

    protected final boolean isStalactiteRoot(World world, int x, int y, int z, int meta) {
        return !pointsUp(meta) && world.getBlock(x, y + 1, z) != this;
    }

    /** Turns the stalactite from here down to its tip into falling pieces. */
    protected final void dropStalactite(World world, int x, int y, int z) {
        for (int pieceY = y; pieceY >= 0 && isPointing(world, x, pieceY, z, false); pieceY--) {
            int meta = world.getBlockMetadata(x, pieceY, z);
            boolean tip = isTip(meta, true);
            // Only the tip hurts, the longer the stalactite the more.
            float damage = tip ? Math.max(1 + y - pieceY, 6) : 0.0F;
            Block left = FluidlogManager.getWaterLevel(world, x, pieceY, z) >= 0 ? net.minecraft.init.Blocks.water
                : net.minecraft.init.Blocks.air;
            world.setBlock(x, pieceY, z, left, 0, 3);
            world.spawnEntityInWorld(new EntityFallingStalactite(world, x, pieceY, z, this, meta, damage));
            if (tip) return;
        }
    }

    /** Lets the stalactites of the ceiling above a place fall. */
    public static void shake(World world, double centerX, double centerY, double centerZ, int radius) {
        int bottom = MathHelper.floor_double(centerY);
        for (int x = MathHelper.floor_double(centerX) - radius; x <= centerX + radius; x++) {
            for (int z = MathHelper.floor_double(centerZ) - radius; z <= centerZ + radius; z++) {
                for (int y = bottom; y < bottom + SHAKE_HEIGHT; y++) {
                    if (!world.blockExists(x, y, z) || !(world.getBlock(x, y, z) instanceof BlockSpeleothem stone)) {
                        continue;
                    }
                    if (stone.isStalactiteRoot(world, x, y, z, world.getBlockMetadata(x, y, z))) {
                        stone.dropStalactite(world, x, y, z);
                        break;
                    }
                }
            }
        }
    }

    protected boolean canGrow(World world, int x, int y, int z) {
        return world.getBlock(x, y + 1, z) == growsFrom();
    }

    /** @return Y of the free tip of the stalactite that starts here, or -1 */
    protected final int findTip(World world, int x, int y, int z, int length) {
        for (int i = 0; i < length && isPointing(world, x, y - i, z, false); i++) {
            if (isTip(world.getBlockMetadata(x, y - i, z), false)) return y - i;
        }
        return -1;
    }

    private void grow(World world, int x, int y, int z, Random random) {
        if (!canGrow(world, x, y, z)) return;
        int tip = findTip(world, x, y, z, maxGrowthLength());
        if (tip < 1 || FluidlogManager.getWaterLevel(world, x, tip, z) >= 0 || !canTipGrow(world, x, tip, z, false)) {
            return;
        }
        if (!growsStalagmites() || random.nextBoolean()) extend(world, x, tip, z, false);
        else growStalagmiteBelow(world, x, tip, z);
    }

    private boolean isFreeTip(World world, int x, int y, int z, boolean up) {
        return isPointing(world, x, y, z, up) && isTip(world.getBlockMetadata(x, y, z), false);
    }

    private boolean canTipGrow(World world, int x, int y, int z, boolean up) {
        int next = up ? y + 1 : y - 1;
        return world.isAirBlock(x, next, z)
            || isFreeTip(world, x, next, z, !up) && FluidlogManager.getWaterLevel(world, x, next, z) < 0;
    }

    private void extend(World world, int x, int y, int z, boolean up) {
        int target = up ? y + 1 : y - 1;
        if (growsStalagmites() && isFreeTip(world, x, target, z, !up)) {
            world.setBlockMetadataWithNotify(x, target, z, (up ? 0 : UP) | TIP_MERGE, 3);
            world.setBlockMetadataWithNotify(x, y, z, (up ? UP : 0) | TIP_MERGE, 3);
        } else if (world.isAirBlock(x, target, z)) {
            world.setBlock(x, target, z, this, up ? UP : 0, 3);
        }
    }

    private void growStalagmiteBelow(World world, int x, int tip, int z) {
        for (int y = tip - 1; y >= tip - 10 && y > 0; y--) {
            Block block = world.getBlock(x, y, z);
            if (block.getMaterial()
                .isLiquid() || FluidlogManager.getWaterLevel(world, x, y, z) >= 0) return;
            if (isFreeTip(world, x, y, z, true) && canTipGrow(world, x, y, z, true)) {
                extend(world, x, y, z, true);
                return;
            }
            if (isValidPlacement(world, x, y, z, true) && FluidlogManager.getWaterLevel(world, x, y - 1, z) < 0) {
                extend(world, x, y - 1, z, true);
                return;
            }
            if (!canDripThrough(world, x, y, z)) return;
        }
    }

    /** Water falls past a block unless its collision box covers the middle 4 by 4 pixels. */
    protected static boolean canDripThrough(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        if (block.getMaterial() == Material.air) return true;
        if (block.isOpaqueCube() || block.getMaterial()
            .isLiquid() || FluidlogManager.getWaterLevel(world, x, y, z) >= 0) return false;
        AxisAlignedBB box = block.getCollisionBoundingBoxFromPool(world, x, y, z);
        return box == null || !box
            .intersectsWith(AxisAlignedBB.getBoundingBox(x + 0.375D, y, z + 0.375D, x + 0.625D, y + 1.0D, z + 0.625D));
    }

    @Override
    public void onFallenUpon(World world, int x, int y, int z, Entity entity, float distance) {
        int meta = world.getBlockMetadata(x, y, z);
        if (world.isRemote || !pointsUp(meta) || thickness(meta) != TIP) return;
        // The normal fall damage that follows is weaker and falls into the invulnerability time of this one.
        int damage = (int) ((distance + 2.5F - 3.0F) * 2.0F);
        if (damage > 0) entity.attackEntityFrom(CaveDamage.STALAGMITE, damage);
    }

    @Override
    public void onEntityCollidedWithBlock(World world, int x, int y, int z, Entity entity) {
        if (world.isRemote || !(entity instanceof EntityThrownTrident)) return;
        double speed = entity.motionX * entity.motionX + entity.motionY * entity.motionY
            + entity.motionZ * entity.motionZ;
        if (speed > MIN_TRIDENT_SPEED * MIN_TRIDENT_SPEED) world.func_147480_a(x, y, z, true);
    }

    private void setBounds(int meta, double shiftX, double shiftZ) {
        int thickness = thickness(meta);
        double side = (16 - WIDTH[thickness]) / 32.0D;
        double bottom = thickness == TIP && !pointsUp(meta) ? 5.0D / 16.0D : 0.0D;
        double top = thickness == TIP && pointsUp(meta) ? 11.0D / 16.0D : 1.0D;
        setBlockBounds(
            (float) (side + shiftX),
            (float) bottom,
            (float) (side + shiftZ),
            (float) (1.0D - side + shiftX),
            (float) top,
            (float) (1.0D - side + shiftZ));
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        setBounds(world.getBlockMetadata(x, y, z), getOffsetX(x, z), getOffsetZ(x, z));
    }

    @Override
    public void setBlockBoundsForItemRender() {
        setBounds(0, 0.0D, 0.0D);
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

    @Override
    public int damageDropped(int meta) {
        return 0;
    }

    @Override
    public int getDamageValue(World world, int x, int y, int z) {
        return 0;
    }

    /** Placement looks at the player, see {@link ItemBlockSpeleothem}. */
    final int getPlacementMeta(World world, int x, int y, int z, EntityPlayer player) {
        boolean up = player.rotationPitch >= 0.0F;
        if (!isValidPlacement(world, x, y, z, up)) {
            up = !up;
            if (!isValidPlacement(world, x, y, z, up)) return -1;
        }
        return calculateMeta(world, x, y, z, up, !player.isSneaking());
    }
}
