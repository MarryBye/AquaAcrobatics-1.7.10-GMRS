package com.marrybye.oceansandcaves.common.block.cave;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.marrybye.oceansandcaves.common.item.ModItems;

/**
 * Cave vines with glow berries. Bit 0 of the metadata is the berries. The other three bits are the age of the tip:
 * 26.4 counts 25 steps, eight fit here, so a new tip only sometimes gets older and the vines grow equally long.
 */
public class BlockCaveVines extends BlockCaveModel implements IGrowable {

    public static final int BERRIES = 1;
    private static final int MAX_AGE = 7;
    private static final int MODERN_MAX_AGE = 25;
    private static final float BERRY_CHANCE = 0.11F;

    public BlockCaveVines() {
        super(Material.plants, "cave_vines", "glow_berries");
        setStepSound(CaveSound.CAVE_VINES);
        setTickRandomly(true);
        setPixelBounds(14.0D, 0.0D, 16.0D);
    }

    public static boolean hasBerries(int meta) {
        return (meta & BERRIES) != 0;
    }

    /** Metadata of a generated vine, which has almost stopped growing. */
    public static int generatedMeta(Random random) {
        return (6 + random.nextInt(2)) << 1 | (random.nextInt(5) == 0 ? BERRIES : 0);
    }

    @Override
    public String getModel(IBlockAccess world, int x, int y, int z, int meta) {
        boolean body = world != null && world.getBlock(x, y - 1, z) == this;
        return (body ? "cave_vines_plant" : "cave_vines") + (hasBerries(meta) ? "_lit" : "");
    }

    @Override
    public int getLightValue(IBlockAccess world, int x, int y, int z) {
        return world.getBlock(x, y, z) == this && hasBerries(world.getBlockMetadata(x, y, z)) ? 14 : 0;
    }

    @Override
    public boolean isLadder(IBlockAccess world, int x, int y, int z, EntityLivingBase entity) {
        return true;
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        return super.canPlaceBlockAt(world, x, y, z) && canBlockStay(world, x, y, z);
    }

    @Override
    public boolean canBlockStay(World world, int x, int y, int z) {
        Block above = world.getBlock(x, y + 1, z);
        return above == this || above.isSideSolid(world, x, y + 1, z, ForgeDirection.DOWN);
    }

    @Override
    public int onBlockPlaced(World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ, int meta) {
        return world.rand.nextInt(MAX_AGE) << 1;
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbour) {
        if (!world.isRemote && !canBlockStay(world, x, y, z)) world.func_147480_a(x, y, z, true);
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        if (world.isRemote || random.nextDouble() >= 0.1D || y < 2 || !world.isAirBlock(x, y - 1, z)) return;
        int age = world.getBlockMetadata(x, y, z) >> 1;
        if (age >= MAX_AGE) return;
        if (random.nextInt(MODERN_MAX_AGE) < MAX_AGE) age++;
        world.setBlock(x, y - 1, z, this, age << 1 | (random.nextFloat() < BERRY_CHANCE ? BERRIES : 0), 3);
    }

    private void setBerries(World world, int x, int y, int z, boolean berries) {
        int meta = world.getBlockMetadata(x, y, z);
        world.setBlockMetadataWithNotify(x, y, z, berries ? meta | BERRIES : meta & ~BERRIES, 2);
        // Metadata alone does not refresh the light.
        world.func_147451_t(x, y, z);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (!hasBerries(world.getBlockMetadata(x, y, z))) return false;
        if (!world.isRemote) {
            setBerries(world, x, y, z, false);
            dropBlockAsItem(world, x, y, z, new ItemStack(ModItems.glowBerries));
            world.playSoundEffect(
                x + 0.5D,
                y + 0.5D,
                z + 0.5D,
                "oceansandcaves:block.sweet_berry_bush.pick_berries",
                1.0F,
                0.8F + world.rand.nextFloat() * 0.4F);
        }
        return true;
    }

    @Override
    public int quantityDropped(int meta, int fortune, Random random) {
        return hasBerries(meta) ? 1 : 0;
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return ModItems.glowBerries;
    }

    @Override
    public Item getItem(World world, int x, int y, int z) {
        return ModItems.glowBerries;
    }

    @Override
    public boolean func_149851_a(World world, int x, int y, int z, boolean isClient) {
        return !hasBerries(world.getBlockMetadata(x, y, z));
    }

    @Override
    public boolean func_149852_a(World world, Random random, int x, int y, int z) {
        return true;
    }

    @Override
    public void func_149853_b(World world, Random random, int x, int y, int z) {
        setBerries(world, x, y, z, true);
    }
}
