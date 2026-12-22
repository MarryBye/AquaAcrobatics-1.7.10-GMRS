package com.marrybye.oceansandcaves.common.world;

import java.util.Arrays;

import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.EmptyChunk;
import net.minecraft.world.chunk.NibbleArray;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

/**
 * Block light of a whole chunk. Vanilla lights every glowing block of a new chunk one by one and silently skips those
 * whose surroundings of 17 blocks are not loaded yet, which leaves lava lakes in deep caves dark. It also never tells
 * the clients about light that a new chunk sends into its neighbours.
 */
public final class ChunkBlockLight {

    private static final int[] DX = { 1, -1, 0, 0, 0, 0 };
    private static final int[] DY = { 0, 0, 1, -1, 0, 0 };
    private static final int[] DZ = { 0, 0, 0, 0, 1, -1 };

    private final World world;
    private final Chunk chunk;
    private final int minX;
    private final int minZ;
    /** The chunk in the middle of its loaded neighbours; the missing ones are null. */
    private final Chunk[] chunks = new Chunk[9];
    /** Cells to spread: X and Z inside the nine chunks, Y and the light level. */
    private int[] queue = new int[8192];
    private int size;
    private int changedMinX = Integer.MAX_VALUE;
    private int changedMinZ = Integer.MAX_VALUE;
    private int changedMaxX = -1;
    private int changedMaxZ = -1;
    private int changedMinY = 255;
    private int changedMaxY;

    private ChunkBlockLight(Chunk chunk) {
        this.world = chunk.worldObj;
        this.chunk = chunk;
        this.minX = (chunk.xPosition - 1) * 16;
        this.minZ = (chunk.zPosition - 1) * 16;
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                int chunkX = chunk.xPosition + x - 1;
                int chunkZ = chunk.zPosition + z - 1;
                if (x == 1 && z == 1) {
                    this.chunks[4] = chunk;
                } else if (this.world.getChunkProvider()
                    .chunkExists(chunkX, chunkZ)) {
                        Chunk near = this.world.getChunkFromChunkCoords(chunkX, chunkZ);
                        if (!(near instanceof EmptyChunk)) this.chunks[x * 3 + z] = near;
                    }
            }
        }
    }

    /** Server: lights a finished chunk from its own blocks and from the chunks around it. */
    public static void recompute(Chunk chunk) {
        ChunkBlockLight light = new ChunkBlockLight(chunk);
        for (ExtendedBlockStorage storage : chunk.getBlockStorageArray()) {
            if (storage != null) storage.setBlocklightArray(new NibbleArray(4096, 4));
        }
        light.addEmitters();
        light.addNeighbourBorders();
        light.spread();
        chunk.isModified = true;
    }

    /** Client: exchanges light between a received chunk and the chunks around it. */
    public static void join(Chunk chunk) {
        ChunkBlockLight light = new ChunkBlockLight(chunk);
        light.addOwnBorders();
        light.addNeighbourBorders();
        light.spread();
        if (light.changedMaxX < 0) return;
        light.world.markBlockRangeForRenderUpdate(
            light.minX + light.changedMinX,
            light.changedMinY,
            light.minZ + light.changedMinZ,
            light.minX + light.changedMaxX,
            light.changedMaxY,
            light.minZ + light.changedMaxZ);
    }

    private void addEmitters() {
        for (ExtendedBlockStorage storage : this.chunk.getBlockStorageArray()) {
            if (storage == null || storage.isEmpty()) continue;
            int base = storage.getYLocation();
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        Block block = storage.getBlockByExtId(x, y, z);
                        // Opaque blocks do not depend on their position, and there are too many of them to ask.
                        int level = block.isOpaqueCube() ? block.getLightValue()
                            : block.getLightValue(this.world, this.minX + 16 + x, base + y, this.minZ + 16 + z);
                        if (level <= 0) continue;
                        level = Math.min(level, 15);
                        storage.setExtBlocklightValue(x, y, z, level);
                        add(16 + x, base + y, 16 + z, level);
                    }
                }
            }
        }
    }

    private void addOwnBorders() {
        ExtendedBlockStorage[] storages = this.chunk.getBlockStorageArray();
        for (int section = 0; section < 16; section++) {
            if (storages[section] == null) continue;
            for (int i = 0; i < 16; i++) {
                for (int y = 0; y < 16; y++) {
                    addStored(storages[section], 16, section, 16, 0, y, i);
                    addStored(storages[section], 16, section, 16, 15, y, i);
                    addStored(storages[section], 16, section, 16, i, y, 0);
                    addStored(storages[section], 16, section, 16, i, y, 15);
                }
            }
        }
    }

    private void addNeighbourBorders() {
        for (int side = 0; side < 6; side++) {
            if (DY[side] != 0) continue;
            Chunk near = this.chunks[(1 + DX[side]) * 3 + 1 + DZ[side]];
            if (near == null) continue;
            ExtendedBlockStorage[] storages = near.getBlockStorageArray();
            int startX = 16 + DX[side] * 16;
            int startZ = 16 + DZ[side] * 16;
            for (int section = 0; section < 16; section++) {
                if (storages[section] == null) continue;
                for (int i = 0; i < 16; i++) {
                    int x = DX[side] == 0 ? i : DX[side] > 0 ? 0 : 15;
                    int z = DZ[side] == 0 ? i : DZ[side] > 0 ? 0 : 15;
                    for (int y = 0; y < 16; y++) addStored(storages[section], startX, section, startZ, x, y, z);
                }
            }
        }
    }

    private void addStored(ExtendedBlockStorage storage, int startX, int section, int startZ, int x, int y, int z) {
        int level = storage.getExtBlocklightValue(x, y, z);
        if (level > 1) add(startX + x, section << 4 | y, startZ + z, level);
    }

    private void add(int x, int y, int z, int level) {
        if (this.size == this.queue.length) this.queue = Arrays.copyOf(this.queue, this.size * 2);
        this.queue[this.size++] = x << 18 | z << 12 | y << 4 | level;
    }

    private void spread() {
        for (int i = 0; i < this.size; i++) {
            int cell = this.queue[i];
            int level = cell & 15;
            int y = cell >> 4 & 255;
            int z = cell >> 12 & 63;
            int x = cell >> 18;
            if (level < 2) continue;
            for (int side = 0; side < 6; side++) spreadTo(x + DX[side], y + DY[side], z + DZ[side], level);
        }
    }

    private void spreadTo(int x, int y, int z, int from) {
        if (x < 0 || x > 47 || z < 0 || z > 47 || y < 0 || y > 255) return;
        Chunk target = this.chunks[(x >> 4) * 3 + (z >> 4)];
        if (target == null) return;
        ExtendedBlockStorage storage = target.getBlockStorageArray()[y >> 4];
        int level = from - 1;
        if (storage != null) {
            if (storage.getExtBlocklightValue(x & 15, y & 15, z & 15) >= level) return;
            Block block = storage.getBlockByExtId(x & 15, y & 15, z & 15);
            level = from - Math.max(1, block.getLightOpacity(this.world, this.minX + x, y, this.minZ + z));
            if (level <= storage.getExtBlocklightValue(x & 15, y & 15, z & 15)) return;
        } else {
            storage = createSection(target, y >> 4);
        }
        storage.setExtBlocklightValue(x & 15, y & 15, z & 15, level);
        target.isModified = true;
        this.changedMinX = Math.min(this.changedMinX, x);
        this.changedMaxX = Math.max(this.changedMaxX, x);
        this.changedMinY = Math.min(this.changedMinY, y);
        this.changedMaxY = Math.max(this.changedMaxY, y);
        this.changedMinZ = Math.min(this.changedMinZ, z);
        this.changedMaxZ = Math.max(this.changedMaxZ, z);
        if (level > 1) add(x, y, z, level);
    }

    /** Light above the highest blocks needs a section to be stored in, with the skylight it had without one. */
    private ExtendedBlockStorage createSection(Chunk target, int section) {
        boolean sky = !this.world.provider.hasNoSky;
        ExtendedBlockStorage storage = new ExtendedBlockStorage(section << 4, sky);
        if (sky) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    int height = target.getHeightValue(x, z);
                    for (int y = 0; y < 16; y++) {
                        if ((section << 4 | y) >= height) storage.setExtSkylightValue(x, y, z, 15);
                    }
                }
            }
        }
        target.getBlockStorageArray()[section] = storage;
        return storage;
    }
}
