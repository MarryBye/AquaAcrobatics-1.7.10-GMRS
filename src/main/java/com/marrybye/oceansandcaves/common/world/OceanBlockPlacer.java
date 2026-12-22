package com.marrybye.oceansandcaves.common.world;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

import com.marrybye.oceansandcaves.common.block.IWaterCellBlock;
import com.marrybye.oceansandcaves.common.block.ModBlocks;
import com.marrybye.oceansandcaves.common.block.cave.CaveBlocks;
import com.marrybye.oceansandcaves.common.fluid.FluidlogManager;

/**
 * Fast, non-cascading world-generation block helper.
 *
 * <p>
 * During {@code IWorldGenerator.generate}, calling {@code world.setBlock(..., 2)} on thousands of underwater blocks
 * triggers cascading chunk generation when crossing chunk borders and causes severe skylight/blocklight BFS
 * flood-fills on every single block. This helper only touches already-loaded chunks and writes directly into
 * {@link ExtendedBlockStorage} for non-tile-entity blocks; {@link #flushLight} updates the light once afterwards.
 *
 * <p>
 * World generation runs on the server thread only, so the light work pending between {@link #flushLight} calls is kept
 * in plain static collections.
 */
public final class OceanBlockPlacer {

    private static final Map<Chunk, BitSet> TOUCHED_COLUMNS = new IdentityHashMap<>();
    private static final List<int[]> EMITTERS = new ArrayList<>();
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
            // Icebergs hang in the water above the floor.
            if (block == Blocks.packed_ice || block == Blocks.snow || block == ModBlocks.blueIce) continue;
            // Kelp, seagrass, coral fans, sea pickles and similar plants are not the sea floor. Anchoring a structure
            // on them is what produced partially buried or crooked monuments and ruins.
            if (!block.isOpaqueCube()) {
                continue;
            }
            return y;
        }
        return -1;
    }

    /** Nothing grows on the sulfur around the vents of the sea floor. */
    public static boolean isSulfurFloor(Block block) {
        return block == CaveBlocks.sulfur || block == CaveBlocks.cinnabar || block == CaveBlocks.potentSulfur;
    }

    /**
     * Places a block without causing cascading chunk loads or per-block skylight flood-fills. Tile-entity blocks go
     * through {@code world.setBlock(..., 2)} so their tile entity initializes; light emitters also seed blocklight.
     */
    public static boolean setBlockFast(World world, int x, int y, int z, Block block, int meta) {
        if (y <= 0 || y >= 255 || block == null) return false;
        if (!isChunkLoaded(world, x, z)) return false;

        if (block != Blocks.chest && block.hasTileEntity(meta)) {
            return world.setBlock(x, y, z, block, meta, 2);
        }

        Chunk chunk = world.getChunkFromChunkCoords(x >> 4, z >> 4);
        int lx = x & 15;
        int lz = z & 15;
        ExtendedBlockStorage[] arrays = chunk.getBlockStorageArray();
        int storageIdx = y >> 4;
        ExtendedBlockStorage storage = arrays[storageIdx];
        Block previous = storage == null ? Blocks.air : storage.getBlockByExtId(lx, y & 15, lz);
        int previousMeta = storage == null ? 0 : storage.getExtBlockMetadata(lx, y & 15, lz);
        if (storage == null) {
            if (block == Blocks.air) return true;
            storage = new ExtendedBlockStorage(storageIdx << 4, !world.provider.hasNoSky);
            arrays[storageIdx] = storage;
            // A new section starts without any skylight, so every column of the chunk needs it.
            TOUCHED_COLUMNS.computeIfAbsent(chunk, ignored -> new BitSet(256))
                .set(0, 256);
        }
        int previousWaterLevel = previous != null && previous != block
            ? getWorldgenWaterLevel(world, x, y, z, previous, previousMeta)
            : -1;
        storage.func_150818_a(lx, y & 15, lz, block);
        storage.setExtBlockMetadata(lx, y & 15, lz, meta & 15);
        if (FluidlogManager.enabled()) {
            if (previousWaterLevel >= 0 && FluidlogManager.isFluidloggable(block)) {
                // 26.4 RootPlacer/FoliagePlacer look at the fluid in the replaced cell. Water plants (seagrass, kelp,
                // coral, sea pickles, bubble columns) and already waterlogged blocks hold water too, so replacing
                // them must keep the cell waterlogged instead of turning it into a dry pocket underwater.
                FluidlogManager.setWaterloggedWorldgen(world, x, y, z);
            } else if (!FluidlogManager.isFluidloggable(block) && FluidlogManager.isWaterlogged(world, x, y, z)) {
                FluidlogManager.clearWaterloggedWorldgen(world, x, y, z);
            }
        }
        TOUCHED_COLUMNS.computeIfAbsent(chunk, ignored -> new BitSet(256))
            .set(lz << 4 | lx);
        if (block.getLightValue(world, x, y, z) > 0) EMITTERS.add(new int[] { x, y, z });
        // Trees, corals and wrecks reach into neighbour chunks that players may already have received.
        world.markBlockForUpdate(x, y, z);
        if (block == Blocks.chest) {
            ChunkPosition position = new ChunkPosition(lx, y, lz);
            TileEntity existing = (TileEntity) chunk.chunkTileEntityMap.get(position);
            if (!(existing instanceof TileEntityChest)) {
                TileEntityChest chest = new TileEntityChest();
                chest.blockType = Blocks.chest;
                chest.blockMetadata = meta & 15;
                // Worldgen populate runs after Chunk.onChunkLoad(), which is what normally adds chunk tile
                // entities to the world's ticking list. Use World.setTileEntity so generated chests register in
                // loadedTileEntityList (lid animation and chest opening/closing sounds require ticking).
                world.setTileEntity(x, y, z, chest);
            }
        }
        chunk.isModified = true;
        return true;
    }

    /**
     * Liquid level that a world-generation placement replaced, matching the fluid state of the cell: vanilla water
     * and water plants/custom water cells are source cells (level 0), and an existing fluid-log entry keeps its level.
     * Returns -1 for a dry cell.
     */
    private static int getWorldgenWaterLevel(World world, int x, int y, int z, Block block, int meta) {
        if (block.getMaterial() == Material.water) {
            return block instanceof BlockLiquid ? meta & 15 : 0;
        }
        if (block instanceof IWaterCellBlock) return 0;
        return FluidlogManager.enabled() ? FluidlogManager.getWaterLevel(world, x, y, z) : -1;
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
     * Caves that open into water stay dry behind a standing wall of water until something updates it. Starts the flow
     * there, as 26.4 does for fluids next to carved air. The window is centred on the four loaded chunks.
     */
    public static void startFlowIntoCaves(World world, int chunkX, int chunkZ) {
        int seaLevel = seaLevel(world);
        for (int x = chunkX * 16 + 8; x < chunkX * 16 + 24; x++) {
            for (int z = chunkZ * 16 + 8; z < chunkZ * 16 + 24; z++) {
                BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
                if (!AquaBiomes.isOcean(biome) && !AquaBiomes.isRiver(biome) && !AquaBiomes.isMangroveSwamp(biome)) {
                    continue;
                }
                Chunk chunk = world.getChunkFromChunkCoords(x >> 4, z >> 4);
                for (int y = seaLevel - 1; y > 4; y--) {
                    Block block = chunk.getBlock(x & 15, y, z & 15);
                    if (block.isOpaqueCube()) break;
                    if (block != Blocks.water || chunk.getBlockMetadata(x & 15, y, z & 15) != 0) continue;
                    if (isDry(world, x, y - 1, z) || isDry(world, x + 1, y, z)
                        || isDry(world, x - 1, y, z)
                        || isDry(world, x, y, z + 1)
                        || isDry(world, x, y, z - 1)) {
                        world.setBlock(x, y, z, Blocks.flowing_water, 0, 2);
                    }
                }
            }
        }
    }

    private static boolean isDry(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        return block.getMaterial() == Material.air
            || FluidlogManager.enabled() && FluidlogManager.isFluidloggable(block)
                && !FluidlogManager.isWaterlogged(world, x, y, z);
    }

    /**
     * Updates light for everything written since the last call: only the touched columns are recomputed and only the
     * placed emitters are spread. Called once per generator run, so a structure of thousands of blocks costs one pass.
     */
    public static void flushLight(World world) {
        if (!TOUCHED_COLUMNS.isEmpty()) {
            for (Map.Entry<Chunk, BitSet> entry : TOUCHED_COLUMNS.entrySet()) {
                Chunk chunk = entry.getKey();
                BitSet columns = entry.getValue();
                for (int column = columns.nextSetBit(0); column >= 0; column = columns.nextSetBit(column + 1)) {
                    updateColumn(world, chunk, column & 15, column >> 4);
                }
                // Vanilla spreads skylight sideways (under a canopy, for example) on the next tick of the chunk.
                chunk.isLightPopulated = false;
                chunk.isModified = true;
            }
            TOUCHED_COLUMNS.clear();
        }
        if (!EMITTERS.isEmpty()) {
            for (int[] emitter : EMITTERS) {
                int light = getLight(world, emitter[0], emitter[1], emitter[2]);
                if (light > 0) spreadBlockLight(world, emitter[0], emitter[1], emitter[2], light);
            }
            EMITTERS.clear();
        }
    }

    private static int getLight(World world, int x, int y, int z) {
        Block block = getBlockLoaded(world, x, y, z);
        return block == null ? 0 : block.getLightValue(world, x, y, z);
    }

    /** Flood fill that writes blocklight directly into already loaded chunks. */
    private static void spreadBlockLight(World world, int startX, int startY, int startZ, int startLight) {
        setBlockLightLoaded(world, startX, startY, startZ, startLight);
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[] { startX, startY, startZ, startLight });
        int[] cell;
        while ((cell = queue.poll()) != null) {
            if (cell[3] <= 1) continue;
            for (int d = 0; d < 6; d++) {
                int nx = cell[0] + DX[d];
                int ny = cell[1] + DY[d];
                int nz = cell[2] + DZ[d];
                if (ny <= 0 || ny >= 255 || !isChunkLoaded(world, nx, nz)) continue;

                Chunk chunk = world.getChunkFromChunkCoords(nx >> 4, nz >> 4);
                Block block = chunk.getBlock(nx & 15, ny, nz & 15);
                int light = cell[3] - Math.max(1, block.getLightOpacity(world, nx, ny, nz));
                if (light <= 0 || light <= chunk.getSavedLightValue(EnumSkyBlock.Block, nx & 15, ny, nz & 15)) continue;
                chunk.setLightValue(EnumSkyBlock.Block, nx & 15, ny, nz & 15, light);
                chunk.isModified = true;
                queue.add(new int[] { nx, ny, nz, light });
            }
        }
    }

    /** Recomputes the height map and the straight-down skylight of one column, like {@code generateSkylightMap}. */
    private static void updateColumn(World world, Chunk chunk, int lx, int lz) {
        int x = (chunk.xPosition << 4) + lx;
        int z = (chunk.zPosition << 4) + lz;
        int height = chunk.getTopFilledSegment() + 16;
        while (height > 0 && chunk.getBlock(lx, height - 1, lz)
            .getLightOpacity(world, x, height - 1, z) == 0) height--;
        int column = lz << 4 | lx;
        chunk.heightMap[column] = height;
        chunk.precipitationHeightMap[column] = -999;
        if (height < chunk.heightMapMinimum) chunk.heightMapMinimum = height;
        if (world.provider.hasNoSky) return;

        int light = 15;
        ExtendedBlockStorage[] storages = chunk.getBlockStorageArray();
        for (int y = chunk.getTopFilledSegment() + 15; y >= 0; y--) {
            ExtendedBlockStorage storage = storages[y >> 4];
            int opacity = storage == null ? 0
                : storage.getBlockByExtId(lx, y & 15, lz)
                    .getLightOpacity(world, x, y, z);
            if (opacity == 0 && light != 15) opacity = 1;
            light = Math.max(0, light - opacity);
            if (storage != null) storage.setExtSkylightValue(lx, y & 15, lz, light);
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
