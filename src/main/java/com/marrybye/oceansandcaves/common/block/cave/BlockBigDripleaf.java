package com.marrybye.oceansandcaves.common.block.cave;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * Big dripleaf: carries an entity for a moment, tilts and drops it. The low two bits of the metadata are the facing in
 * the order south, west, north, east, the next two the tilt.
 */
public class BlockBigDripleaf extends BlockCaveModel implements IGrowable {

    private static final int NONE = 0;
    private static final int UNSTABLE = 1;
    private static final int PARTIAL = 2;
    private static final int FULL = 3;
    /** Ticks until the next tilt. */
    private static final int[] DELAY = { 0, 10, 10, 100 };
    private static final String[] MODELS = { "big_dripleaf", "big_dripleaf", "big_dripleaf_partial_tilt",
        "big_dripleaf_full_tilt" };

    public BlockBigDripleaf() {
        super(CaveMaterial.WATER_PLANT, "big_dripleaf_top", null);
        setHardness(0.1F);
        setStepSound(CaveSound.BIG_DRIPLEAF);
    }

    static int modelRotation(int meta) {
        return ((meta + 2) & 3) << 2;
    }

    /** The stem stands four pixels behind the middle of the block. */
    static float[] stemCentre(int meta) {
        return switch (meta & 3) {
            case 0 -> new float[] { 0.5F, 0.25F };
            case 1 -> new float[] { 0.75F, 0.5F };
            case 2 -> new float[] { 0.5F, 0.75F };
            default -> new float[] { 0.25F, 0.5F };
        };
    }

    private static int tilt(int meta) {
        return meta >> 2 & 3;
    }

    @Override
    public String getModel(IBlockAccess world, int x, int y, int z, int meta) {
        return MODELS[tilt(meta)];
    }

    @Override
    public int getModelRotation(int meta) {
        return modelRotation(meta);
    }

    private static double leafTop(int meta) {
        return switch (tilt(meta)) {
            case PARTIAL -> 13.0D / 16.0D;
            case FULL -> 0.0D;
            default -> 15.0D / 16.0D;
        };
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        double top = leafTop(world.getBlockMetadata(x, y, z));
        return top == 0.0D ? null : AxisAlignedBB.getBoundingBox(x, y + 11.0D / 16.0D, z, x + 1.0D, y + top, z + 1.0D);
    }

    static boolean canGrowInto(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        return y < 256 && (world.isAirBlock(x, y, z) || block == Blocks.water
            || block == Blocks.flowing_water
            || block == CaveBlocks.smallDripleaf);
    }

    static void growUp(World world, int x, int y, int z) {
        if (!canGrowInto(world, x, y + 1, z)) return;
        int facing = world.getBlockMetadata(x, y, z) & 3;
        world.setBlock(x, y, z, CaveBlocks.bigDripleafStem, facing, 3);
        world.setBlock(x, y + 1, z, CaveBlocks.bigDripleaf, facing, 3);
    }

    /** 26.4 {@code placeWithRandomHeight}: what a small dripleaf turns into. */
    static void placeRandomHeight(World world, Random random, int x, int y, int z, int facing) {
        int wanted = 2 + random.nextInt(4);
        int height = 0;
        while (height < wanted && canGrowInto(world, x, y + height, z)) height++;
        for (int i = 0; i < height - 1; i++) {
            world.setBlock(x, y + i, z, CaveBlocks.bigDripleafStem, facing, 2);
        }
        if (height > 0) world.setBlock(x, y + height - 1, z, CaveBlocks.bigDripleaf, facing, 3);
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        return super.canPlaceBlockAt(world, x, y, z) && canBlockStay(world, x, y, z);
    }

    @Override
    public boolean canBlockStay(World world, int x, int y, int z) {
        Block below = world.getBlock(x, y - 1, z);
        return below == this || below == CaveBlocks.bigDripleafStem
            || CavePlants.supportsBigDripleaf(world, x, y - 1, z);
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        int facing = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) + 2 & 3;
        Block below = world.getBlock(x, y - 1, z);
        if (below == this || below == CaveBlocks.bigDripleafStem) facing = world.getBlockMetadata(x, y - 1, z) & 3;
        world.setBlockMetadataWithNotify(x, y, z, facing, 2);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbour) {
        if (world.isRemote) return;
        if (!canBlockStay(world, x, y, z)) {
            world.func_147480_a(x, y, z, true);
            return;
        }
        int meta = world.getBlockMetadata(x, y, z);
        if (world.getBlock(x, y + 1, z) == this) {
            world.setBlock(x, y, z, CaveBlocks.bigDripleafStem, meta & 3, 3);
        } else if (tilt(meta) != NONE && world.isBlockIndirectlyGettingPowered(x, y, z)) {
            resetTilt(world, x, y, z, meta);
        }
    }

    @Override
    public void onEntityCollidedWithBlock(World world, int x, int y, int z, Entity entity) {
        if (world.isRemote) return;
        int meta = world.getBlockMetadata(x, y, z);
        if (entity instanceof IProjectile) {
            if (tilt(meta) != FULL) setTilt(world, x, y, z, meta, FULL, true);
        } else if (tilt(meta) == NONE && entity.onGround
            && entity.boundingBox.minY > y + 0.6875D
            && !world.isBlockIndirectlyGettingPowered(x, y, z)) {
                setTilt(world, x, y, z, meta, UNSTABLE, false);
            }
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        if (world.isRemote) return;
        int meta = world.getBlockMetadata(x, y, z);
        int tilt = tilt(meta);
        if (tilt == FULL || world.isBlockIndirectlyGettingPowered(x, y, z)) resetTilt(world, x, y, z, meta);
        else if (tilt != NONE) setTilt(world, x, y, z, meta, tilt + 1, true);
    }

    private void setTilt(World world, int x, int y, int z, int meta, int tilt, boolean sound) {
        world.setBlockMetadataWithNotify(x, y, z, meta & 3 | tilt << 2, 2);
        if (sound) playTiltSound(world, x, y, z, "tilt_down");
        world.scheduleBlockUpdate(x, y, z, this, DELAY[tilt]);
    }

    private static void resetTilt(World world, int x, int y, int z, int meta) {
        if (tilt(meta) == NONE) return;
        world.setBlockMetadataWithNotify(x, y, z, meta & 3, 2);
        playTiltSound(world, x, y, z, "tilt_up");
    }

    private static void playTiltSound(World world, int x, int y, int z, String sound) {
        world.playSoundEffect(
            x + 0.5D,
            y + 0.5D,
            z + 0.5D,
            "oceansandcaves:block.big_dripleaf." + sound,
            1.0F,
            0.8F + world.rand.nextFloat() * 0.4F);
    }

    @Override
    public boolean func_149851_a(World world, int x, int y, int z, boolean isClient) {
        return canGrowInto(world, x, y + 1, z);
    }

    @Override
    public boolean func_149852_a(World world, Random random, int x, int y, int z) {
        return true;
    }

    @Override
    public void func_149853_b(World world, Random random, int x, int y, int z) {
        growUp(world, x, y, z);
    }
}
