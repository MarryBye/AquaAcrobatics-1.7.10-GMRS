package com.marrybye.aquaacrobatics.common.block;

import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.marrybye.aquaacrobatics.common.util.WaterHelper;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * A coral block. Metadata 0-4 are the five living colours, 5-9 the dead variants.
 */
public class BlockCoral extends Block {

    public static final int COLOURS = 5;
    public static final int VARIANTS = COLOURS * 2;
    public static final String[] COLOUR_NAMES = { "tube", "brain", "bubble", "fire", "horn" };
    public static final String[] VARIANT_NAMES = { "tube", "brain", "bubble", "fire", "horn", "dead_tube", "dead_brain",
        "dead_bubble", "dead_fire", "dead_horn" };

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public BlockCoral() {
        super(Material.rock);
        setHardness(1.5F);
        setResistance(6.0F);
        setStepSound(soundTypeStone);
        setTickRandomly(true);
    }

    public static String variantName(int meta) {
        int safe = meta & 15;
        if (safe >= VARIANTS) safe = 0;
        return VARIANT_NAMES[safe];
    }

    @Override
    public int damageDropped(int meta) {
        int safe = meta & 15;
        // Matches Minecraft 26.4: living coral blocks drop their dead variant unless mined with Silk Touch.
        return safe < COLOURS ? safe + COLOURS : safe;
    }

    @Override
    public boolean canSilkHarvest(World world, EntityPlayer player, int x, int y, int z, int metadata) {
        return true;
    }

    @Override
    protected ItemStack createStackedBlock(int meta) {
        return new ItemStack(this, 1, meta & 15);
    }

    @Override
    public int getDamageValue(World world, int x, int y, int z) {
        return world.getBlockMetadata(x, y, z) & 15;
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        if (world.isRemote) return;
        int meta = world.getBlockMetadata(x, y, z) & 15;
        if (meta < COLOURS && !WaterHelper.isTouchingRealWater(world, x, y, z)) {
            world.setBlockMetadataWithNotify(x, y, z, meta + COLOURS, 2);
        }
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        if (!world.isRemote && (world.getBlockMetadata(x, y, z) & 15) < COLOURS
            && !WaterHelper.isTouchingRealWater(world, x, y, z)) {
            world.scheduleBlockUpdate(x, y, z, this, 60 + world.rand.nextInt(40));
        }
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbour) {
        if (!world.isRemote && (world.getBlockMetadata(x, y, z) & 15) < COLOURS
            && !WaterHelper.isTouchingRealWater(world, x, y, z)) {
            world.scheduleBlockUpdate(x, y, z, this, 60 + world.rand.nextInt(40));
        }
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    @Override
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        for (int meta = 0; meta < VARIANTS; meta++) {
            list.add(new ItemStack(item, 1, meta));
        }
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        icons = new IIcon[VARIANTS];
        for (int i = 0; i < COLOURS; i++) {
            icons[i] = register.registerIcon("aquaacrobatics:" + COLOUR_NAMES[i] + "_coral_block");
            icons[i + COLOURS] = register.registerIcon("aquaacrobatics:dead_" + COLOUR_NAMES[i] + "_coral_block");
        }
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        int safe = meta & 15;
        if (safe >= icons.length) safe = 0;
        return icons[safe];
    }
}
