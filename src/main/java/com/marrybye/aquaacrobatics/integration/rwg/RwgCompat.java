package com.marrybye.aquaacrobatics.integration.rwg;

import java.lang.reflect.Method;

import net.minecraft.world.biome.WorldChunkManager;

/**
 * Soft bridge to the Realistic World Gen fork. RWG exposes its final terrain height through
 * {@code ChunkManagerRealistic.getNoiseAt}; using it gives ocean structures a deterministic anchoring Y in every
 * chunk slice without loading neighbouring chunks.
 */
public final class RwgCompat {

    public static final int UNKNOWN_HEIGHT = Integer.MIN_VALUE;

    private static Class<?> chunkManagerClass;
    private static Method getNoiseAt;

    static {
        try {
            chunkManagerClass = Class.forName("rwg.world.ChunkManagerRealistic");
            getNoiseAt = chunkManagerClass.getMethod("getNoiseAt", int.class, int.class);
        } catch (Throwable ignored) {
            chunkManagerClass = null;
            getNoiseAt = null;
        }
    }

    private RwgCompat() {}

    public static boolean isRwg(WorldChunkManager manager) {
        return manager != null && chunkManagerClass != null && chunkManagerClass.isInstance(manager);
    }

    public static int terrainHeight(WorldChunkManager manager, int x, int z) {
        if (!isRwg(manager) || getNoiseAt == null) {
            return UNKNOWN_HEIGHT;
        }
        try {
            Object value = getNoiseAt.invoke(manager, x, z);
            if (value instanceof Number) {
                return (int) Math.floor(((Number) value).doubleValue());
            }
        } catch (Throwable ignored) {
            // RWG is optional; fall back to the vanilla placement defaults.
        }
        return UNKNOWN_HEIGHT;
    }

    public static boolean isDeepOcean(WorldChunkManager manager, int x, int z) {
        int height = terrainHeight(manager, x, z);
        return height != UNKNOWN_HEIGHT && height <= 42;
    }
}
