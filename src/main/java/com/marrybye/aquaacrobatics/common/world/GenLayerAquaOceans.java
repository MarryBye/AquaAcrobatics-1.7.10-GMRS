package com.marrybye.aquaacrobatics.common.world;

import java.util.Locale;

import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.gen.layer.GenLayer;
import net.minecraft.world.gen.layer.GenLayerVoronoiZoom;
import net.minecraft.world.gen.layer.IntCache;

import com.marrybye.aquaacrobatics.config.ConfigHandler;

/**
 * Final biome layer that replaces vanilla oceans and rivers with the modern temperature variants.
 *
 * <p>
 * The temperature is a low frequency field, not a per-cell roll: neighbouring cells share the same climate, so a warm
 * ocean is a real region instead of scattered single-cell speckles. The 1:4 layer is later expanded by the voronoi
 * zoom,
 * which keeps the coastlines smooth. Climate selection is also blended with the temperature of nearby land biomes so a
 * polar coastline cannot turn into a warm ocean. Vanilla frozen oceans always stay in the frozen branch.
 * </p>
 */
public class GenLayerAquaOceans extends GenLayer {

    private static final int[][] LAND_SAMPLE_OFFSETS = { { 2, 0 }, { -2, 0 }, { 0, 2 }, { 0, -2 }, { 2, 2 }, { -2, -2 },
        { 2, -2 }, { -2, 2 }, { 4, 0 }, { -4, 0 }, { 0, 4 }, { 0, -4 } };

    private final long seed;

    public GenLayerAquaOceans(long seed, GenLayer parent) {
        super(seed);
        this.seed = seed;
        this.parent = parent;
    }

    /**
     * Applies the modern ocean/river mapping once to a biome generator array. If the array was already wrapped (for
     * example by both the GenLayer mixin and the WorldTypeEvent.InitBiomeGens listener) it is returned unchanged.
     */
    public static GenLayer[] apply(long seed, GenLayer[] layers) {
        if (layers == null || layers.length < 3) return layers;
        if (layers[0] instanceof GenLayerAquaOceans) return layers;
        GenLayer[] result = layers.clone();
        GenLayer oceans = new GenLayerAquaOceans(seed, layers[0]);
        GenLayer voronoi = new GenLayerVoronoiZoom(10L, oceans);
        voronoi.initWorldGenSeed(seed);
        result[0] = oceans;
        result[1] = voronoi;
        result[2] = oceans;
        return result;
    }

    @Override
    public int[] getInts(int areaX, int areaY, int areaWidth, int areaHeight) {
        int paddedWidth = areaWidth + 8;
        int paddedHeight = areaHeight + 8;
        int[] input = parent.getInts(areaX - 4, areaY - 4, paddedWidth, paddedHeight);
        int[] output = IntCache.getIntCache(areaWidth * areaHeight);
        if (!AquaBiomes.isInitialised()
            || (!ConfigHandler.OceanConfig.generateOceans && !ConfigHandler.OceanConfig.generateMangroveSwamps)) {
            for (int z = 0; z < areaHeight; z++) {
                for (int x = 0; x < areaWidth; x++) {
                    output[x + z * areaWidth] = input[(x + 4) + (z + 4) * paddedWidth];
                }
            }
            return output;
        }
        for (int z = 0; z < areaHeight; z++) {
            for (int x = 0; x < areaWidth; x++) {
                int ix = x + 4;
                int iz = z + 4;
                int biome = input[ix + iz * paddedWidth];
                output[x + z * areaWidth] = map(biome, areaX + x, areaY + z, input, ix, iz, paddedWidth, paddedHeight);
            }
        }
        return output;
    }

    private int map(int biome, int worldX, int worldZ, int[] input, int ix, int iz, int width, int height) {
        if (ConfigHandler.OceanConfig.generateOceans) {
            if (biome == BiomeGenBase.ocean.biomeID) {
                return ocean(false, worldX, worldZ, input, ix, iz, width, height);
            }
            if (biome == BiomeGenBase.deepOcean.biomeID) {
                return ocean(true, worldX, worldZ, input, ix, iz, width, height);
            }
            if (biome == BiomeGenBase.frozenOcean.biomeID) {
                // A frozen ocean never turns warm; preserve the cold branch.
                return biome;
            }
            if (biome == BiomeGenBase.river.biomeID) {
                return AquaBiomes.river != null ? AquaBiomes.river.biomeID : biome;
            }
            if (biome == BiomeGenBase.frozenRiver.biomeID) {
                return AquaBiomes.frozenRiver != null ? AquaBiomes.frozenRiver.biomeID : biome;
            }
        }
        if (ConfigHandler.OceanConfig.generateMangroveSwamps && AquaBiomes.mangroveSwamp != null
            && canBeMangroveSwamp(biome)
            && mangroveSwampAt(worldX, worldZ)) {
            return AquaBiomes.mangroveSwamp.biomeID;
        }
        return biome;
    }

    /**
     * Mangrove Swamp is its own hot wetland biome, not a replacement tied to vanilla swamps. In 1.7.10 the hot,
     * humid land climate is represented by warm forest, plains, jungle, roofed forest and swamp biomes; hill variants
     * stay untouched so the low-lying swamp terrain is only applied to flat land.
     */
    private static boolean canBeMangroveSwamp(int biomeID) {
        if (biomeID == BiomeGenBase.swampland.biomeID || biomeID == BiomeGenBase.swampland.biomeID + 128) {
            return true;
        }
        BiomeGenBase biome = BiomeGenBase.getBiome(biomeID);
        if (biome == null) return false;
        if (AquaBiomes.isOcean(biome) || AquaBiomes.isRiver(biome) || AquaBiomes.isBeach(biome)) return false;
        if (biome.temperature < 0.6F || biome.rainfall < 0.35F) return false;
        if (biome.biomeName == null) return false;
        String name = biome.biomeName.toLowerCase(Locale.ROOT);
        return !name.contains("hill") && !name.contains("plateau")
            && !name.contains("mountain")
            && !name.contains("megataiga");
    }

    /**
     * Deterministic low-frequency region noise selecting coherent hot wetland regions for Mangrove Swamp. The 1:4
     * layer coordinates are converted to block coordinates so the regions are smooth and independent of vanilla
     * swamp placement.
     */
    private boolean mangroveSwampAt(int layerX, int layerZ) {
        int blockX = layerX << 2;
        int blockZ = layerZ << 2;
        double noise = 0.72D * valueNoise(blockX * 0.0019D, blockZ * 0.0019D, this.seed ^ 0x51A7E0D1L)
            + 0.28D * valueNoise(blockX * 0.0055D, blockZ * 0.0055D, this.seed ^ 0x2C1B3C6DL);
        return noise > 0.36D;
    }

    private int ocean(boolean deep, int worldX, int worldZ, int[] input, int ix, int iz, int width, int height) {
        double temperature = climateForCell(worldX, worldZ, input, ix, iz, width, height);
        if (temperature > 0.45D) {
            return deep ? AquaBiomes.deepWarmOcean.biomeID : AquaBiomes.warmOcean.biomeID;
        }
        if (temperature > 0.15D) {
            return deep ? AquaBiomes.deepLukewarmOcean.biomeID : AquaBiomes.lukewarmOcean.biomeID;
        }
        if (temperature > -0.15D) {
            return deep ? AquaBiomes.deepOceanBiome.biomeID : AquaBiomes.oceanBiome.biomeID;
        }
        if (temperature > -0.45D) {
            return deep ? AquaBiomes.deepColdOcean.biomeID : AquaBiomes.coldOcean.biomeID;
        }
        return deep ? AquaBiomes.deepFrozenOcean.biomeID : AquaBiomes.frozenOcean.biomeID;
    }

    private double climateForCell(int x, int z, int[] input, int ix, int iz, int width, int height) {
        double base = climate(x, z);
        double neighbor = averageLandTemperature(input, ix, iz, width, height);
        if (Double.isNaN(neighbor)) return base;
        double neighborClimate = Math.max(-0.75D, Math.min(0.75D, (neighbor - 0.5D) * 0.9D));
        return base * 0.45D + neighborClimate * 0.55D;
    }

    private static double averageLandTemperature(int[] input, int ix, int iz, int width, int height) {
        double sum = 0.0D;
        int count = 0;
        for (int[] offset : LAND_SAMPLE_OFFSETS) {
            int nx = ix + offset[0];
            int nz = iz + offset[1];
            int id = input[nx + nz * width];
            if (id == BiomeGenBase.ocean.biomeID || id == BiomeGenBase.deepOcean.biomeID
                || id == BiomeGenBase.frozenOcean.biomeID
                || id == BiomeGenBase.river.biomeID
                || id == BiomeGenBase.frozenRiver.biomeID) continue;
            BiomeGenBase biome = BiomeGenBase.getBiome(id);
            if (biome == null || AquaBiomes.isOcean(biome) || AquaBiomes.isRiver(biome)) continue;
            sum += Math.max(0.0D, Math.min(2.0D, biome.temperature));
            count++;
        }
        return count == 0 ? Double.NaN : sum / count;
    }

    /**
     * Coherent climate in the range roughly [-0.75, 0.75]. The first octaves make broad belts, the sine terms keep
     * the belts oriented instead of forming round blobs.
     */
    private double climate(int x, int z) {
        return climateAt(this.seed, x << 2, z << 2);
    }

    /** Evaluates the shared ocean climate belt at block coordinates (used for generic/vanilla oceans). */
    public static double climateAt(long worldSeed, int blockX, int blockZ) {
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
