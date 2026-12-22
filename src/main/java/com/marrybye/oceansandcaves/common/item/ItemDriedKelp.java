package com.marrybye.oceansandcaves.common.item;

import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;

public class ItemDriedKelp extends ItemFood {

    public ItemDriedKelp() {
        super(1, 0.3F, false);
        setTextureName("oceansandcaves:dried_kelp");
        setUnlocalizedName("oceansandcaves.dried_kelp");
    }

    /** 26.4 dried kelp eats in 16 ticks (0.8 s) instead of the vanilla 32-tick food duration. */
    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return 16;
    }
}
