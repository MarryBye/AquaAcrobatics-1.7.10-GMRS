package com.marrybye.aquaacrobatics.common.block;

import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.material.Material;

import com.marrybye.aquaacrobatics.common.AquaCreativeTab;

public class BlockMangroveTrapdoor extends BlockTrapDoor {

    public BlockMangroveTrapdoor() {
        super(Material.wood);
        setBlockName("mangrove_trapdoor");
        setBlockTextureName("aquaacrobatics:mangrove_trapdoor");
        setCreativeTab(AquaCreativeTab.INSTANCE);
        setHardness(3.0F);
        setStepSound(soundTypeWood);
    }
}
