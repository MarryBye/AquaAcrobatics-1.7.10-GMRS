package com.marrybye.oceansandcaves.common.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;

/** Packed mud building block (crafted from mud and wheat in Minecraft 26.4). */
public class BlockPackedMud extends Block {

    public BlockPackedMud() {
        super(Material.ground);
        setHardness(1.0F);
        setResistance(3.0F);
        setStepSound(soundTypeGravel);
        setBlockTextureName("oceansandcaves:packed_mud");
    }
}
