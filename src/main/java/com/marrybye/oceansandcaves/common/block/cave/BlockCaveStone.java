package com.marrybye.oceansandcaves.common.block.cave;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;

/** Plain stone of the caves. */
public class BlockCaveStone extends Block {

    public BlockCaveStone(String texture, SoundType sound, float hardness, float explosionResistance) {
        this(Material.rock, "pickaxe", texture, sound, hardness, explosionResistance);
    }

    public BlockCaveStone(Material material, String tool, String texture, SoundType sound, float hardness,
        float explosionResistance) {
        super(material);
        setHardness(hardness);
        // 1.7.10 divides the value by five and multiplies it by three.
        setResistance(explosionResistance * 5.0F / 3.0F);
        setHarvestLevel(tool, 0);
        setStepSound(sound);
        setBlockTextureName("oceansandcaves:" + texture);
    }
}
