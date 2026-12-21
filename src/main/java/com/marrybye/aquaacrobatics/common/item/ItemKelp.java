package com.marrybye.aquaacrobatics.common.item;

import net.minecraft.block.Block;
import net.minecraft.item.ItemBlock;

import com.marrybye.aquaacrobatics.common.AquaCreativeTab;

/**
 * Kelp item: places a kelp plant. Raw kelp is not edible in Minecraft 26.4.
 */
public class ItemKelp extends ItemBlock {

    public ItemKelp(Block block) {
        super(block);
        setTextureName("aquaacrobatics:kelp");
        setUnlocalizedName("aquaacrobatics.kelp");
        setCreativeTab(AquaCreativeTab.INSTANCE);
    }
}
