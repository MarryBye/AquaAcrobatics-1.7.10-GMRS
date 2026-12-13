package com.marrybye.aquaacrobatics.common.world;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

import com.marrybye.aquaacrobatics.common.block.ModBlocks;

/**
 * Direct port of Minecraft 26.4 {@code kelp.json}, {@code kelp_cold.json} (noise_to_count_ratio=120, noise_factor=80)
 * and {@code kelp_warm.json} (noise_to_count_ratio=80, noise_factor=80).
 */
public final class WorldGenKelp {

    private WorldGenKelp() {}

    public static void generate(World world, Random random, int chunkX, int chunkZ, boolean lukewarm) {
        int baseX = chunkX * 16;
        int baseZ = chunkZ * 16;

        // Coherent kelp forest patches mirroring 26.4 noise_based_count (leaving open clearings between kelp forests
        // rather than covering the entire ocean uniformly).
        double noise = GenLayerAquaOceans.climateAt(world.getSeed() ^ 0x13198A2E03707344L, baseX * 3, baseZ * 3);
        double density = Math.max(0.0D, (noise + 0.10D) * 0.65D);
        int ratio = lukewarm ? 16 : 26;
        int count = (int) Math.ceil(density * ratio);
        if (count <= 0) return;

        int seaLevel = OceanBlockPlacer.seaLevel(world);
        for (int i = 0; i < count; i++) {
            int x = baseX + random.nextInt(16);
            int z = baseZ + random.nextInt(16);
            if (!AquaBiomes.isOcean(world.getBiomeGenForCoords(x, z))) continue;
            int floor = OceanBlockPlacer.findFloorLoaded(world, x, z);
            if (floor < 8 || floor > seaLevel - 4) continue;

            Block below = OceanBlockPlacer.getBlockLoaded(world, x, floor, z);
            if (below == null || !below.isOpaqueCube()
                || com.marrybye.aquaacrobatics.common.block.BlockBubbleColumn.isBubbleDownSource(below)
                || below == Blocks.ice) {
                continue;
            }
            if (!OceanBlockPlacer.isWaterLoaded(world, x, floor + 1, z)
                || !OceanBlockPlacer.isWaterLoaded(world, x, floor + 2, z)) {
                continue;
            }

            // 26.4 kelp.json: 0..9 stem blocks + 1 top block with high age.
            int stemHeight = random.nextInt(10);
            int placedTop = -1;
            for (int dy = 1; dy <= stemHeight + 1; dy++) {
                int y = floor + dy;
                if (y >= seaLevel - 1 || !OceanBlockPlacer.isWaterLoaded(world, x, y, z)
                    || !OceanBlockPlacer.isWaterLoaded(world, x, y + 1, z)) {
                    break;
                }
                placedTop = y;
                OceanBlockPlacer.setBlockFast(world, x, y, z, ModBlocks.kelp, Math.min(14, dy));
            }
            if (placedTop > floor) {
                // High age (11..15) mirrors 26.4 age 20..23 so kelp stops near its generated height.
                OceanBlockPlacer.setBlockFast(world, x, placedTop, z, ModBlocks.kelp, 11 + random.nextInt(5));
            }
        }
    }
}
