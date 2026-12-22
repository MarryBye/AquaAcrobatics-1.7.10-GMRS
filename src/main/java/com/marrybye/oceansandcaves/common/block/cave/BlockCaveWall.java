package com.marrybye.oceansandcaves.common.block.cave;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockWall;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import com.marrybye.oceansandcaves.common.AquaCreativeTab;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Walls of a family of cave stones with the same sound, one kind per metadata value. */
public class BlockCaveWall extends BlockWall {

    private final Block[] bases;

    public BlockCaveWall(Block[] bases) {
        super(bases[0]);
        this.bases = bases;
        CaveShapes.copyStrength(this, bases[0]);
        setCreativeTab(AquaCreativeTab.INSTANCE);
    }

    private Block base(int meta) {
        return bases[Math.min(meta & 15, bases.length - 1)];
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    @SideOnly(Side.CLIENT)
    @Override
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        for (int meta = 0; meta < bases.length; meta++) list.add(new ItemStack(item, 1, meta));
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        return base(meta).getIcon(side, 0);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        // The icons come from the full blocks.
    }

    /** Item with the name of its kind. */
    public static class ItemWall extends ItemBlock {

        public ItemWall(Block block) {
            super(block);
            setHasSubtypes(true);
            setMaxDamage(0);
        }

        @Override
        public int getMetadata(int damage) {
            return damage;
        }

        @Override
        public String getUnlocalizedName(ItemStack stack) {
            return "tile." + CaveShapes.shapeName(((BlockCaveWall) field_150939_a).base(stack.getItemDamage()), "wall");
        }

        @SideOnly(Side.CLIENT)
        @Override
        public IIcon getIconFromDamage(int damage) {
            return field_150939_a.getIcon(0, damage);
        }
    }
}
