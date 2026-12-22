package com.marrybye.oceansandcaves.common.block.cave;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.block.ModBlocks;
import com.marrybye.oceansandcaves.common.fluid.FluidlogManager;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** 26.4 {@code IcicleBlock}: hangs from packed ice, never joins with one from below and melts near light. */
public class BlockIcicle extends BlockSpeleothem {

    private static final int MAX_LIGHT = 4;
    private static final String[] NAMES = { "tip", "tip_merge", "frustum", "middle", "base" };

    public BlockIcicle() {
        super(CaveMaterial.ICE_DECORATION, "icicle_base", "icicle");
        setHardness(0.5F);
        setResistance(0.8F);
        setStepSound(CaveSound.ICICLE);
    }

    /** 26.4 stores whether an icicle is the attached one; here it follows from the block behind it. */
    @Override
    public String getModel(IBlockAccess world, int x, int y, int z, int meta) {
        boolean attached = world != null && world.getBlock(x, pointsUp(meta) ? y - 1 : y + 1, z) != this;
        return (attached ? "icicle_base_" : "icicle_") + NAMES[thickness(meta)];
    }

    @Override
    public int getModelRotation(int meta) {
        return pointsUp(meta) ? 2 : 0;
    }

    @Override
    public double getMaxOffset() {
        return 0.0D;
    }

    @Override
    protected Block growsFrom() {
        return Blocks.packed_ice;
    }

    @Override
    protected int maxGrowthLength() {
        return 4;
    }

    @Override
    protected boolean growsStalagmites() {
        return false;
    }

    @Override
    public String getLandingSound() {
        return "oceansandcaves:block.icicle.land";
    }

    @Override
    protected boolean canGrow(World world, int x, int y, int z) {
        return super.canGrow(world, x, y, z) && !wouldMelt(world, x, y, z);
    }

    private static boolean isHot(Block block) {
        return block == ModBlocks.magmaBlock && block != null;
    }

    private static boolean wouldMelt(World world, int x, int y, int z) {
        return world.provider.isHellWorld || world.getSavedLightValue(EnumSkyBlock.Block, x, y, z) > MAX_LIGHT
            || isHot(world.getBlock(x, y - 1, z))
            || isHot(world.getBlock(x, y - 2, z));
    }

    @Override
    protected void randomTick(World world, int x, int y, int z, int meta, Random random) {
        boolean root = world.getBlock(x, pointsUp(meta) ? y - 1 : y + 1, z) != this;
        if (root || !wouldMelt(world, x, y, z)) {
            super.randomTick(world, x, y, z, meta, random);
        } else if (!pointsUp(meta) && (!isTip(meta, true) || world.isAirBlock(x, y - 1, z))) {
            dropStalactite(world, x, y, z);
        } else {
            world.func_147480_a(x, y, z, true);
        }
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void randomDisplayTick(World world, int x, int y, int z, Random random) {
        int meta = world.getBlockMetadata(x, y, z);
        if (pointsUp(meta) || thickness(meta) != TIP || random.nextFloat() > 0.02F) return;
        if (FluidlogManager.getWaterLevel(world, x, y, z) >= 0) return;
        world.spawnParticle(
            "blockdust_" + Block.getIdFromBlock(Blocks.snow) + "_0",
            x + 0.5D,
            y + 0.25D,
            z + 0.5D,
            0.0D,
            0.0D,
            0.0D);
    }
}
