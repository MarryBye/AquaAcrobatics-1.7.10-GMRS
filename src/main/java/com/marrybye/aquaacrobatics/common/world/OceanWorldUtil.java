package com.marrybye.aquaacrobatics.common.world;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

public final class OceanWorldUtil {

    private OceanWorldUtil() {}

    /**
     * Returns the y coordinate of the first non-water block below the ocean surface, reading directly from the chunk
     * to avoid repeated chunk-map lookups during world generation.
     */
    public static int findFloor(World world, int x, int z) {
        Chunk chunk = world.getChunkFromChunkCoords(x >> 4, z >> 4);
        int lx = x & 15;
        int lz = z & 15;
        for (int y = 62; y > 2; y--) {
            Block block = chunk.getBlock(lx, y, lz);
            if (block.getMaterial() == Material.water || block == Blocks.ice || block.getMaterial() == Material.air)
                continue;
            return y;
        }
        return 30;
    }

    public static boolean isWaterAbove(World world, int x, int y, int z) {
        return world.getBlock(x, y, z)
            .getMaterial() == Material.water;
    }

    public static boolean isSeaFloor(Block block) {
        return block == Blocks.sand || block == Blocks.dirt
            || block == Blocks.gravel
            || block == Blocks.clay
            || block == Blocks.sandstone;
    }
}
