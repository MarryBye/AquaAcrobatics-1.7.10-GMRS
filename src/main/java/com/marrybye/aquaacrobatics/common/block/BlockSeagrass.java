package com.marrybye.aquaacrobatics.common.block;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.IShearable;

import com.marrybye.aquaacrobatics.common.item.ModItems;
import com.marrybye.aquaacrobatics.common.util.WaterHelper;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Seagrass. Metadata 0 is the single block, 1 the lower and 2 the upper half of tall seagrass.
 */
public class BlockSeagrass extends Block implements IWaterCellBlock, IShearable {

    @SideOnly(Side.CLIENT)
    private IIcon singleIcon;
    @SideOnly(Side.CLIENT)
    private IIcon bottomIcon;
    @SideOnly(Side.CLIENT)
    private IIcon topIcon;

    public BlockSeagrass() {
        super(Material.water);
        setHardness(0.0F);
        setStepSound(soundTypeGrass);
        setBlockBounds(0.1F, 0.0F, 0.1F, 0.9F, 1.0F, 0.9F);
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public int getRenderType() {
        return 1;
    }

    @Override
    public int getRenderBlockPass() {
        return 1;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return null;
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        return canBlockStay(world, x, y, z);
    }

    @Override
    public boolean canBlockStay(World world, int x, int y, int z) {
        if (!WaterHelper.isTouchingWater(world, x, y, z)) return false;
        Block below = world.getBlock(x, y - 1, z);
        if (below == this) {
            return world.getBlockMetadata(x, y, z) == 2 && world.getBlockMetadata(x, y - 1, z) == 1;
        }
        return below == Blocks.sand || below == Blocks.dirt
            || below == Blocks.gravel
            || below == Blocks.clay
            || below == Blocks.sandstone
            || below.isSideSolid(world, x, y - 1, z, net.minecraftforge.common.util.ForgeDirection.UP);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbour) {
        if (!canBlockStay(world, x, y, z)) {
            Block replacement = WaterHelper.isTouchingWater(world, x, y, z) ? Blocks.water : Blocks.air;
            world.setBlock(x, y, z, replacement, 0, 2);
        }
    }

    @Override
    public boolean removedByPlayer(World world, net.minecraft.entity.player.EntityPlayer player, int x, int y, int z,
        boolean willHarvest) {
        Block replacement = WaterHelper.isTouchingWater(world, x, y, z) ? Blocks.water : Blocks.air;
        return world.setBlock(x, y, z, replacement, 0, 3);
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        // Matches Minecraft 26.4: seagrass drops nothing unless harvested with Shears.
        return null;
    }

    @Override
    public boolean isShearable(ItemStack item, IBlockAccess world, int x, int y, int z) {
        return true;
    }

    @Override
    public ArrayList<ItemStack> onSheared(ItemStack item, IBlockAccess world, int x, int y, int z, int fortune) {
        ArrayList<ItemStack> ret = new ArrayList<ItemStack>();
        ret.add(new ItemStack(ModItems.seagrass, 1, 0));
        return ret;
    }

    @Override
    public int damageDropped(int meta) {
        return 0;
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    @Override
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        list.add(new ItemStack(item, 1, 0));
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        singleIcon = register.registerIcon("aquaacrobatics:seagrass");
        bottomIcon = register.registerIcon("aquaacrobatics:tall_seagrass_bottom");
        topIcon = register.registerIcon("aquaacrobatics:tall_seagrass_top");
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        return meta == 1 ? bottomIcon : meta == 2 ? topIcon : singleIcon;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side) {
        return getIcon(side, world.getBlockMetadata(x, y, z));
    }

    @Override
    public int getLightOpacity(IBlockAccess world, int x, int y, int z) {
        return 1;
    }
}
