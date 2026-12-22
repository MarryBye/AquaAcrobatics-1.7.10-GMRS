package com.marrybye.oceansandcaves.common.world.cave;

import java.util.Arrays;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;

import com.marrybye.oceansandcaves.common.world.AquaBiomes;
import com.marrybye.oceansandcaves.config.ConfigHandler;

/**
 * Chooses the kind of a cave. 26.4 has three-dimensional biomes for this; 1.7.10 stores one biome per column, and
 * replacing it would change the surface. The kind is therefore computed from the seed, the position and the climate of
 * the surface biome, whatever world generator that biome came from. Nothing is stored, so every caller gets the same
 * answer.
 */
public final class CaveBiomes {

    public enum Kind {
        NORMAL,
        LUSH,
        DRIPSTONE,
        ICE,
        HOT,
        SULFUR
    }

    /** Blocks between the surface and the first cave biome, 26.4 depth 0.2 of 128 blocks scaled to 1.7.10. */
    private static final int MIN_DEPTH = 8;
    /** Moss, clay and water of a lush cave spread up to eight blocks and must not reach the open air. */
    private static final int LUSH_DEPTH = 18;
    /**
     * Ordinary rock between two kinds of caves. Features spread up to eight blocks to both sides, so less would let
     * them
     * grow into each other.
     */
    static final int GAP = 18;
    /** The border under cold and hot land is ragged by eight blocks, which the gap has to cover too. */
    static final int CLIMATE_GAP = 28;
    /** Rivers and beaches have the caves of the land within this distance. */
    static final int BANK = 24;

    /** Answers for cells of four blocks, a direct mapped cache. Only the thread that builds the world uses it. */
    private static final int CACHE_SIZE = 1 << 14;
    private static final ThreadLocal<Cache> CACHE = ThreadLocal.withInitial(Cache::new);

    private static long seed;
    private static CaveNoise vegetation;
    private static CaveNoise continentalness;
    private static CaveNoise edge;
    private static CaveNoise iceBands;
    private static SulfurFields sulfur;
    private static CaveNoise sulfurBands;

    private CaveBiomes() {}

    /** World types that already build modern caves themselves only get the cave biomes. */
    public static boolean hasOwnCaves(World world) {
        String name = world.getWorldInfo()
            .getTerrainType()
            .getWorldTypeName();
        for (String entry : ConfigHandler.CaveConfig.worldTypesWithOwnCaves) {
            if (name.equalsIgnoreCase(entry.trim())) return true;
        }
        return false;
    }

    private static void prepare(World world) {
        if (vegetation == null || seed != world.getSeed()) createNoises(world.getSeed());
        Cache cache = CACHE.get();
        if (cache.seed != seed) {
            cache.seed = seed;
            cache.clear();
        }
    }

    private static synchronized void createNoises(long worldSeed) {
        seed = worldSeed;
        vegetation = new CaveNoise(seed, "cave_vegetation", -7, 1.0D, 1, 1);
        continentalness = new CaveNoise(seed, "cave_continentalness", -7, 1.0D, 1, 1);
        edge = new CaveNoise(seed, "cave_edge", -4, 1.0D, 1);
        iceBands = new CaveNoise(seed, "ice_cave_gradient", -4, 1.1817507833955654D, 1, 0, 1);
        sulfur = new SulfurFields(seed);
        sulfurBands = new CaveNoise(seed, "sulfur_cave_gradient", -5, 1.1817507833955654D, 1, 0, 1);
    }

    /** 26.4 noise {@code ice_cave_gradient}, which builds the walls of the ice caves in bands. */
    static double iceBand(World world, int x, int y, int z) {
        prepare(world);
        return iceBands.get(x, y, z);
    }

    /** 26.4 noise {@code sulfur_cave_gradient}. */
    static double sulfurBand(World world, int x, int y, int z) {
        prepare(world);
        return sulfurBands.get(x, y, z);
    }

    /** The sulfur field that can reach the column, or null. */
    static SulfurFields.Field sulfurField(World world, int x, int z) {
        if (!ConfigHandler.CaveConfig.generateSulfurCaves) return null;
        prepare(world);
        return sulfur.at(x, z);
    }

    /** Blocks from the column to the border of its sulfur field, negative outside. */
    static double sulfurDepth(World world, int x, int z) {
        if (!ConfigHandler.CaveConfig.generateSulfurCaves) return -SulfurFields.CELL;
        prepare(world);
        return sulfur.depth(x, z);
    }

    static boolean isSulfurHollow(World world, SulfurFields.Field field, int x, int y, int z) {
        prepare(world);
        return sulfur.isHollow(world, field, x, y, z);
    }

    /**
     * 26.4 asks for flat land away from the sea and a rare weirdness. Here they lie in fields of their own under land
     * and sea, and keep away from cold and hot land, which has its own caves.
     */
    private static boolean isSulfur(World world, int x, int y, int z) {
        return ConfigHandler.CaveConfig.generateSulfurCaves && sulfur.depth(x, z) > 0.0D
            && y <= lowestSurface(world, x, z) - MIN_DEPTH
            && !isNear(world, x, z, COLD)
            && !isNear(world, x, z, HOT);
    }

    private static boolean isLushNoise(BiomeGenBase biome, int x, int y, int z) {
        return ConfigHandler.CaveConfig.generateLushCaves && vegetation.get(x, y * 0.5D, z) > lushThreshold(biome);
    }

    /** Whether a lush cave can lie within the gap. */
    private static boolean isBesideLush(World world, int x, int y, int z) {
        int cellX = x >> 2;
        int cellY = y >> 2;
        int cellZ = z >> 2;
        Cache cache = CACHE.get();
        long key = ((long) cellX & 0x3FFFFFFL) << 33 | ((long) cellZ & 0x3FFFFFFL) << 7 | cellY;
        int slot = Cache.slot(key);
        if (cache.lushKeys[slot] == ~key) return cache.lush[slot];
        int px = (cellX << 2) + 2;
        int py = (cellY << 2) + 2;
        int pz = (cellZ << 2) + 2;
        BiomeGenBase biome = world.getBiomeGenForCoords(px, pz);
        boolean result = false;
        search: for (int dx = -GAP; dx <= GAP; dx += GAP / 2) {
            for (int dz = -GAP; dz <= GAP; dz += GAP / 2) {
                for (int dy = -GAP; dy <= GAP; dy += GAP) {
                    if (isLushNoise(biome, px + dx, py + dy, pz + dz)) {
                        result = true;
                        break search;
                    }
                }
            }
        }
        cache.lushKeys[slot] = ~key;
        cache.lush[slot] = result;
        return result;
    }

    private static boolean isBesideSulfur(int x, int z) {
        return ConfigHandler.CaveConfig.generateSulfurCaves && sulfur.depth(x, z) > -2 * GAP;
    }

    /**
     * Direct mapped tables. A key is stored inverted, so that an empty slot never matches the key of the origin.
     */
    private static final class Cache {

        private long seed;
        private final long[] lushKeys = new long[CACHE_SIZE];
        private final boolean[] lush = new boolean[CACHE_SIZE];
        private final long[] climateKeys = new long[CACHE_SIZE];
        private final byte[] climates = new byte[CACHE_SIZE];
        private final long[] nearKeys = new long[CACHE_SIZE];
        private final byte[] near = new byte[CACHE_SIZE];
        private final long[] groundKeys = new long[CACHE_SIZE];
        private final short[] grounds = new short[CACHE_SIZE];

        private static int slot(long key) {
            return (int) (key * 0x9E3779B97F4A7C15L >>> 50);
        }

        private static long column(int x, int z) {
            return ((long) x & 0xFFFFFFFFL) << 32 | (long) z & 0xFFFFFFFFL;
        }

        private void clear() {
            Arrays.fill(this.lushKeys, 0L);
            Arrays.fill(this.climateKeys, 0L);
            Arrays.fill(this.nearKeys, 0L);
            Arrays.fill(this.groundKeys, 0L);
        }
    }

    /** Called before a chunk gets its caves: the ground may have changed since the last one. */
    static void forgetGround() {
        Arrays.fill(CACHE.get().groundKeys, 0L);
    }

    public static Kind get(World world, int x, int y, int z) {
        prepare(world);
        // A ragged border instead of the straight line under a surface biome border.
        int shift = (int) (CaveDensity.clamp(edge.get(x, y, z), -1.0D, 1.0D) * 8.0D);
        int lookX = x + shift;
        int lookZ = z - shift;
        if (!world.blockExists(lookX, y, lookZ)) {
            lookX = x;
            lookZ = z;
        }
        if (y > ground(world, x, z) - MIN_DEPTH) return Kind.NORMAL;
        int climate = climate(world, lookX, lookZ);
        // Cold and hot land has one kind of caves all the way down.
        if (climate == COLD) {
            if (ConfigHandler.CaveConfig.generateIceCaves) return Kind.ICE;
        } else if (isSulfur(world, x, y, z)) {
            return Kind.SULFUR;
        } else if (climate == HOT) {
            if (ConfigHandler.CaveConfig.generateHotCaves && !isNear(world, x, z, COLD)
                && y <= lowestSurface(world, x, z) - MIN_DEPTH) return Kind.HOT;
        } else if (isLushNoise(world.getBiomeGenForCoords(lookX, lookZ), x, y, z)
            && y <= lowestSurface(world, x, z) - LUSH_DEPTH
            && !isNear(world, x, z, COLD)
            && !isNear(world, x, z, HOT)
            && !isBesideSulfur(x, z)) {
                return Kind.LUSH;
            }
        // Every other kind keeps its distance from this one, which is the most common.
        if (ConfigHandler.CaveConfig.generateDripstoneCaves && continentalness.get(x, y * 0.5D, z) > 0.25D
            && !(ConfigHandler.CaveConfig.generateIceCaves && isNear(world, x, z, COLD))
            && !(ConfigHandler.CaveConfig.generateHotCaves && isNear(world, x, z, HOT))
            && !isBesideSulfur(x, z)
            && !isBesideLush(world, x, y, z)) return Kind.DRIPSTONE;
        return Kind.NORMAL;
    }

    /** Height above the ground, without the water, the ice and the trees on it. */
    static int ground(World world, int x, int z) {
        Cache cache = CACHE.get();
        long key = Cache.column(x, z);
        int slot = Cache.slot(key);
        if (cache.groundKeys[slot] == ~key) return cache.grounds[slot];
        int height = world.getHeightValue(x, z);
        while (height > 0 && !isGround(world.getBlock(x, height - 1, z))) height--;
        cache.groundKeys[slot] = ~key;
        cache.grounds[slot] = (short) height;
        return height;
    }

    private static boolean isGround(Block block) {
        Material material = block.getMaterial();
        return block.isOpaqueCube() && material != Material.ice
            && material != Material.packedIce
            && material != Material.wood
            && material != Material.leaves
            && material != Material.craftedSnow
            && material != Material.snow;
    }

    /** Lowest open ground around a column: a slope or a cave mouth beside it counts too. */
    private static int lowestSurface(World world, int x, int z) {
        int lowest = ground(world, x, z);
        for (int dx = -8; dx <= 8; dx += 8) {
            for (int dz = -8; dz <= 8; dz += 8) {
                if (world.blockExists(x + dx, 0, z + dz)) lowest = Math.min(lowest, ground(world, x + dx, z + dz));
            }
        }
        return lowest;
    }

    private static final byte MILD = 1;
    private static final byte COLD = 2;
    private static final byte HOT = 4;

    /** Climate of the land around cells of four blocks. Rivers and beaches do not cut the caves of a biome in two. */
    private static int climate(World world, int x, int z) {
        Cache cache = CACHE.get();
        int px = (x >> 2 << 2) + 2;
        int pz = (z >> 2 << 2) + 2;
        long key = Cache.column(px, pz);
        int slot = Cache.slot(key);
        if (cache.climateKeys[slot] == ~key) return cache.climates[slot];
        BiomeGenBase biome = world.getBiomeGenForCoords(px, pz);
        byte climate = climateOf(biome);
        if (climate == MILD && (AquaBiomes.isRiver(biome) || AquaBiomes.isBeach(biome))) {
            int around = 0;
            for (int dx = -BANK; dx <= BANK; dx += BANK) {
                for (int dz = -BANK; dz <= BANK; dz += BANK) {
                    around |= climateOf(world.getBiomeGenForCoords(px + dx, pz + dz));
                }
            }
            if ((around & (COLD | HOT)) == COLD) climate = COLD;
            else if ((around & (COLD | HOT)) == HOT) climate = HOT;
        }
        cache.climateKeys[slot] = ~key;
        cache.climates[slot] = climate;
        return climate;
    }

    private static byte climateOf(BiomeGenBase biome) {
        return isCold(biome) ? COLD : isHot(biome) ? HOT : MILD;
    }

    public static boolean isColdAt(World world, int x, int z) {
        prepare(world);
        return climate(world, x, z) == COLD;
    }

    static boolean isHotAt(World world, int x, int z) {
        prepare(world);
        return climate(world, x, z) == HOT;
    }

    /** Whether cold or hot land lies within the margin. */
    private static boolean isNear(World world, int x, int z, byte wanted) {
        Cache cache = CACHE.get();
        int px = (x >> 2 << 2) + 2;
        int pz = (z >> 2 << 2) + 2;
        long key = Cache.column(px, pz);
        int slot = Cache.slot(key);
        if (cache.nearKeys[slot] != ~key) {
            int around = 0;
            for (int dx = -CLIMATE_GAP; dx <= CLIMATE_GAP; dx += 4) {
                for (int dz = -CLIMATE_GAP; dz <= CLIMATE_GAP; dz += 4) {
                    around |= climate(world, px + dx, pz + dz);
                }
            }
            cache.nearKeys[slot] = ~key;
            cache.near[slot] = (byte) around;
        }
        return (cache.near[slot] & wanted) != 0;
    }

    /** Lush caves lie under humid land; 26.4 asks for a humidity of 0.7 and more. */
    private static double lushThreshold(BiomeGenBase biome) {
        if (biome.rainfall < 0.2F) return 2.0D;
        return 0.62D - 0.4D * Math.min(1.0F, biome.rainfall);
    }

    public static boolean isCold(BiomeGenBase biome) {
        return biome.getEnableSnow() || biome.temperature < 0.2F;
    }

    public static boolean isHot(BiomeGenBase biome) {
        return biome.temperature >= 1.0F && biome.rainfall < 0.5F
            && !BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.OCEAN);
    }
}
