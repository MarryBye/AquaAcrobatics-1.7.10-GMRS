package com.marrybye.aquaacrobatics.integration.ae2;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;

import appeng.api.implementations.items.IGrowableCrystal;

public class AE2Integration {

    public static boolean isGrowingCrystal(EntityItem item) {
        if (item == null) return false;
        ItemStack stack = item.getEntityItem();
        return stack != null && stack.getItem() instanceof IGrowableCrystal;
    }
}
