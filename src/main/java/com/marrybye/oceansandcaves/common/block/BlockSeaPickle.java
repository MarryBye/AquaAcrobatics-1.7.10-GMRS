package com.marrybye.oceansandcaves.common.block;

import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.fluid.FluidlogManager;
import com.marrybye.oceansandcaves.common.item.ModItems;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class BlockSeaPickle extends Block implements IWaterCellBlock, IGrowable {

    @SideOnly(Side.CLIENT)
    private IIcon icon;

    public BlockSeaPickle() {
        // Rock material with fluid-log waterlogging: dry sea pickles on land use the dry model (no phantom water),
        // underwater cells are waterlogged and render their water volume through FluidlogManager.
        super(Material.rock);
        setHardness(0.0F);
        setStepSound(soundTypeGrass);
        setTickRandomly(true);
    }

    public static int count(int meta) {
        return (meta & 3) + 1;
    }

    public static boolean dead(int meta) {
        return (meta & 4) != 0;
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
        return AquaRenderTypes.seaPickle;
    }

    @Override
    public int getRenderBlockPass() {
        return 1;
    }

    @Override
    public boolean canRenderInPass(int pass) {
        // Pickle geometry renders in pass 0; the contained water volume renders in pass 1.
        return pass == 0 || pass == 1;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return null;
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        int count = count(world.getBlockMetadata(x, y, z));
        float width = 0.15F + count * 0.06F;
        float height = 0.15F + count * 0.05F;
        setBlockBounds(0.5F - width, 0.0F, 0.5F - width, 0.5F + width, height, 0.5F + width);
    }

    @Override
    public AxisAlignedBB getSelectedBoundingBoxFromPool(World world, int x, int y, int z) {
        setBlockBoundsBasedOnState(world, x, y, z);
        return AxisAlignedBB
            .getBoundingBox(x + this.minX, y + this.minY, z + this.minZ, x + this.maxX, y + this.maxY, z + this.maxZ);
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        return canBlockStay(world, x, y, z);
    }

    @Override
    public boolean canBlockStay(World world, int x, int y, int z) {
        return world.getBlock(x, y - 1, z)
            .isSideSolid(world, x, y - 1, z, net.minecraftforge.common.util.ForgeDirection.UP);
    }

    private static boolean hasPickleWater(World world, int x, int y, int z) {
        return FluidlogManager.getWaterLevel(world, x, y, z) >= 0;
    }

    private static Block pickleReplacement(World world, int x, int y, int z) {
        return FluidlogManager.getWaterLevel(world, x, y, z) >= 0 ? net.minecraft.init.Blocks.water
            : net.minecraft.init.Blocks.air;
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        if (!world.isRemote) {
            updateTick(world, x, y, z, world.rand);
        }
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbour) {
        if (world.isRemote) return;
        if (!canBlockStay(world, x, y, z)) {
            dropBlockAsItem(world, x, y, z, world.getBlockMetadata(x, y, z), 0);
            world.setBlock(x, y, z, pickleReplacement(world, x, y, z), 0, 2);
            return;
        }
        updateTick(world, x, y, z, world.rand);
    }

    @Override
    public boolean removedByPlayer(World world, EntityPlayer player, int x, int y, int z, boolean willHarvest) {
        return world.setBlock(x, y, z, pickleReplacement(world, x, y, z), 0, 3);
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        if (world.isRemote) return;
        int meta = world.getBlockMetadata(x, y, z);
        boolean water = hasPickleWater(world, x, y, z);
        if (!water && !dead(meta)) {
            world.setBlockMetadataWithNotify(x, y, z, meta | 4, 2);
            world.updateLightByType(EnumSkyBlock.Block, x, y, z);
        } else if (water && dead(meta)) {
            world.setBlockMetadataWithNotify(x, y, z, meta & ~4, 2);
            world.updateLightByType(EnumSkyBlock.Block, x, y, z);
        }
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        ItemStack held = player.getCurrentEquippedItem();
        int meta = world.getBlockMetadata(x, y, z);
        if (held == null || held.getItem() != Item.getItemFromBlock(this) || count(meta) >= 4) return false;
        if (!world.isRemote) {
            world.setBlockMetadataWithNotify(x, y, z, (meta & 4) | (count(meta)), 2);
            world.updateLightByType(EnumSkyBlock.Block, x, y, z);
            if (!player.capabilities.isCreativeMode) {
                held.stackSize--;
                if (held.stackSize <= 0) player.setCurrentItemOrArmor(0, null);
            }
        }
        return true;
    }

    @Override
    public int getLightValue(IBlockAccess world, int x, int y, int z) {
        int meta = world.getBlockMetadata(x, y, z);
        if (dead(meta)) return 0;
        if (FluidlogManager.getWaterLevel(world, x, y, z) < 0) return 0;
        return 6 + 3 * (count(meta) - 1);
    }

    @Override
    public boolean func_149851_a(World world, int x, int y, int z, boolean isClient) {
        return FluidlogManager.getWaterLevel(world, x, y, z) >= 0 && count(world.getBlockMetadata(x, y, z)) < 4;
    }

    @Override
    public boolean func_149852_a(World world, Random random, int x, int y, int z) {
        return true;
    }

    @Override
    public void func_149853_b(World world, Random random, int x, int y, int z) {
        int meta = world.getBlockMetadata(x, y, z);
        int count = count(meta);
        if (count >= 4) return;
        int newMeta = (meta & ~3) | count;
        world.setBlockMetadataWithNotify(x, y, z, newMeta, 2);
        world.updateLightByType(EnumSkyBlock.Block, x, y, z);
    }

    @Override
    public int damageDropped(int meta) {
        return 0;
    }

    @Override
    public int quantityDropped(int meta, int fortune, Random random) {
        return count(meta);
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return ModItems.seaPickle;
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    @Override
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        list.add(new ItemStack(item, 1, 0));
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        icon = register.registerIcon("oceansandcaves:sea_pickle");
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        return icon;
    }

    @Override
    public int getLightOpacity(IBlockAccess world, int x, int y, int z) {
        return 1;
    }
}
