package com.marrybye.oceansandcaves.common.block.cave;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.Material;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.common.util.ForgeDirection;

/** Rooted dirt. Bone meal grows hanging roots under it; a hoe turns it into dirt, see {@code CaveInteractions}. */
public class BlockRootedDirt extends Block implements IGrowable {

    public BlockRootedDirt() {
        super(Material.ground);
        setHardness(0.5F);
        setStepSound(CaveSound.ROOTED_DIRT);
        setHarvestLevel("shovel", 0);
        setBlockTextureName("oceansandcaves:rooted_dirt");
    }

    @Override
    public boolean canSustainPlant(IBlockAccess world, int x, int y, int z, ForgeDirection direction,
        IPlantable plantable) {
        return direction == ForgeDirection.UP && CavePlants.growsOnSoil(plantable, world, x, y + 1, z);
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
        world.setBlock(x, y - 1, z, CaveBlocks.hangingRoots, 0, 3);
    }
}
