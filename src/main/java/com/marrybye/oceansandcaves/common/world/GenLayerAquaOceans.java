package com.marrybye.oceansandcaves.common.world;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.gen.layer.GenLayer;
import net.minecraft.world.gen.layer.GenLayerVoronoiZoom;
import net.minecraft.world.gen.layer.IntCache;

/**
 * Final biome layer that replaces vanilla oceans and rivers with the modern temperature variants.
 *
 * <p>
 * In 26.4 land and oceans read one temperature noise, so a frozen ocean lies next to snowy land and never next to a
 * warm
 * one. 1.7.10 land has its own climate zones, so the ocean takes its climate from the land around it, averaged over
 * {@link #LAND_RADIUS} nodes, and from a noise of the 26.4 scale far from any land. Both parts are continuous, which
 * keeps the 26.4 order of oceans: frozen, cold, normal, lukewarm, warm. Vanilla frozen oceans always stay frozen.
 * </p>
 */
public class GenLayerAquaOceans extends GenLayer {

    /** Land is sampled on a grid of 64 cells, 256 blocks: the size of one vanilla land biome cell. */
    private static final int NODE_SHIFT = 6;
    private static final int LAND_RADIUS = 4;
    private static final double LAND_INFLUENCE = 0.85D;
    private static final double CLIMATE_SCALE = 1.2D;
    private static final int MAX_CACHED_NODES = 8192;

    private final long seed;
    /** Climate of the land at a node, NaN for water. Values depend only on the seed, so dropping them is safe. */
    private final Map<Long, Double> landNodes = new HashMap<>();
    /** Smoothed land climate and its weight at a node. */
    private final Map<Long, double[]> smoothNodes = new HashMap<>();

    public GenLayerAquaOceans(long seed, GenLayer parent) {
        super(seed);
        this.seed = seed;
        this.parent = parent;
    }

    /**
     * Applies the modern ocean/river mapping to a biome generator array.
     */
    public static GenLayer[] apply(long seed, GenLayer[] layers) {
        if (layers == null || layers.length < 3) return layers;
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
        int[] input = parent.getInts(areaX, areaY, areaWidth, areaHeight);
        int[] output = IntCache.getIntCache(areaWidth * areaHeight);
        for (int z = 0; z < areaHeight; z++) {
            for (int x = 0; x < areaWidth; x++) {
                int index = x + z * areaWidth;
                output[index] = map(input[index], areaX + x, areaY + z);
            }
        }
        return output;
    }

    private int map(int biome, int cellX, int cellZ) {
        if (biome == BiomeGenBase.ocean.biomeID) {
            return AquaBiomes.oceanFor(climateForCell(cellX, cellZ), false).biomeID;
        }
        if (biome == BiomeGenBase.deepOcean.biomeID) {
            return AquaBiomes.oceanFor(climateForCell(cellX, cellZ), true).biomeID;
        }
        // A frozen ocean never turns warm, whatever the climate belt says.
        if (biome == BiomeGenBase.frozenOcean.biomeID) return AquaBiomes.frozenOcean.biomeID;
        if (biome == BiomeGenBase.river.biomeID) return AquaBiomes.river.biomeID;
        if (biome == BiomeGenBase.frozenRiver.biomeID) return AquaBiomes.frozenRiver.biomeID;
        return biome;
    }

    private double climateForCell(int cellX, int cellZ) {
        double noise = climateAt(this.seed, cellX << 2, cellZ << 2);
        int nodeX = cellX >> NODE_SHIFT;
        int nodeZ = cellZ >> NODE_SHIFT;
        double size = 1 << NODE_SHIFT;
        double fx = (cellX - (nodeX << NODE_SHIFT)) / size;
        double fz = (cellZ - (nodeZ << NODE_SHIFT)) / size;
        double[] v00 = smoothNode(nodeX, nodeZ);
        double[] v10 = smoothNode(nodeX + 1, nodeZ);
        double[] v01 = smoothNode(nodeX, nodeZ + 1);
        double[] v11 = smoothNode(nodeX + 1, nodeZ + 1);
        double land = lerp(fz, lerp(fx, v00[0], v10[0]), lerp(fx, v01[0], v11[0]));
        double weight = lerp(fz, lerp(fx, v00[1], v10[1]), lerp(fx, v01[1], v11[1]));
        // land is already multiplied by its weight.
        return land + noise * (1.0D - weight);
    }

    /** {land climate * weight, weight} around a node; the weight falls to 0 where there is no land in reach. */
    private double[] smoothNode(int nodeX, int nodeZ) {
        long key = key(nodeX, nodeZ);
        double[] cached = smoothNodes.get(key);
        if (cached != null) return cached;
        double sum = 0.0D;
        double landWeight = 0.0D;
        double limit = (LAND_RADIUS + 1) * (LAND_RADIUS + 1);
        for (int dx = -LAND_RADIUS; dx <= LAND_RADIUS; dx++) {
            for (int dz = -LAND_RADIUS; dz <= LAND_RADIUS; dz++) {
                double falloff = 1.0D - (dx * dx + dz * dz) / limit;
                if (falloff <= 0.0D) continue;
                double climate = landNode(nodeX + dx, nodeZ + dz);
                if (Double.isNaN(climate)) continue;
                double weight = falloff * falloff * falloff;
                sum += climate * weight;
                landWeight += weight;
            }
        }
        double influence = LAND_INFLUENCE * landWeight / (landWeight + 1.0D);
        double[] value = { landWeight == 0.0D ? 0.0D : sum / landWeight * influence, influence };
        if (smoothNodes.size() >= MAX_CACHED_NODES) smoothNodes.clear();
        smoothNodes.put(key, value);
        return value;
    }

    private double landNode(int nodeX, int nodeZ) {
        long key = key(nodeX, nodeZ);
        Double cached = landNodes.get(key);
        if (cached != null) return cached;
        BiomeGenBase biome = BiomeGenBase.getBiome(parent.getInts(nodeX << NODE_SHIFT, nodeZ << NODE_SHIFT, 1, 1)[0]);
        double value = biome == null || AquaBiomes.isOcean(biome) || AquaBiomes.isRiver(biome) ? Double.NaN
            : landClimate(biome.temperature);
        if (landNodes.size() >= MAX_CACHED_NODES) landNodes.clear();
        landNodes.put(key, value);
        return value;
    }

    /** Biome temperature on the ocean climate scale: snowy land is frozen, 0.5 is neutral, deserts are warm. */
    private static double landClimate(double temperature) {
        // Below 0.15 it snows in 1.7.10.
        if (temperature < 0.15D) return -1.4D;
        double offset = temperature - 0.5D;
        return offset < 0.0D ? Math.max(-0.9D, offset * 1.8D) : Math.min(0.9D, offset * 0.7D);
    }

    private static long key(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    private static double lerp(double t, double a, double b) {
        return a + (b - a) * t;
    }

    /**
     * Ocean climate without land, roughly within [-1.2, 1.2]: octaves of 4096 and 1024 blocks, the scale of the 26.4
     * {@code temperature} noise. Also used where only coordinates are known.
     */
    public static double climateAt(long worldSeed, int blockX, int blockZ) {
        return CLIMATE_SCALE * (0.80D * valueNoise(blockX / 4096.0D, blockZ / 4096.0D, worldSeed)
            + 0.20D * valueNoise(blockX / 1024.0D, blockZ / 1024.0D, worldSeed ^ 0x9E3779B97F4A7C15L));
    }

    /** Attempts per chunk like the 26.4 {@code noise_based_count} placement: patches with clearings between them. */
    public static int noiseBasedCount(long seed, int blockX, int blockZ, double noiseFactor, int ratio) {
        return (int) Math.ceil(valueNoise(blockX / noiseFactor, blockZ / noiseFactor, seed) * ratio);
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
