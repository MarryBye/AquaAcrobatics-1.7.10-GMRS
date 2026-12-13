package com.marrybye.aquaacrobatics.common.block;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.marrybye.aquaacrobatics.common.util.WaterHelper;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Coral, kelp and seagrass all share the same cross-shaped plant renderer.
 */
public class BlockCoralPlant extends Block implements IWaterCellBlock {

    public static final int COLOURS = 5;

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public BlockCoralPlant() {
        super(Material.water);
        setHardness(0.0F);
        setStepSound(soundTypeGrass);
        setBlockBounds(0.1F, 0.0F, 0.1F, 0.9F, 0.9F, 0.9F);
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
        if (below == this || below == ModBlocks.coralBlock
            || below.isSideSolid(world, x, y - 1, z, net.minecraftforge.common.util.ForgeDirection.UP)) {
            return true;
        }
        // Wall-mounted coral fans (placed on sides of coral blocks by WorldGenCoral) can anchor horizontally.
        if (this == ModBlocks.coralFan) {
            return world.getBlock(x + 1, y, z)
                .isOpaqueCube()
                || world.getBlock(x - 1, y, z)
                    .isOpaqueCube()
                || world.getBlock(x, y, z + 1)
                    .isOpaqueCube()
                || world.getBlock(x, y, z - 1)
                    .isOpaqueCube();
        }
        return false;
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbour) {
        if (!canBlockStay(world, x, y, z)) {
            dropBlockAsItem(world, x, y, z, world.getBlockMetadata(x, y, z), 0);
            Block replacement = WaterHelper.isTouchingWater(world, x, y, z) ? net.minecraft.init.Blocks.water
                : net.minecraft.init.Blocks.air;
            world.setBlock(x, y, z, replacement, 0, 2);
        }
    }

    @Override
    public boolean removedByPlayer(World world, net.minecraft.entity.player.EntityPlayer player, int x, int y, int z,
        boolean willHarvest) {
        Block replacement = WaterHelper.isTouchingWater(world, x, y, z) ? net.minecraft.init.Blocks.water
            : net.minecraft.init.Blocks.air;
        return world.setBlock(x, y, z, replacement, 0, 3);
    }

    @Override
    public void updateTick(World world, int x, int y, int z, java.util.Random random) {
        int meta = world.getBlockMetadata(x, y, z);
        if (meta < COLOURS && !WaterHelper.isTouchingWater(world, x, y, z)) {
            world.setBlockMetadataWithNotify(x, y, z, meta + COLOURS, 2);
        }
    }

    @Override
    public int damageDropped(int meta) {
        return meta >= COLOURS ? meta - COLOURS : meta;
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    @Override
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        for (int meta = 0; meta < COLOURS; meta++) list.add(new ItemStack(item, 1, meta));
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        String[] names = { "tube", "brain", "bubble", "fire", "horn" };
        icons = new IIcon[COLOURS * 2];
        for (int i = 0; i < COLOURS; i++) {
            icons[i] = register.registerIcon("aquaacrobatics:" + names[i] + "_coral");
            icons[i + COLOURS] = register.registerIcon("aquaacrobatics:dead_" + names[i] + "_coral");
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
