package com.marrybye.oceansandcaves.common.block.cave;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.marrybye.oceansandcaves.OceansAndCaves;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Spore blossom: hangs from a ceiling and fills the air around with green spores. */
public class BlockSporeBlossom extends BlockCaveModel {

    public BlockSporeBlossom() {
        super(Material.plants, "spore_blossom", null);
        setStepSound(CaveSound.SPORE_BLOSSOM);
        setPixelBounds(12.0D, 13.0D, 16.0D);
    }

    @Override
    public String getModel(IBlockAccess world, int x, int y, int z, int meta) {
        return "spore_blossom";
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        return super.canPlaceBlockAt(world, x, y, z) && canBlockStay(world, x, y, z)
            && !world.getBlock(x, y, z)
                .getMaterial()
                .isLiquid();
    }

    @Override
    public boolean canBlockStay(World world, int x, int y, int z) {
        return world.getBlock(x, y + 1, z)
            .isSideSolid(world, x, y + 1, z, ForgeDirection.DOWN);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbour) {
        if (!world.isRemote && !canBlockStay(world, x, y, z)) world.func_147480_a(x, y, z, true);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void randomDisplayTick(World world, int x, int y, int z, Random random) {
        OceansAndCaves.proxy.spawnSpore(world, x + random.nextDouble(), y + 0.7D, z + random.nextDouble(), true);
        for (int i = 0; i < 14; i++) {
            int spotX = x + random.nextInt(21) - 10;
            int spotY = y - random.nextInt(10);
            int spotZ = z + random.nextInt(21) - 10;
            if (world.getBlock(spotX, spotY, spotZ)
                .isNormalCube()) continue;
            OceansAndCaves.proxy.spawnSpore(
                world,
                spotX + random.nextDouble(),
                spotY + random.nextDouble(),
                spotZ + random.nextDouble(),
                false);
        }
    }
}
