package com.marrybye.oceansandcaves.common.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.item.ModItems;
import com.marrybye.oceansandcaves.common.util.WaterHelper;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class BlockKelp extends Block implements IWaterCellBlock, IGrowable {

    public static final int MAX_AGE = 15;

    @SideOnly(Side.CLIENT)
    private IIcon plantIcon;
    @SideOnly(Side.CLIENT)
    private IIcon topIcon;

    public BlockKelp() {
        super(Material.water);
        setHardness(0.0F);
        setStepSound(soundTypeGrass);
        setBlockBounds(0.1F, 0.0F, 0.1F, 0.9F, 1.0F, 0.9F);
        setTickRandomly(true);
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
        // Cutout plant geometry renders in pass 0; the surrounding water volume renders in pass 1.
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
        // The cell itself must be water while placing (or already hold kelp); dry air is never allowed.
        Block current = world.getBlock(x, y, z);
        if (current != this && current.getMaterial() != Material.water) return false;
        Block below = world.getBlock(x, y - 1, z);
        if (below == ModBlocks.magmaBlock || below instanceof BlockMagma
            || below == ModBlocks.bubbleColumn
            || BlockBubbleColumn.isBubbleDownSource(below)) {
            return false;
        }
        return below == this || below == Blocks.sand
            || below == Blocks.dirt
            || below == Blocks.gravel
            || below == Blocks.clay
            || below.isSideSolid(world, x, y - 1, z, net.minecraftforge.common.util.ForgeDirection.UP);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbour) {
        if (!canBlockStay(world, x, y, z)) {
            dropBlockAsItem(world, x, y, z, world.getBlockMetadata(x, y, z), 0);
            world.setBlock(x, y, z, WaterHelper.isTouchingWater(world, x, y, z) ? Blocks.water : Blocks.air, 0, 2);
        }
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        if (world.isRemote) return;
        int meta = world.getBlockMetadata(x, y, z);
        Block above = world.getBlock(x, y + 1, z);
        if (meta >= MAX_AGE || (above != Blocks.water && above != Blocks.flowing_water)) return;
        if (random.nextDouble() >= 0.14D) return;
        world.setBlock(x, y + 1, z, this, meta + 1, 2);
    }

    @Override
    public boolean func_149851_a(World world, int x, int y, int z, boolean isClient) {
        Block above = world.getBlock(x, y + 1, z);
        return (world.getBlockMetadata(x, y, z) & 15) < MAX_AGE
            && (above == Blocks.water || above == Blocks.flowing_water);
    }

    @Override
    public boolean func_149852_a(World world, Random random, int x, int y, int z) {
        return true;
    }

    @Override
    public void func_149853_b(World world, Random random, int x, int y, int z) {
        if (!func_149851_a(world, x, y, z, false)) return;
        int meta = world.getBlockMetadata(x, y, z) & 15;
        world.setBlock(x, y + 1, z, this, Math.min(MAX_AGE, meta + 1), 2);
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        if (!world.isRemote && !canBlockStay(world, x, y, z)) {
            dropBlockAsItem(world, x, y, z, world.getBlockMetadata(x, y, z), 0);
            world.setBlock(x, y, z, WaterHelper.isTouchingWater(world, x, y, z) ? Blocks.water : Blocks.air, 0, 2);
        }
    }

    @Override
    public boolean removedByPlayer(World world, net.minecraft.entity.player.EntityPlayer player, int x, int y, int z,
        boolean willHarvest) {
        Block replacement = WaterHelper.isTouchingWater(world, x, y, z) ? Blocks.water : Blocks.air;
        Boolean previous = AQUA$DROP_UPPER_KELP.get();
        AQUA$DROP_UPPER_KELP.set(player == null || !player.capabilities.isCreativeMode);
        try {
            return world.setBlock(x, y, z, replacement, 0, 3);
        } finally {
            AQUA$DROP_UPPER_KELP.set(previous);
        }
    }

    private static final ThreadLocal<Boolean> AQUA$DROP_UPPER_KELP = ThreadLocal.withInitial(() -> Boolean.TRUE);

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        if (!world.isRemote) {
            boolean drop = !Boolean.FALSE.equals(AQUA$DROP_UPPER_KELP.get());
            for (int above = y + 1; above < world.getHeight() && world.getBlock(x, above, z) == this; above++) {
                if (drop) {
                    dropBlockAsItem(world, x, above, z, world.getBlockMetadata(x, above, z), 0);
                }
                world.setBlock(x, above, z, Blocks.water, 0, 3);
            }
        }
        super.breakBlock(world, x, y, z, block, meta);
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return ModItems.kelp;
    }

    @Override
    public int quantityDropped(Random random) {
        return 1;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public String getItemIconName() {
        return "oceansandcaves:kelp";
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        plantIcon = register.registerIcon("oceansandcaves:kelp_plant");
        topIcon = register.registerIcon("oceansandcaves:kelp");
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        return plantIcon;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side) {
        return world.getBlock(x, y + 1, z) == this ? plantIcon : topIcon;
    }

    @Override
    public int getLightOpacity(IBlockAccess world, int x, int y, int z) {
        return 1;
    }
}
