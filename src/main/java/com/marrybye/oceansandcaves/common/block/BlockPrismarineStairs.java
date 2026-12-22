package com.marrybye.oceansandcaves.common.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockStairs;

import com.marrybye.oceansandcaves.common.AquaCreativeTab;

public class BlockPrismarineStairs extends BlockStairs {

    public BlockPrismarineStairs(Block base, int meta, String name) {
        super(base, meta);
        setBlockName(name);
        setCreativeTab(AquaCreativeTab.INSTANCE);
        setHardness(1.5F);
        setResistance(10.0F);
        setStepSound(soundTypeStone);
    }
}
