package com.marrybye.oceansandcaves.common.block.cave;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.Material;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.common.util.ForgeDirection;

import com.marrybye.oceansandcaves.common.world.cave.CaveVegetation;

/** Moss block. Bone meal spreads it over the stone around, 26.4 feature {@code moss_patch_bonemeal}. */
public class BlockMoss extends Block implements IGrowable {

    public BlockMoss() {
        super(Material.grass);
        setHardness(0.1F);
        setStepSound(CaveSound.MOSS);
        setHarvestLevel("hoe", 0);
        setBlockTextureName("oceansandcaves:moss_block");
    }

    @Override
    public boolean canSustainPlant(IBlockAccess world, int x, int y, int z, ForgeDirection direction,
        IPlantable plantable) {
        return direction == ForgeDirection.UP && CavePlants.growsOnSoil(plantable, world, x, y + 1, z);
    }

    @Override
    public boolean func_149851_a(World world, int x, int y, int z, boolean isClient) {
        return world.isAirBlock(x, y + 1, z);
    }

    @Override
    public boolean func_149852_a(World world, Random random, int x, int y, int z) {
        return true;
    }

    @Override
    public void func_149853_b(World world, Random random, int x, int y, int z) {
        CaveVegetation.spreadMoss(world, random, x, y + 1, z);
    }
}
