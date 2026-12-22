package com.marrybye.oceansandcaves.common.block.cave;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLeaves;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Item of a block whose plain and flowering kinds share one id. */
public class ItemBlockVariants extends ItemBlock {

    public ItemBlockVariants(Block block) {
        super(block);
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    /** Leaves placed by a player never decay. */
    @Override
    public int getMetadata(int damage) {
        return field_150939_a instanceof BlockLeaves ? damage & 1 | 4 : damage & 1;
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        String name = field_150939_a instanceof BlockLeaves ? "azalea_leaves" : "azalea";
        return "tile." + ((stack.getItemDamage() & 1) != 0 ? "flowering_" : "") + name;
    }

    @SuppressWarnings("rawtypes")
    @SideOnly(Side.CLIENT)
    @Override
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        field_150939_a.getSubBlocks(item, tab, list);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIconFromDamage(int damage) {
        return field_150939_a.getIcon(0, damage);
    }
}
