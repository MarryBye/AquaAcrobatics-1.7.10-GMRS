package com.marrybye.aquaacrobatics.common;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.init.Items;
import net.minecraft.item.Item;

import com.marrybye.aquaacrobatics.common.enchantment.ModEnchantments;
import com.marrybye.aquaacrobatics.common.item.ModItems;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class AquaCreativeTab extends CreativeTabs {

    public static final AquaCreativeTab INSTANCE = new AquaCreativeTab();

    public AquaCreativeTab() {
        super("aquaacrobatics");
    }

    @SideOnly(Side.CLIENT)
    @Override
    public Item getTabIconItem() {
        return ModItems.nautilusShell;
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    @SideOnly(Side.CLIENT)
    @Override
    public void displayAllReleventItems(List list) {
        super.displayAllReleventItems(list);
        Enchantment[] tridentEnchants = { ModEnchantments.loyalty, ModEnchantments.impaling, ModEnchantments.riptide,
            ModEnchantments.channeling };
        for (Enchantment ench : tridentEnchants) {
            if (ench != null) {
                list.add(Items.enchanted_book.getEnchantedItemStack(new EnchantmentData(ench, ench.getMaxLevel())));
            }
        }
    }
}
