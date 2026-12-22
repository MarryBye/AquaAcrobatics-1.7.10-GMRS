package com.marrybye.oceansandcaves.common.block;

import net.minecraft.block.BlockStairs;

import com.marrybye.oceansandcaves.common.AquaCreativeTab;

public class BlockMangroveStairs extends BlockStairs {

    public BlockMangroveStairs() {
        super(ModBlocks.mangrovePlanks, 0);
        setBlockName("mangrove_stairs");
        setCreativeTab(AquaCreativeTab.INSTANCE);
        setHardness(2.0F);
        setResistance(3.0F);
        setStepSound(soundTypeWood);
    }
}
