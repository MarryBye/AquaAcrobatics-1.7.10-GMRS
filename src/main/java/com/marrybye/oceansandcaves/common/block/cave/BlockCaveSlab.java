package com.marrybye.oceansandcaves.common.block.cave;

import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockSlab;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.AquaCreativeTab;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Slabs of a family of cave stones with the same sound, one kind per metadata value. */
public class BlockCaveSlab extends BlockSlab {

    private final Block[] bases;
    /** The single slab that a double one drops, null for the single slab itself. */
    private final BlockCaveSlab single;

    public BlockCaveSlab(Block[] bases, BlockCaveSlab single) {
        super(single != null, bases[0].getMaterial());
        this.bases = bases;
        this.single = single;
        useNeighborBrightness = single == null;
        CaveShapes.copyStrength(this, bases[0]);
        if (single == null) setCreativeTab(AquaCreativeTab.INSTANCE);
    }

    private Item item() {
        return Item.getItemFromBlock(single == null ? this : single);
    }

    private int kind(int meta) {
        return Math.min(meta & 7, bases.length - 1);
    }

    @Override
    public String func_150002_b(int meta) {
        return "tile." + CaveShapes.shapeName(bases[kind(meta)], "slab");
    }

    @Override
    public int damageDropped(int meta) {
        return kind(meta);
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return item();
    }

    @Override
    protected ItemStack createStackedBlock(int meta) {
        return new ItemStack(item(), 2, kind(meta));
    }

    @Override
    public float getExplosionResistance(Entity entity) {
        return bases[0].getExplosionResistance(entity);
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    @SideOnly(Side.CLIENT)
    @Override
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        if (single != null) return;
        for (int meta = 0; meta < bases.length; meta++) list.add(new ItemStack(item, 1, meta));
    }

    @SideOnly(Side.CLIENT)
    @Override
    public Item getItem(World world, int x, int y, int z) {
        return item();
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        return bases[kind(meta)].getIcon(side, 0);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        // The icons come from the full blocks.
    }
}
