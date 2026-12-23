package com.marrybye.oceansandcaves.common.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.block.cave.BlockCaveModel;
import com.marrybye.oceansandcaves.common.block.cave.CaveSound;
import com.marrybye.oceansandcaves.common.entity.EntityTadpole;

/** 26.4 {@code FrogspawnBlock}: lies on still water until the tadpoles hatch. */
public class BlockFrogspawn extends BlockCaveModel {

    private static final int MIN_HATCH_TICKS = 3600;
    private static final int MAX_HATCH_TICKS = 12000;

    public BlockFrogspawn() {
        super(Material.plants, "frogspawn", "frogspawn");
        setHardness(0.0F);
        setStepSound(CaveSound.FROGSPAWN);
        setPixelBounds(16.0D, 0.0D, 1.5D);
    }

    @Override
    public String getModel(IBlockAccess world, int x, int y, int z, int meta) {
        return "frogspawn";
    }

    /** Its item has the texture of the block. */
    @Override
    public String getItemIconName() {
        return null;
    }

    public static boolean canStayAt(World world, int x, int y, int z) {
        return world.getBlock(x, y - 1, z)
            .getMaterial() == Material.water && world.getBlockMetadata(x, y - 1, z) == 0;
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        return super.canPlaceBlockAt(world, x, y, z) && canStayAt(world, x, y, z);
    }

    @Override
    public boolean canBlockStay(World world, int x, int y, int z) {
        return canStayAt(world, x, y, z);
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        world.scheduleBlockUpdate(
            x,
            y,
            z,
            this,
            MIN_HATCH_TICKS + world.rand.nextInt(MAX_HATCH_TICKS - MIN_HATCH_TICKS));
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbour) {
        if (!world.isRemote && !canStayAt(world, x, y, z)) world.func_147480_a(x, y, z, false);
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        if (world.isRemote) return;
        world.func_147480_a(x, y, z, false);
        if (!canStayAt(world, x, y, z)) return;
        world.playSoundEffect(x + 0.5D, y, z + 0.5D, "oceansandcaves:block.frogspawn.hatch", 1.0F, 1.0F);
        int count = 2 + random.nextInt(4);
        for (int i = 0; i < count; i++) {
            EntityTadpole tadpole = new EntityTadpole(world);
            tadpole.func_110163_bv();
            tadpole.setLocationAndAngles(
                x + 0.2D + random.nextDouble() * 0.6D,
                y - 0.5D,
                z + 0.2D + random.nextDouble() * 0.6D,
                random.nextFloat() * 360.0F,
                0.0F);
            world.spawnEntityInWorld(tadpole);
        }
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return null;
    }
}
