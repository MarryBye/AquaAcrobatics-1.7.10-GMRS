package com.marrybye.oceansandcaves.common.block;

import java.util.List;

import net.minecraft.block.BlockWall;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import com.marrybye.oceansandcaves.common.AquaCreativeTab;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Mud brick wall reusing the vanilla 1.7.10 wall renderer (render type 32) with its own texture. */
public class BlockMudBrickWall extends BlockWall {

    @SideOnly(Side.CLIENT)
    private IIcon icon;

    public BlockMudBrickWall() {
        super(ModBlocks.mudBricks);
        setBlockName("mud_brick_wall");
        setCreativeTab(AquaCreativeTab.INSTANCE);
    }

    @Override
    public int damageDropped(int meta) {
        return 0;
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    @SideOnly(Side.CLIENT)
    @Override
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        list.add(new ItemStack(item, 1, 0));
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        icon = register.registerIcon("oceansandcaves:mud_bricks");
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        return icon;
    }
}
