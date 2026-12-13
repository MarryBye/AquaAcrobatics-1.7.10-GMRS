package com.marrybye.aquaacrobatics.common.world;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

/**
 * Fast, non-cascading world-generation block helper.
 *
 * <p>
 * During {@code IWorldGenerator.generate}, calling {@code world.setBlock(..., 2)} on thousands of underwater blocks
 * triggers cascading chunk generation when crossing chunk borders and causes severe skylight/blocklight BFS
 * flood-fills on every single block. This helper only touches already-loaded chunks and writes directly into
 * {@link ExtendedBlockStorage} for non-tile-entity blocks, then performs a fast chunk-local blocklight propagation pass
 * for light emitters (such as monument Sea Lanterns) so they glow immediately even when neighbour chunks are not yet
 * loaded.
 */
public final class OceanBlockPlacer {

    private static final int[] DX = { 1, -1, 0, 0, 0, 0 };
    private static final int[] DY = { 0, 0, 1, -1, 0, 0 };
    private static final int[] DZ = { 0, 0, 0, 0, 1, -1 };

    private OceanBlockPlacer() {}

    public static boolean isChunkLoaded(World world, int x, int z) {
        return world.getChunkProvider()
            .chunkExists(x >> 4, z >> 4);
    }

    /** Returns the block at (x, y, z) without loading unloaded chunks, or null if the chunk is not loaded. */
    public static Block getBlockLoaded(World world, int x, int y, int z) {
        if (y < 0 || y > 255) return Blocks.air;
        if (!isChunkLoaded(world, x, z)) return null;
        Chunk chunk = world.getChunkFromChunkCoords(x >> 4, z >> 4);
        return chunk.getBlock(x & 15, y, z & 15);
    }

    /**
     * Strictly checks for vanilla water blocks (not underwater plants such as kelp/seagrass/coral that also use
     * {@code Material.water}), preventing vegetation passes from overwriting each other and creating floating kelp.
     */
    public static boolean isWaterLoaded(World world, int x, int y, int z) {
        Block block = getBlockLoaded(world, x, y, z);
        return block == Blocks.water || block == Blocks.flowing_water;
    }

    public static int seaLevel(World world) {
        if (world == null || world.provider == null) return 63;
        return Math.max(40, Math.min(120, world.provider.getAverageGroundLevel() - 1));
    }

    /**
     * Finds the Y coordinate of the ocean floor (the highest opaque non-water, non-air, non-ice block below sea level)
     * strictly within an already-loaded chunk. Returns -1 if the chunk is not loaded or no floor is found.
     */
    public static int findFloorLoaded(World world, int x, int z) {
        if (!isChunkLoaded(world, x, z)) return -1;
        Chunk chunk = world.getChunkFromChunkCoords(x >> 4, z >> 4);
        int lx = x & 15;
        int lz = z & 15;
        int topY = Math.min(253, seaLevel(world) - 1);
        for (int y = topY; y > 2; y--) {
            Block block = chunk.getBlock(lx, y, lz);
            if (block == Blocks.water || block == Blocks.flowing_water || block == Blocks.air || block == Blocks.ice) {
                continue;
            }
            // Kelp, seagrass, coral fans, sea pickles and similar plants are not the sea floor. Anchoring a structure
            // on them is what produced partially buried or crooked monuments and ruins.
            if (!block.isOpaqueCube()) {
                continue;
            }
            return y;
        }
        return -1;
    }

    /**
     * Places a block without causing cascading chunk loads or per-block skylight flood-fills. Tile-entity blocks go
     * through {@code world.setBlock(..., 2)} so their tile entity initializes; light emitters also seed blocklight.
     */
    public static boolean setBlockFast(World world, int x, int y, int z, Block block, int meta) {
        if (y <= 0 || y >= 255 || block == null) return false;
        if (!isChunkLoaded(world, x, z)) return false;

        if (block.hasTileEntity(meta)) {
            return world.setBlock(x, y, z, block, meta, 2);
        }

        Chunk chunk = world.getChunkFromChunkCoords(x >> 4, z >> 4);
        int lx = x & 15;
        int lz = z & 15;
        ExtendedBlockStorage[] arrays = chunk.getBlockStorageArray();
        int storageIdx = y >> 4;
        ExtendedBlockStorage storage = arrays[storageIdx];
        if (storage == null) {
            if (block == Blocks.air) return true;
            storage = new ExtendedBlockStorage(storageIdx << 4, !world.provider.hasNoSky);
            arrays[storageIdx] = storage;
        }
        storage.func_150818_a(lx, y & 15, lz, block);
        storage.setExtBlockMetadata(lx, y & 15, lz, meta & 15);
        int light = block.getLightValue(world, x, y, z);
        if (light > 0) {
            storage.setExtBlocklightValue(lx, y & 15, lz, light);
        }
        chunk.isModified = true;
        return true;
    }

    /**
     * Seals any stray floating {@code Blocks.air} pockets submerged beneath ocean water (above the ocean floor) left by
     * vanilla terrain/cave carving before ocean structures generate. Stops at the first solid block in each column so
     * underground caves beneath the seabed are never touched.
     */
    public static void sealSubmergedAirPockets(World world, int chunkX, int chunkZ) {
        if (!world.getChunkProvider()
            .chunkExists(chunkX, chunkZ)) return;
        Chunk chunk = world.getChunkFromChunkCoords(chunkX, chunkZ);
        ExtendedBlockStorage[] arrays = chunk.getBlockStorageArray();
        boolean modified = false;

        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                boolean seenWater = false;
                int topY = Math.min(253, seaLevel(world) - 1);
                for (int y = topY; y > 2; y--) {
                    ExtendedBlockStorage storage = arrays[y >> 4];
                    Block b = storage == null ? Blocks.air : storage.getBlockByExtId(lx, y & 15, lz);
                    if (b == Blocks.water || b == Blocks.flowing_water) {
                        seenWater = true;
                        continue;
                    }
                    if (b == Blocks.ice) {
                        continue;
                    }
                    if (b == Blocks.air) {
                        if (seenWater) {
                            if (storage == null) {
                                storage = new ExtendedBlockStorage((y >> 4) << 4, !world.provider.hasNoSky);
                                arrays[y >> 4] = storage;
                            }
                            storage.func_150818_a(lx, y & 15, lz, Blocks.water);
                            storage.setExtBlockMetadata(lx, y & 15, lz, 0);
                            modified = true;
                        }
                        continue;
                    }
                    // Hit the ocean floor (first solid/non-water block): stop scanning this column.
                    break;
                }
            }
        }
        if (modified) {
            chunk.isModified = true;
        }
    }

    /**
     * Recomputes the skylight map and propagates all blocklight emitters (such as Sea Lanterns) inside the chunk and
     * any already-loaded neighbour chunks without causing cascading chunk generation or queueing expensive client
     * relight storms.
     */
    public static void relightChunk(World world, int chunkX, int chunkZ) {
        if (!world.getChunkProvider()
            .chunkExists(chunkX, chunkZ)) return;
        Chunk chunk = world.getChunkFromChunkCoords(chunkX, chunkZ);
        chunk.generateSkylightMap();
        propagateChunkBlockLights(world, chunk, chunkX, chunkZ);
        chunk.isModified = true;
    }

    private static void propagateChunkBlockLights(World world, Chunk chunk, int chunkX, int chunkZ) {
        ExtendedBlockStorage[] arrays = chunk.getBlockStorageArray();
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        Block seaPickle = com.marrybye.aquaacrobatics.common.block.ModBlocks.seaPickle;
        for (int s = 0; s < arrays.length; s++) {
            ExtendedBlockStorage storage = arrays[s];
            if (storage == null || storage.isEmpty()) continue;
            int baseY = s << 4;
            for (int ly = 0; ly < 16; ly++) {
                int wy = baseY + ly;
                if (wy <= 0 || wy >= 255) continue;
                for (int lz = 0; lz < 16; lz++) {
                    for (int lx = 0; lx < 16; lx++) {
                        Block b = storage.getBlockByExtId(lx, ly, lz);
                        if (b == Blocks.air || b == Blocks.stone || b == Blocks.water) continue;
                        int lv = b == seaPickle ? b.getLightValue(world, baseX + lx, wy, baseZ + lz)
                            : b.getLightValue();
                        if (lv > 0) {
                            propagateLocalBlockLight(world, baseX + lx, wy, baseZ + lz, lv);
                        }
                    }
                }
            }
        }
    }

    /**
     * Bounded non-cascading BFS that writes blocklight directly into already-loaded chunks so underwater Sea Lanterns,
     * Magma Blocks and Sea Pickles shine brightly right after worldgen without full-chunk relight overhead.
     */
    public static void propagateLocalBlockLight(World world, int startX, int startY, int startZ, int startLight) {
        int[] qx = new int[512];
        int[] qy = new int[512];
        int[] qz = new int[512];
        int[] ql = new int[512];
        int head = 0;
        int tail = 0;

        setBlockLightLoaded(world, startX, startY, startZ, startLight);
        qx[tail] = startX;
        qy[tail] = startY;
        qz[tail] = startZ;
        ql[tail] = startLight;
        tail++;

        while (head < tail) {
            int cx = qx[head];
            int cy = qy[head];
            int cz = qz[head];
            int cl = ql[head];
            head++;
            if (cl <= 1) continue;

            for (int d = 0; d < 6; d++) {
                int nx = cx + DX[d];
                int ny = cy + DY[d];
                int nz = cz + DZ[d];
                if (ny <= 0 || ny >= 255 || !isChunkLoaded(world, nx, nz)) continue;

                Chunk nChunk = world.getChunkFromChunkCoords(nx >> 4, nz >> 4);
                int nlx = nx & 15;
                int nlz = nz & 15;
                Block nb = nChunk.getBlock(nlx, ny, nlz);
                int opacity = Math.max(1, nb.getLightOpacity());
                int nextLight = cl - opacity;
                if (nextLight <= 0) continue;

                int existing = nChunk.getSavedLightValue(EnumSkyBlock.Block, nlx, ny, nlz);
                if (nextLight > existing) {
                    nChunk.setLightValue(EnumSkyBlock.Block, nlx, ny, nlz, nextLight);
                    nChunk.isModified = true;
                    if (tail < qx.length) {
                        qx[tail] = nx;
                        qy[tail] = ny;
                        qz[tail] = nz;
                        ql[tail] = nextLight;
                        tail++;
                    }
                }
            }
        }
    }

    private static void setBlockLightLoaded(World world, int x, int y, int z, int level) {
        if (y <= 0 || y >= 255 || !isChunkLoaded(world, x, z)) return;
        Chunk chunk = world.getChunkFromChunkCoords(x >> 4, z >> 4);
        int lx = x & 15;
        int lz = z & 15;
        if (level > chunk.getSavedLightValue(EnumSkyBlock.Block, lx, y, lz)) {
            chunk.setLightValue(EnumSkyBlock.Block, lx, y, lz, level);
            chunk.isModified = true;
        }
    }
}
