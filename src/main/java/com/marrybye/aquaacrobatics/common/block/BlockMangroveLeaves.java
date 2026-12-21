package com.marrybye.aquaacrobatics.common.block;

import java.util.Random;

import net.minecraft.block.BlockLeaves;
import net.minecraft.block.IGrowable;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.item.Item;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.marrybye.aquaacrobatics.common.item.ModItems;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Mangrove leaves. Tinted with the 26.4 mangrove foliage colour ({@code 0x8DB127}), drops propagules rarely, and
 * accepts bone meal to grow a hanging mangrove propagule underneath when the block below is air.
 */
public class BlockMangroveLeaves extends BlockLeaves implements IGrowable {

    public static final int FOLIAGE_COLOR = 0x8DB127;

    @SideOnly(Side.CLIENT)
    private IIcon fancyIcon;
    @SideOnly(Side.CLIENT)
    private IIcon fastIcon;

    public BlockMangroveLeaves() {
        super();
        setBlockName("mangrove_leaves");
        setHardness(0.2F);
    }

    @Override
    public String[] func_150125_e() {
        return new String[] { "mangrove" };
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        return this.field_150127_b == 0 ? fancyIcon : fastIcon;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        fancyIcon = register.registerIcon("aquaacrobatics:mangrove_leaves");
        fastIcon = register.registerIcon("aquaacrobatics:mangrove_leaves_opaque");
    }

    @SideOnly(Side.CLIENT)
    @Override
    public int getBlockColor() {
        return FOLIAGE_COLOR;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public int getRenderColor(int meta) {
        return FOLIAGE_COLOR;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public int colorMultiplier(IBlockAccess world, int x, int y, int z) {
        int red = 0;
        int green = 0;
        int blue = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int color = world.getBiomeGenForCoords(x + dx, z + dz)
                    .getBiomeFoliageColor(x + dx, y, z + dz);
                red += (color & 0xFF0000) >> 16;
                green += (color & 0xFF00) >> 8;
                blue += color & 0xFF;
            }
        }
        return ((red / 9) & 0xFF) << 16 | ((green / 9) & 0xFF) << 8 | ((blue / 9) & 0xFF);
    }

    @Override
    public int quantityDropped(Random random) {
        return random.nextInt(20) == 0 ? 1 : 0;
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return ModItems.mangrovePropagule;
    }

    @Override
    public boolean canSilkHarvest(World world, net.minecraft.entity.player.EntityPlayer player, int x, int y, int z,
        int metadata) {
        return true;
    }

    @Override
    public boolean func_149851_a(World world, int x, int y, int z, boolean isClient) {
        return y > 0 && world.isAirBlock(x, y - 1, z);
    }

    @Override
    public boolean func_149852_a(World world, Random random, int x, int y, int z) {
        return true;
    }

    @Override
    public void func_149853_b(World world, Random random, int x, int y, int z) {
        if (y > 0 && world.isAirBlock(x, y - 1, z)) {
            world.setBlock(x, y - 1, z, ModBlocks.mangrovePropagule, BlockMangrovePropagule.HANGING, 3);
        }
    }
}
