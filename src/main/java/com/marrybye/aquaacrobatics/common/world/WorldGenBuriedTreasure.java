package com.marrybye.aquaacrobatics.common.world;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManager;

/**
 * Buried treasure on beaches: matches the 26.4 {@code buried_treasures} structure set frequency (1%, spacing 1,
 * salt 0, chunk offset 9/9) and the {@code BuriedTreasurePieces} placement of a chest inside the stone/sandstone layer
 * surrounded by soft fill blocks. Only the current chunk is read and written.
 */
public final class WorldGenBuriedTreasure {

    public static final float FREQUENCY = 0.01F;
    /** World-space block offset inside a chunk used for the biome test, chest column and map target. */
    public static final int CHUNK_OFFSET = 8;

    private WorldGenBuriedTreasure() {}

    public static boolean shouldGenerateAt(World world, int chunkX, int chunkZ) {
        WorldChunkManager wcm = world.getWorldChunkManager();
        if (wcm == null) return false;
        long seed = world.getSeed() ^ ((long) chunkX * 341873128712L) ^ ((long) chunkZ * 132897987541L);
        Random rand = new Random(seed);
        if (rand.nextFloat() >= FREQUENCY) return false;
        BiomeGenBase biome = wcm.getBiomeGenAt(chunkX * 16 + CHUNK_OFFSET, chunkZ * 16 + CHUNK_OFFSET);
        return AquaBiomes.isBeach(biome);
    }

    /**
     * Finds the nearest chunk that passes the same deterministic frequency and beach-biome test, without loading
     * chunks. Skips the map's own chunk and buried treasure targets already claimed by another generated map, so
     * different chests in the same area do not all point at one target.
     */
    public static int[] findNearestUnclaimedTarget(World world, int blockX, int blockZ, int maxChunkRadius,
        OceanStructureData data) {
        int centerChunkX = blockX >> 4;
        int centerChunkZ = blockZ >> 4;
        for (int radius = 0; radius <= maxChunkRadius; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    int chunkX = centerChunkX + dx;
                    int chunkZ = centerChunkZ + dz;
                    if (chunkX == centerChunkX && chunkZ == centerChunkZ) continue;
                    int targetX = chunkX * 16 + CHUNK_OFFSET;
                    int targetZ = chunkZ * 16 + CHUNK_OFFSET;
                    if (data != null && data.isTreasureTargetClaimed(targetX, targetZ)) continue;
                    if (shouldGenerateAt(world, chunkX, chunkZ)) {
                        return new int[] { targetX, targetZ };
                    }
                }
            }
        }
        return null;
    }

    public static void tryGenerate(World world, Random random, int chunkX, int chunkZ) {
        if (!shouldGenerateAt(world, chunkX, chunkZ)) return;
        placeTreasure(world, random, chunkX, chunkZ);
    }

    /**
     * Makes sure a treasure map target chunk that is already loaded contains its chest. Unloaded chunks will create
     * it through {@link #tryGenerate} when they are generated. The map's own chunk is skipped to avoid placing a
     * treasure inside the structure that produced the map.
     */
    public static void ensureGenerated(World world, int chunkX, int chunkZ, int sourceChunkX, int sourceChunkZ) {
        if (world == null || world.isRemote) return;
        if (chunkX == sourceChunkX && chunkZ == sourceChunkZ) return;
        int x = chunkX * 16 + CHUNK_OFFSET;
        int z = chunkZ * 16 + CHUNK_OFFSET;
        if (!OceanBlockPlacer.isChunkLoaded(world, x, z)) return;
        if (findChestColumn(world, x, z) >= 0) return;
        Random random = new Random(
            world.getSeed() ^ ((long) chunkX * 0x9E3779B97F4A7C15L) ^ (chunkZ * 0xBF58476D1CE4E5B9L));
        placeTreasure(world, random, chunkX, chunkZ);
    }

    private static int findChestColumn(World world, int x, int z) {
        int seaLevel = OceanBlockPlacer.seaLevel(world);
        int top = Math.min(250, seaLevel + 24);
        for (int y = top; y > 4; y--) {
            Block block = OceanBlockPlacer.getBlockLoaded(world, x, y, z);
            if (block == null) return -1;
            if (block == Blocks.chest) return y;
        }
        return -1;
    }

    private static void placeTreasure(World world, Random random, int chunkX, int chunkZ) {
        int x = chunkX * 16 + CHUNK_OFFSET;
        int z = chunkZ * 16 + CHUNK_OFFSET;
        int seaLevel = OceanBlockPlacer.seaLevel(world);
        int top = Math.min(250, seaLevel + 24);
        int surfaceY = -1;
        for (int y = top; y > 4; y--) {
            Block block = OceanBlockPlacer.getBlockLoaded(world, x, y, z);
            if (block == null) return;
            if (block != Blocks.air && block.getMaterial() != Material.water
                && block.getMaterial() != Material.lava
                && block.getMaterial()
                    .isSolid()) {
                surfaceY = y;
                break;
            }
        }
        if (surfaceY < 6) return;

        int chestY = -1;
        Block chestSoftState = Blocks.sand;
        for (int y = surfaceY; y > 4; y--) {
            Block current = OceanBlockPlacer.getBlockLoaded(world, x, y, z);
            Block below = OceanBlockPlacer.getBlockLoaded(world, x, y - 1, z);
            if (current == null || below == null) return;
            if (below == Blocks.sandstone || below == Blocks.stone
                || below == Blocks.stonebrick
                || below == Blocks.cobblestone) {
                chestY = y;
                chestSoftState = softFillState(current, below);
                break;
            }
        }
        // Beaches whose sand goes straight to gravel/dirt still get a treasure: bury it two blocks below the surface
        // in the same sandy fill instead of silently dropping the map target.
        if (chestY < 0 && surfaceY > 8) {
            chestY = surfaceY - 2;
            Block current = OceanBlockPlacer.getBlockLoaded(world, x, chestY, z);
            Block below = OceanBlockPlacer.getBlockLoaded(world, x, chestY - 1, z);
            if (current == null) return;
            chestSoftState = softFillState(current, below);
        }
        if (chestY < 0) return;

        for (int dir = 0; dir < 6; dir++) {
            int rx = x + (dir == 4 ? -1 : dir == 5 ? 1 : 0);
            int ry = chestY + (dir == 0 ? -1 : dir == 1 ? 1 : 0);
            int rz = z + (dir == 2 ? -1 : dir == 3 ? 1 : 0);
            Block relative = OceanBlockPlacer.getBlockLoaded(world, rx, ry, rz);
            if (relative == null || (relative != Blocks.air && relative.getMaterial() != Material.water
                && relative.getMaterial() != Material.lava)) {
                continue;
            }
            Block belowRelative = OceanBlockPlacer.getBlockLoaded(world, rx, ry - 1, rz);
            if (dir != 1 && (belowRelative == Blocks.air
                || (belowRelative != null && belowRelative.getMaterial() == Material.water))) {
                Block foundation = OceanBlockPlacer.getBlockLoaded(world, x, chestY - 1, z);
                if (foundation != null && foundation != Blocks.air
                    && foundation.getMaterial()
                        .isSolid()) {
                    OceanBlockPlacer.setBlockFast(world, rx, ry, rz, foundation, 0);
                } else {
                    OceanBlockPlacer.setBlockFast(world, rx, ry, rz, Blocks.sand, 0);
                }
            } else {
                OceanBlockPlacer.setBlockFast(world, rx, ry, rz, chestSoftState, 0);
            }
        }

        if (OceanBlockPlacer.getBlockLoaded(world, x, chestY, z) == Blocks.chest) {
            // Already generated (for example by an earlier visit); do not replace its loot.
            return;
        }
        int rotation = new Random(
            world.getSeed() ^ ((long) chunkX * 0x9E3779B97F4A7C15L) ^ (chunkZ * 0xBF58476D1CE4E5B9L)).nextInt(4);
        int meta = ModernStructureTemplate.chestMetaForRotation(rotation);
        if (!OceanBlockPlacer.setBlockFast(world, x, chestY, z, Blocks.chest, meta)) return;
        OceanStructureData.get(world)
            .addBuriedTreasure(x, chestY, z);
        TileEntity tile = world.getTileEntity(x, chestY, z);
        if (!(tile instanceof TileEntityChest)) {
            TileEntityChest chest = new TileEntityChest();
            chest.blockType = Blocks.chest;
            chest.blockMetadata = meta & 15;
            world.setTileEntity(x, chestY, z, chest);
            tile = chest;
        }
        if (tile instanceof TileEntityChest) {
            OceanLoot.fillBuriedTreasure((TileEntityChest) tile, random);
        }
    }

    private static Block softFillState(Block current, Block below) {
        if (current != null && current != Blocks.air
            && current.getMaterial()
                .isSolid())
            return current;
        if (below == Blocks.sandstone || below == Blocks.stone || below == Blocks.stonebrick) return Blocks.sandstone;
        return Blocks.sand;
    }
}
