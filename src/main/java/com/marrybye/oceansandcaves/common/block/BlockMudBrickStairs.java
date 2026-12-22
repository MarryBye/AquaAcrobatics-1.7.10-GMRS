package com.marrybye.oceansandcaves.common.block;

import net.minecraft.block.BlockStairs;

import com.marrybye.oceansandcaves.common.AquaCreativeTab;

public class BlockMudBrickStairs extends BlockStairs {

    public BlockMudBrickStairs() {
        super(ModBlocks.mudBricks, 0);
        setBlockName("mud_brick_stairs");
        setCreativeTab(AquaCreativeTab.INSTANCE);
        setHardness(1.5F);
        setResistance(3.0F);
        setStepSound(soundTypeStone);
        setHarvestLevel("pickaxe", 0);
    }
}
