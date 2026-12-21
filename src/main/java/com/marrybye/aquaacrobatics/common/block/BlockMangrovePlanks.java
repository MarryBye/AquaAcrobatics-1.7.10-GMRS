package com.marrybye.aquaacrobatics.common.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;

/** Mangrove planks. */
public class BlockMangrovePlanks extends Block {

    public BlockMangrovePlanks() {
        super(Material.wood);
        setHardness(2.0F);
        setResistance(3.0F);
        setStepSound(soundTypeWood);
        setBlockTextureName("aquaacrobatics:mangrove_planks");
    }
}
