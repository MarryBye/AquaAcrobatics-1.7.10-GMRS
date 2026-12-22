package com.marrybye.oceansandcaves.common.block.cave;

import net.minecraft.block.Block;
import net.minecraft.block.BlockStairs;

import com.marrybye.oceansandcaves.common.AquaCreativeTab;

/** Stairs of a cave stone. */
public class BlockCaveStairs extends BlockStairs {

    public BlockCaveStairs(Block base) {
        super(base, 0);
        useNeighborBrightness = true;
        CaveShapes.copyStrength(this, base);
        setCreativeTab(AquaCreativeTab.INSTANCE);
    }
}
