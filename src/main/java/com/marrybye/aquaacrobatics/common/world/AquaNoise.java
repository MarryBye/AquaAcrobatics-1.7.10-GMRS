package com.marrybye.aquaacrobatics.common.world;

/**
 * Small deterministic value-noise helper used only for Aqua's vegetation patch density (coral/kelp). Temperature and
 * climate selection live exclusively in WorldClimateController.
 */
public final class AquaNoise {

    private AquaNoise() {}

    public static double noiseAt(long worldSeed, int blockX, int blockZ) {
        int x = blockX >> 2;
        int z = blockZ >> 2;
        double noise = 0.70D * valueNoise(x * 0.004D, z * 0.004D, worldSeed)
            + 0.30D * valueNoise(x * 0.011D, z * 0.011D, worldSeed ^ 0x9E3779B97F4A7C15L);
        double belt = Math.sin((z + (worldSeed & 4095L)) * 0.0008D) * 0.25D
            + Math.cos((x - (worldSeed >> 8 & 4095L)) * 0.0006D) * 0.10D;
        return noise + belt;
    }

    private static double valueNoise(double x, double z, long salt) {
        int x0 = floor(x);
        int z0 = floor(z);
        double fx = x - x0;
        double fz = z - z0;
        double sx = fx * fx * (3.0D - 2.0D * fx);
        double sz = fz * fz * (3.0D - 2.0D * fz);
        double v00 = hash(x0, z0, salt);
        double v10 = hash(x0 + 1, z0, salt);
        double v01 = hash(x0, z0 + 1, salt);
        double v11 = hash(x0 + 1, z0 + 1, salt);
        double top = v00 + (v10 - v00) * sx;
        double bottom = v01 + (v11 - v01) * sx;
        return top + (bottom - top) * sz;
    }

    private static double hash(int x, int z, long salt) {
        long h = x * 341873128712L ^ z * 132897987541L ^ salt * 0x9E3779B97F4A7C15L;
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        h *= 0xc4ceb9fe1a85ec53L;
        h ^= h >>> 33;
        return ((h & 0xFFFFFFL) / (double) 0xFFFFFFL) * 2.0D - 1.0D;
    }

    private static int floor(double value) {
        int i = (int) value;
        return value < i ? i - 1 : i;
    }
}
