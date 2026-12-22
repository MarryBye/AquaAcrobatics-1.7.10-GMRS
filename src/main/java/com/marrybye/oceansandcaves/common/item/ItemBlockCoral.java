package com.marrybye.oceansandcaves.common.item;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;

import com.marrybye.oceansandcaves.common.block.BlockCoral;

/**
 * Metadata item block for coral blocks, coral plants, and coral fans so each of the 10 living/dead variants has its own
 * translation key.
 */
public class ItemBlockCoral extends ItemBlockMetadata {

    public ItemBlockCoral(Block block) {
        super(block);
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return getUnlocalizedName() + "." + BlockCoral.variantName(stack.getItemDamage());
    }
}
