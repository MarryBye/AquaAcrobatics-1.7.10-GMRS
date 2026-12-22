package com.marrybye.oceansandcaves.common.item;

import net.minecraft.item.Item;

import com.marrybye.oceansandcaves.common.AquaCreativeTab;

public class ItemAqua extends Item {

    public ItemAqua(String name) {
        setTextureName("oceansandcaves:" + name);
        setUnlocalizedName("oceansandcaves." + name);
        setCreativeTab(AquaCreativeTab.INSTANCE);
    }
}
