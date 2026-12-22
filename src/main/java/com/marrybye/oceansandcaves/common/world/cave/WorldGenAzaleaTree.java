package com.marrybye.oceansandcaves.common.world.cave;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.block.cave.CaveBlocks;
import com.marrybye.oceansandcaves.common.world.OceanBlockPlacer;

/** 26.4 {@code azalea_tree}: {@code BendingTrunkPlacer} with {@code RandomSpreadFoliagePlacer}. */
public final class WorldGenAzaleaTree {

    private static final int[] DX = { 0, -1, 0, 1 };
    private static final int[] DZ = { 1, 0, -1, 0 };

    private WorldGenAzaleaTree() {}

    /** Grows a tree in a finished world. */
    public static boolean grow(World world, Random random, int x, int y, int z) {
        boolean grown = generate(world, random, x, y, z);
        OceanBlockPlacer.flushLight(world);
        return grown;
    }

    /** {@code replaceable_by_trees}. */
    static boolean isFree(Block block) {
        if (block == null) return false;
        Material material = block.getMaterial();
        return material == Material.air || material == Material.leaves
            || material == Material.plants
            || material == Material.vine
            || CaveTerrain.isWater(block)
            || block == CaveBlocks.hangingRoots;
    }

    static boolean generate(World world, Random random, int x, int y, int z) {
        int height = 4 + random.nextInt(3);
        for (int i = 0; i <= height + 1; i++) {
            int radius = i < 1 ? 0 : 1;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (!isFree(CaveTerrain.get(world, x + dx, y + i, z + dz))) return false;
                }
            }
        }
        CaveTerrain.set(world, x, y - 1, z, CaveBlocks.rootedDirt, 0);
        int side = random.nextInt(4);
        int top = height - 1;
        List<int[]> foliage = new ArrayList<>();
        int px = x;
        int py = y;
        int pz = z;
        for (int i = 0; i <= top; i++) {
            if (i + 1 >= top + random.nextInt(2)) {
                px += DX[side];
                pz += DZ[side];
            }
            placeLog(world, px, py, pz);
            if (i >= 3) foliage.add(new int[] { px, py, pz });
            py++;
        }
        int bend = 1 + random.nextInt(2);
        for (int i = 0; i <= bend; i++) {
            placeLog(world, px, py, pz);
            foliage.add(new int[] { px, py, pz });
            px += DX[side];
            pz += DZ[side];
        }
        for (int[] point : foliage) {
            for (int i = 0; i < 50; i++) {
                int lx = point[0] + random.nextInt(3) - random.nextInt(3);
                int ly = point[1] + random.nextInt(2) - random.nextInt(2);
                int lz = point[2] + random.nextInt(3) - random.nextInt(3);
                if (isFree(CaveTerrain.get(world, lx, ly, lz))) {
                    CaveTerrain.set(world, lx, ly, lz, CaveBlocks.azaleaLeaves, random.nextInt(4) == 0 ? 1 : 0);
                }
            }
        }
        return true;
    }

    private static void placeLog(World world, int x, int y, int z) {
        if (isFree(CaveTerrain.get(world, x, y, z))) CaveTerrain.set(world, x, y, z, Blocks.log, 0);
    }
}
