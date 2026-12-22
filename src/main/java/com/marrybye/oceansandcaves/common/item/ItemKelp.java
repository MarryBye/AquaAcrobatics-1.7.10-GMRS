package com.marrybye.oceansandcaves.common.item;

import net.minecraft.block.Block;
import net.minecraft.item.ItemBlock;

import com.marrybye.oceansandcaves.common.AquaCreativeTab;

/**
 * Kelp item: places a kelp plant. Raw kelp is not edible in Minecraft 26.4.
 */
public class ItemKelp extends ItemBlock {

    public ItemKelp(Block block) {
        super(block);
        setTextureName("oceansandcaves:kelp");
        setUnlocalizedName("oceansandcaves.kelp");
        setCreativeTab(AquaCreativeTab.INSTANCE);
    }
}
