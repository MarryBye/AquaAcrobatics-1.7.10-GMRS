package com.marrybye.oceansandcaves.common;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.marrybye.oceansandcaves.common.block.ModBlocks;
import com.marrybye.oceansandcaves.common.item.ModItems;

import cpw.mods.fml.common.IFuelHandler;

/** Dried kelp block smelts 20 items (4000 ticks) in the furnace. */
public class AquaFuelHandler implements IFuelHandler {

    @Override
    public int getBurnTime(ItemStack fuel) {
        if (fuel == null || ModBlocks.driedKelpBlock == null) return 0;
        if (fuel.getItem() == Item.getItemFromBlock(ModBlocks.driedKelpBlock)) return 4000;
        if (fuel.getItem() == ModItems.mangrovePropagule) return 100;
        return 0;
    }
}
