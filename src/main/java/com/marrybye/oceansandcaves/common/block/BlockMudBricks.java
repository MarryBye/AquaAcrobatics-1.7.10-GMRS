package com.marrybye.oceansandcaves.common.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;

/** Mud bricks, crafted from four packed mud and used for stairs, slabs and walls. */
public class BlockMudBricks extends Block {

    public BlockMudBricks() {
        super(Material.rock);
        setHardness(1.5F);
        setResistance(3.0F);
        setStepSound(soundTypeStone);
        setBlockTextureName("oceansandcaves:mud_bricks");
        setHarvestLevel("pickaxe", 0);
    }
}
