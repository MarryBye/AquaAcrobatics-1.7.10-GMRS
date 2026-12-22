package com.marrybye.oceansandcaves.common.block;

import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.marrybye.oceansandcaves.common.fluid.FluidlogManager;
import com.marrybye.oceansandcaves.common.util.WaterHelper;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Upright cross-shaped coral ({@code CoralPlantBlock} / {@code BaseCoralPlantBlock} in Minecraft 26.4).
 *
 * <p>
 * Metadata 0-4 are the five living colours, 5-9 the dead variants. Placed only on a sturdy top face; dies after 60-99
 * ticks when not touching water, and drops only with Silk Touch.
 */
public class BlockCoralPlant extends Block implements IWaterCellBlock {

    public static final int COLOURS = BlockCoral.COLOURS;
    public static final int VARIANTS = BlockCoral.VARIANTS;

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public BlockCoralPlant() {
        // Rock + FluidlogManager waterlogging: underwater coral cells are fluid-logged and render their water
        // volume, while dry coral placed on land has no phantom water cube and dies after the scheduled 60-100 ticks.
        super(Material.rock);
        setHardness(0.0F);
        setStepSound(soundTypeGrass);
        // Matches Minecraft 26.4 BaseCoralPlantBlock.SHAPE = Block.column(12.0, 0.0, 15.0).
        setBlockBounds(2.0F / 16.0F, 0.0F, 2.0F / 16.0F, 14.0F / 16.0F, 15.0F / 16.0F, 14.0F / 16.0F);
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
    public boolean canRenderInPass(int pass) {
        // Cutout coral geometry renders in pass 0; the surrounding water volume renders in pass 1.
        return pass == 0 || pass == 1;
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
        return world.getBlock(x, y - 1, z)
            .isSideSolid(world, x, y - 1, z, ForgeDirection.UP);
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        tryScheduleDieTick(world, x, y, z);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbour) {
        if (!canBlockStay(world, x, y, z)) {
            if (!world.isRemote) {
                Block replacement = replacementBlock(world, x, y, z);
                world.setBlock(x, y, z, replacement, 0, 2);
            }
            return;
        }
        tryScheduleDieTick(world, x, y, z);
    }

    /** True while the coral cell contains water (fluid-log state or a real water neighbour). */
    private static boolean hasCoralWater(World world, int x, int y, int z) {
        return FluidlogManager.isWaterlogged(world, x, y, z) || WaterHelper.isTouchingRealWater(world, x, y, z);
    }

    private static Block replacementBlock(World world, int x, int y, int z) {
        return FluidlogManager.getWaterLevel(world, x, y, z) >= 0 ? Blocks.water : Blocks.air;
    }

    protected void tryScheduleDieTick(World world, int x, int y, int z) {
        if (world.isRemote) return;
        int meta = world.getBlockMetadata(x, y, z) & 15;
        if (meta < COLOURS && !hasCoralWater(world, x, y, z)) {
            world.scheduleBlockUpdate(x, y, z, this, 60 + world.rand.nextInt(40));
        }
    }

    @Override
    public boolean removedByPlayer(World world, EntityPlayer player, int x, int y, int z, boolean willHarvest) {
        Block replacement = replacementBlock(world, x, y, z);
        return world.setBlock(x, y, z, replacement, 0, 3);
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        if (world.isRemote) return;
        int meta = world.getBlockMetadata(x, y, z) & 15;
        if (meta < COLOURS && !hasCoralWater(world, x, y, z)) {
            world.setBlockMetadataWithNotify(x, y, z, meta + COLOURS, 2);
        }
    }

    @Override
    public int quantityDropped(Random random) {
        // Matches Minecraft 26.4: coral plants and fans drop nothing without Silk Touch.
        return 0;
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
            icons[i] = register.registerIcon("oceansandcaves:" + BlockCoral.COLOUR_NAMES[i] + "_coral");
            icons[i + COLOURS] = register.registerIcon("oceansandcaves:dead_" + BlockCoral.COLOUR_NAMES[i] + "_coral");
        }
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        int safe = meta & 15;
        if (safe >= icons.length) safe = 0;
        return icons[safe];
    }

    @Override
    public int getLightValue(IBlockAccess world, int x, int y, int z) {
        return 0;
    }
}
