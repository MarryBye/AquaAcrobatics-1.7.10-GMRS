package com.marrybye.oceansandcaves.common.world;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.block.ModBlocks;

/**
 * Direct port of Minecraft 26.4 {@code seagrass_normal}, {@code seagrass_deep}, {@code seagrass_warm} and
 * {@code seagrass_cold} placement counts and tall-seagrass probabilities.
 */
public final class WorldGenSeagrass {

    private WorldGenSeagrass() {}

    /**
     * 26.4 {@code seagrass_swamp}: 64 attempts per chunk over the ocean floor, with a 60/40 weighted selector between
     * tall seagrass and short seagrass. Tall seagrass needs water in the block above it as well.
     */
    public static void generateSwamp(World world, Random random, int chunkX, int chunkZ) {
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        for (int i = 0; i < 64; i++) {
            int x = baseX + random.nextInt(16);
            int z = baseZ + random.nextInt(16);
            if (!AquaBiomes.isMangroveSwamp(world.getBiomeGenForCoords(x, z))) continue;
            if (!OceanBlockPlacer.isChunkLoaded(world, x, z)) continue;
            int floor = OceanBlockPlacer.findFloorLoaded(world, x, z);
            if (floor < 3) continue;

            Block below = OceanBlockPlacer.getBlockLoaded(world, x, floor, z);
            if (below == null || !below.isOpaqueCube()
                || OceanBlockPlacer.isSulfurFloor(below)
                || com.marrybye.oceansandcaves.common.block.BlockBubbleColumn.isBubbleDownSource(below)
                || below == Blocks.ice) {
                continue;
            }
            if (!OceanBlockPlacer.isWaterLoaded(world, x, floor + 1, z)) continue;

            // seagrass_mid: tall_seagrass weight 60, seagrass weight 40.
            if (random.nextInt(100) < 60) {
                if (!OceanBlockPlacer.isWaterLoaded(world, x, floor + 2, z)) continue;
                OceanBlockPlacer.setBlockFast(world, x, floor + 1, z, ModBlocks.seagrass, 1);
                OceanBlockPlacer.setBlockFast(world, x, floor + 2, z, ModBlocks.seagrass, 2);
            } else {
                OceanBlockPlacer.setBlockFast(world, x, floor + 1, z, ModBlocks.seagrass, 0);
            }
        }
    }

    public static void generate(World world, Random random, int chunkX, int chunkZ, int count, float tallChance) {
        int baseX = chunkX * 16;
        int baseZ = chunkZ * 16;

        int seaLevel = OceanBlockPlacer.seaLevel(world);
        for (int i = 0; i < count; i++) {
            int x = baseX + random.nextInt(16);
            int z = baseZ + random.nextInt(16);
            if (!AquaBiomes.isOcean(world.getBiomeGenForCoords(x, z))) continue;
            int floor = OceanBlockPlacer.findFloorLoaded(world, x, z);
            if (floor < 3 || floor > seaLevel - 3) continue;

            Block below = OceanBlockPlacer.getBlockLoaded(world, x, floor, z);
            if (below == null || !below.isOpaqueCube()
                || OceanBlockPlacer.isSulfurFloor(below)
                || com.marrybye.oceansandcaves.common.block.BlockBubbleColumn.isBubbleDownSource(below)
                || below == Blocks.ice) {
                continue;
            }
            if (!OceanBlockPlacer.isWaterLoaded(world, x, floor + 1, z)) continue;

            if (random.nextFloat() < tallChance && floor + 2 < seaLevel - 1
                && OceanBlockPlacer.isWaterLoaded(world, x, floor + 2, z)) {
                OceanBlockPlacer.setBlockFast(world, x, floor + 1, z, ModBlocks.seagrass, 1);
                OceanBlockPlacer.setBlockFast(world, x, floor + 2, z, ModBlocks.seagrass, 2);
            } else {
                OceanBlockPlacer.setBlockFast(world, x, floor + 1, z, ModBlocks.seagrass, 0);
            }
        }
    }
}
