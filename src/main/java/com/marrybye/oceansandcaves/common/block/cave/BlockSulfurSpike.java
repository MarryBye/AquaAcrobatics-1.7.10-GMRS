package com.marrybye.oceansandcaves.common.block.cave;

import net.minecraft.block.Block;
import net.minecraft.world.IBlockAccess;

/** Stalactites and stalagmites of the sulfur caves, 26.4 {@code SulfurSpikeBlock}. */
public class BlockSulfurSpike extends BlockSpeleothem {

    private static final String[] NAMES = { "tip", "tip_merge", "frustum", "middle", "base" };

    public BlockSulfurSpike() {
        super(CaveMaterial.SULFUR, "sulfur_spike_down_base", "sulfur_spike");
        setHardness(1.5F);
        setResistance(5.0F);
        setHarvestLevel("pickaxe", 0);
        setStepSound(CaveSound.SULFUR_SPIKE);
    }

    @Override
    public String getModel(IBlockAccess world, int x, int y, int z, int meta) {
        return "sulfur_spike_" + (pointsUp(meta) ? "up_" : "down_") + NAMES[thickness(meta)];
    }

    @Override
    protected Block growsFrom() {
        return CaveBlocks.sulfur;
    }

    @Override
    protected int maxGrowthLength() {
        return 2;
    }

    @Override
    protected boolean growsStalagmites() {
        return true;
    }

    @Override
    public String getLandingSound() {
        return "oceansandcaves:block.sulfur_spike.land";
    }
}
