package com.marrybye.oceansandcaves.common.fluid;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.WorldSavedData;

/**
 * Per-world water state of waterloggable blocks, indexed by chunk for O(1) chunk watch synchronization.
 *
 * <p>
 * The value is the liquid metadata the cell would have if it were a real liquid block: 0 for a source, 1-7 for a
 * flowing level and 8+ for falling water. Chunk meshing reads this map from worker threads while the game thread syncs
 * waterlogged positions, so all maps are concurrent.
 */
public class FluidlogData extends WorldSavedData {

    private final Map<Long, Byte> levels = new ConcurrentHashMap<>();
    private final Map<Long, Map<Long, Byte>> byChunk = new ConcurrentHashMap<>();
    /** Cells changed since the last client sync, grouped by chunk. Filled on the server only. */
    private final Map<Long, Set<Long>> unsynced;

    /** Used by {@code MapStorage} for the server-side data. */
    public FluidlogData(String name) {
        super(name);
        this.unsynced = new HashMap<>();
    }

    private FluidlogData() {
        super("client");
        this.unsynced = null;
    }

    /** Client-side copy: it only mirrors the server and never has anything to send. */
    static FluidlogData createClientCopy() {
        return new FluidlogData();
    }

    /** Hands over the cells changed since the previous call, or an empty map when nothing changed. */
    Map<Long, Set<Long>> drainUnsynced() {
        if (unsynced == null || unsynced.isEmpty()) return Collections.emptyMap();
        Map<Long, Set<Long>> drained = new HashMap<>(unsynced);
        unsynced.clear();
        return drained;
    }

    private void changed(long chunkKey, long key) {
        markDirty();
        if (unsynced != null) {
            unsynced.computeIfAbsent(chunkKey, ignored -> new HashSet<>())
                .add(key);
        }
    }

    public boolean isEmpty() {
        return levels.isEmpty();
    }

    public boolean hasChunk(int chunkX, int chunkZ) {
        return !byChunk.isEmpty() && byChunk.containsKey(chunkKey(chunkX, chunkZ));
    }

    public boolean contains(long key) {
        return !levels.isEmpty() && levels.containsKey(key);
    }

    public int level(long key) {
        if (levels.isEmpty()) return -1;
        Byte level = levels.get(key);
        return level == null ? -1 : level & 0xFF;
    }

    /**
     * Stores a water level and returns true when the stored value changed.
     */
    public boolean setLevel(long key, int level) {
        byte value = (byte) (level & 0xFF);
        Byte previous = levels.put(key, value);
        long cKey = chunkKey(x(key) >> 4, z(key) >> 4);
        byChunk.compute(cKey, (ignored, chunk) -> {
            if (chunk == null) chunk = new ConcurrentHashMap<>();
            chunk.put(key, value);
            return chunk;
        });
        if (previous == null || previous.byteValue() != value) {
            changed(cKey, key);
            return true;
        }
        return false;
    }

    /** Client only: forgets a chunk that left the view distance; the server sends it again on the next watch. */
    void dropChunk(int chunkX, int chunkZ) {
        Map<Long, Byte> chunk = byChunk.remove(chunkKey(chunkX, chunkZ));
        if (chunk == null) return;
        for (Long key : chunk.keySet()) levels.remove(key);
    }

    public boolean remove(long key) {
        if (levels.remove(key) != null) {
            long cKey = chunkKey(x(key) >> 4, z(key) >> 4);
            byChunk.computeIfPresent(cKey, (ignored, chunk) -> {
                chunk.remove(key);
                return chunk.isEmpty() ? null : chunk;
            });
            changed(cKey, key);
            return true;
        }
        return false;
    }

    public Set<Long> chunkKeys() {
        return byChunk.keySet();
    }

    public Map<Long, Byte> chunkEntries(long chunkKey) {
        Map<Long, Byte> chunk = byChunk.get(chunkKey);
        return chunk == null ? Collections.emptyMap() : chunk;
    }

    public Map<Long, Byte> chunkEntries(int chunkX, int chunkZ) {
        return chunkEntries(chunkKey(chunkX, chunkZ));
    }

    public static int chunkX(long chunkKey) {
        return (int) (chunkKey >> 32);
    }

    public static int chunkZ(long chunkKey) {
        return (int) chunkKey;
    }

    public static long chunkKey(int chunkX, int chunkZ) {
        return (((long) chunkX) << 32) | (chunkZ & 0xFFFFFFFFL);
    }

    public static long key(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
    }

    public static int x(long key) {
        int value = (int) (key >> 38) & 0x3FFFFFF;
        return (value & 0x2000000) != 0 ? value | ~0x3FFFFFF : value;
    }

    public static int z(long key) {
        int value = (int) (key >> 12) & 0x3FFFFFF;
        return (value & 0x2000000) != 0 ? value | ~0x3FFFFFF : value;
    }

    public static int y(long key) {
        return (int) (key & 0xFFF);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        levels.clear();
        byChunk.clear();
        NBTTagList list = tag.getTagList("positions", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            int x = entry.getInteger("x");
            int y = entry.getInteger("y");
            int z = entry.getInteger("z");
            byte level = (byte) (entry.hasKey("level") ? entry.getInteger("level") : 0);
            long key = key(x, y, z);
            levels.put(key, level);
            byChunk.computeIfAbsent(chunkKey(x >> 4, z >> 4), k -> new ConcurrentHashMap<>())
                .put(key, level);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        for (Map.Entry<Long, Byte> entry : levels.entrySet()) {
            NBTTagCompound value = new NBTTagCompound();
            value.setInteger("x", x(entry.getKey()));
            value.setInteger("y", y(entry.getKey()));
            value.setInteger("z", z(entry.getKey()));
            value.setInteger("level", entry.getValue() & 0xFF);
            list.appendTag(value);
        }
        tag.setTag("positions", list);
    }
}
