package com.marrybye.oceansandcaves.common.block;

import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.material.Material;

import com.marrybye.oceansandcaves.common.AquaCreativeTab;

public class BlockMangroveTrapdoor extends BlockTrapDoor {

    public BlockMangroveTrapdoor() {
        super(Material.wood);
        setBlockName("mangrove_trapdoor");
        setBlockTextureName("oceansandcaves:mangrove_trapdoor");
        setCreativeTab(AquaCreativeTab.INSTANCE);
        setHardness(3.0F);
        setStepSound(soundTypeWood);
    }
}
