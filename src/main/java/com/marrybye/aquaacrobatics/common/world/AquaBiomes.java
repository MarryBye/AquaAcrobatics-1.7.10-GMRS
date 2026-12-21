package com.marrybye.aquaacrobatics.common.world;

import java.util.Locale;

import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeManager;

import com.marrybye.aquaacrobatics.AquaAcrobatics;
import com.marrybye.aquaacrobatics.config.ConfigHandler;

/**
 * Registers the modern ocean and river biomes.
 *
 * <p>
 * Biome names deliberately use the modern Java Edition names ("Warm Ocean", "Deep Warm Ocean", "River", ...). The
 * three names also present in 1.7.10 ("Ocean", "Deep Ocean", "River") are mapped to the same modern water/fog colours
 * in {@code BiomeWaterFogColors}; the remaining names are unique against the vanilla 1.7.10 set.
 */
public final class AquaBiomes {

    public static BiomeGenBase warmOcean;
    public static BiomeGenBase lukewarmOcean;
    public static BiomeGenBase coldOcean;
    public static BiomeGenBase frozenOcean;
    public static BiomeGenBase deepWarmOcean;
    public static BiomeGenBase deepLukewarmOcean;
    public static BiomeGenBase deepColdOcean;
    public static BiomeGenBase deepFrozenOcean;
    public static BiomeGenBase oceanBiome;
    public static BiomeGenBase deepOceanBiome;
    public static BiomeGenBase river;
    public static BiomeGenBase frozenRiver;
    public static BiomeGenBase mangroveSwamp;

    private static boolean initialised;
    public static int mangroveSwampId = -1;

    private AquaBiomes() {}

    public static void init() {
        if (initialised) return;

        int[] requested = { ConfigHandler.IdConfig.warmOceanId, ConfigHandler.IdConfig.lukewarmOceanId,
            ConfigHandler.IdConfig.coldOceanId, ConfigHandler.IdConfig.frozenOceanId,
            ConfigHandler.IdConfig.deepWarmOceanId, ConfigHandler.IdConfig.deepLukewarmOceanId,
            ConfigHandler.IdConfig.deepColdOceanId, ConfigHandler.IdConfig.deepFrozenOceanId,
            ConfigHandler.IdConfig.oceanId, ConfigHandler.IdConfig.deepOceanId, ConfigHandler.IdConfig.riverId,
            ConfigHandler.IdConfig.frozenRiverId, ConfigHandler.IdConfig.mangroveSwampId };
        int[] ids = allocateIds(requested);
        if (ids == null) {
            AquaAcrobatics.LOGGER
                .error("Not enough free biome ids for the modern ocean biomes; ocean generation is disabled.");
            return;
        }
        initialised = true;

        ConfigHandler.IdConfig.warmOceanId = ids[0];
        ConfigHandler.IdConfig.lukewarmOceanId = ids[1];
        ConfigHandler.IdConfig.coldOceanId = ids[2];
        ConfigHandler.IdConfig.frozenOceanId = ids[3];
        ConfigHandler.IdConfig.deepWarmOceanId = ids[4];
        ConfigHandler.IdConfig.deepLukewarmOceanId = ids[5];
        ConfigHandler.IdConfig.deepColdOceanId = ids[6];
        ConfigHandler.IdConfig.deepFrozenOceanId = ids[7];
        ConfigHandler.IdConfig.oceanId = ids[8];
        ConfigHandler.IdConfig.deepOceanId = ids[9];
        ConfigHandler.IdConfig.riverId = ids[10];
        ConfigHandler.IdConfig.frozenRiverId = ids[11];
        ConfigHandler.IdConfig.mangroveSwampId = ids[12];
        mangroveSwampId = ids[12];
        ConfigHandler.save();

        warmOcean = register(ids[0], "Warm Ocean", 1.0F, false, false);
        lukewarmOcean = register(ids[1], "Lukewarm Ocean", 0.7F, false, false);
        coldOcean = register(ids[2], "Cold Ocean", 0.3F, false, false);
        frozenOcean = register(ids[3], "Frozen Ocean", 0.0F, false, true);
        deepWarmOcean = register(ids[4], "Deep Warm Ocean", 1.0F, true, false);
        deepLukewarmOcean = register(ids[5], "Deep Lukewarm Ocean", 0.7F, true, false);
        deepColdOcean = register(ids[6], "Deep Cold Ocean", 0.3F, true, false);
        deepFrozenOcean = register(ids[7], "Deep Frozen Ocean", 0.5F, true, true);
        oceanBiome = register(ids[8], "Ocean", 0.5F, false, false);
        deepOceanBiome = register(ids[9], "Deep Ocean", 0.5F, true, false);
        river = new BiomeGenAquaRiver(ids[10], "River", 0.5F, false);
        frozenRiver = new BiomeGenAquaRiver(ids[11], "Frozen River", 0.0F, true);
        mangroveSwamp = new BiomeGenMangroveSwamp(ids[12]);

        registerOcean(warmOcean, BiomeDictionary.Type.HOT);
        registerOcean(lukewarmOcean, BiomeDictionary.Type.WET);
        registerOcean(coldOcean, BiomeDictionary.Type.COLD);
        registerOcean(frozenOcean, BiomeDictionary.Type.COLD, BiomeDictionary.Type.SNOWY);
        registerOcean(deepWarmOcean, BiomeDictionary.Type.HOT);
        registerOcean(deepLukewarmOcean, BiomeDictionary.Type.WET);
        registerOcean(deepColdOcean, BiomeDictionary.Type.COLD);
        registerOcean(deepFrozenOcean, BiomeDictionary.Type.COLD, BiomeDictionary.Type.SNOWY);
        registerOcean(oceanBiome);
        registerOcean(deepOceanBiome);
        registerRiver(river);
        registerRiver(frozenRiver, BiomeDictionary.Type.COLD, BiomeDictionary.Type.SNOWY);
        BiomeDictionary.registerBiomeType(
            mangroveSwamp,
            BiomeDictionary.Type.SWAMP,
            BiomeDictionary.Type.WET,
            BiomeDictionary.Type.HOT);
        AquaAcrobatics.debug("Registered {} modern ocean biomes", ids.length);
    }

    private static void registerOcean(BiomeGenBase biome, BiomeDictionary.Type... extraTypes) {
        if (!BiomeManager.oceanBiomes.contains(biome)) BiomeManager.oceanBiomes.add(biome);
        // WATER is a derived pseudo-type (it expands to OCEAN + RIVER in BiomeDictionary.listSubTags), so do not
        // register it alongside OCEAN: passing it would tag every ocean as a river too.
        BiomeDictionary.Type[] types = new BiomeDictionary.Type[extraTypes.length + 1];
        types[0] = BiomeDictionary.Type.OCEAN;
        System.arraycopy(extraTypes, 0, types, 1, extraTypes.length);
        BiomeDictionary.registerBiomeType(biome, types);
        // Drowned and fish spawn via OceanSpawnHandler (respecting underwater light/depth/cap rules and
        // doMobSpawning). Fish are deliberately NOT added to EnumCreatureType.waterCreature: that global cap of 5
        // is shared with squids and would block vanilla squid spawning.
    }

    private static void registerRiver(BiomeGenBase biome, BiomeDictionary.Type... extraTypes) {
        BiomeDictionary.Type[] types = new BiomeDictionary.Type[extraTypes.length + 1];
        types[0] = BiomeDictionary.Type.RIVER;
        System.arraycopy(extraTypes, 0, types, 1, extraTypes.length);
        BiomeDictionary.registerBiomeType(biome, types);
    }

    /**
     * Historic hook kept for callers: fish spawns are handled by OceanSpawnHandler now, so vanilla and modded ocean
     * and river biomes keep their normal waterCreature squid spawn lists untouched.
     */
    public static void registerModdedOceanSpawns() {}

    private static BiomeGenBase register(int id, String name, float temperature, boolean deep, boolean frozen) {
        return new BiomeGenAquaOcean(id, name, temperature, deep, frozen);
    }

    private static int[] allocateIds(int[] requested) {
        int count = requested.length;
        int[] ids = new int[count];
        boolean[] used = new boolean[256];
        for (int i = 0; i < count; i++) {
            ids[i] = -1;
            int candidate = requested[i];
            if (candidate >= 0) {
                if (candidate < 255 && candidate != 255
                    && BiomeGenBase.getBiome(candidate) == null
                    && !used[candidate]) {
                    ids[i] = candidate;
                    used[candidate] = true;
                } else {
                    AquaAcrobatics.LOGGER.warn(
                        "Configured biome id {} is invalid or already used; allocating a free id instead.",
                        candidate);
                }
            }
        }
        int found = 0;
        for (int i = 0; i < count; i++) {
            if (ids[i] >= 0) {
                found++;
                continue;
            }
            int free = findFreeId(used);
            if (free < 0) return null;
            ids[i] = free;
            used[free] = true;
            found++;
        }
        return found == count ? ids : null;
    }

    private static int findFreeId(boolean[] used) {
        // 255 is reserved as a sentinel by 1.7.10 and 128..167 hold the vanilla mutated biomes.
        int[][] ranges = { { 200, 255 }, { 40, 128 }, { 168, 200 } };
        for (int[] range : ranges) {
            for (int id = range[0]; id < range[1]; id++) {
                if (id < 255 && !used[id] && BiomeGenBase.getBiome(id) == null) return id;
            }
        }
        return -1;
    }

    public static boolean isAquaOcean(BiomeGenBase biome) {
        if (biome == null) return false;
        return biome == warmOcean || biome == lukewarmOcean
            || biome == coldOcean
            || biome == frozenOcean
            || biome == deepWarmOcean
            || biome == deepLukewarmOcean
            || biome == deepColdOcean
            || biome == deepFrozenOcean
            || biome == oceanBiome
            || biome == deepOceanBiome;
    }

    public static boolean isAquaRiver(BiomeGenBase biome) {
        return biome != null && (biome == river || biome == frozenRiver);
    }

    public static boolean isMangroveSwamp(BiomeGenBase biome) {
        return biome != null && biome == mangroveSwamp;
    }

    /** Accepts Aqua's ocean biomes, vanilla oceans, and modded ocean biomes. */
    public static boolean isOcean(BiomeGenBase biome) {
        if (biome == null) return false;
        if (isAquaOcean(biome)) return true;
        if (isAquaRiver(biome)) return false;
        if (biome == BiomeGenBase.ocean || biome == BiomeGenBase.deepOcean || biome == BiomeGenBase.frozenOcean) {
            return true;
        }
        if (BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.OCEAN)) {
            return true;
        }
        if (biome.biomeName != null) {
            String name = biome.biomeName.toLowerCase(Locale.ROOT);
            return name.contains("ocean") || name.contains("coral reef") || name.contains("kelp forest");
        }
        return false;
    }

    public static boolean isRiver(BiomeGenBase biome) {
        if (biome == null) return false;
        if (isAquaRiver(biome)) return true;
        if (isAquaOcean(biome)) return false;
        if (biome == BiomeGenBase.river || biome == BiomeGenBase.frozenRiver) return true;
        if (BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.RIVER)) return true;
        return biome.biomeName != null && biome.biomeName.toLowerCase(Locale.ROOT)
            .contains("river");
    }

    public static boolean isBeach(BiomeGenBase biome) {
        if (biome == null) return false;
        if (biome == BiomeGenBase.beach || biome == BiomeGenBase.coldBeach || biome == BiomeGenBase.stoneBeach) {
            return true;
        }
        return BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.BEACH) && !isOcean(biome);
    }

    public static boolean isDeep(BiomeGenBase biome) {
        if (biome == null) return false;
        if (biome == deepOceanBiome || biome == deepWarmOcean
            || biome == deepLukewarmOcean
            || biome == deepColdOcean
            || biome == deepFrozenOcean
            || biome == BiomeGenBase.deepOcean) {
            return true;
        }
        if (!isOcean(biome)) return false;
        if (biome.rootHeight <= -1.4F) return true;
        return biome.biomeName != null && biome.biomeName.toLowerCase(Locale.ROOT)
            .contains("deep");
    }

    public static boolean isWarm(BiomeGenBase biome) {
        return biome == warmOcean || biome == lukewarmOcean || biome == deepWarmOcean || biome == deepLukewarmOcean;
    }

    /**
     * Climate-aware warm check: uses Aqua's ocean biome directly when present, standard biome temperature /
     * {@link BiomeDictionary} tags for modded oceans, and falls back to the shared ocean climate belt for generic
     * vanilla oceans.
     */
    public static boolean isWarm(BiomeGenBase biome, long seed, int x, int z) {
        if (biome == null) return false;
        if (isAquaOcean(biome)) return isWarm(biome);
        if (isAquaRiver(biome)) return false;
        if (biome == BiomeGenBase.frozenOcean || biome.getEnableSnow()
            || biome.temperature <= 0.15F
            || BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.SNOWY)
            || BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.COLD)) {
            return false;
        }
        if (BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.HOT) || biome.temperature >= 0.7F) {
            return true;
        }
        if (biome.biomeName != null) {
            String name = biome.biomeName.toLowerCase(Locale.ROOT);
            if (name.contains("coral") || name.contains("warm") || name.contains("tropical")) return true;
            if (name.contains("frozen") || name.contains("cold") || name.contains("ice")) return false;
        }
        return GenLayerAquaOceans.climateAt(seed, x, z) > 0.15D;
    }

    public static boolean isCold(BiomeGenBase biome) {
        return biome == coldOcean || biome == frozenOcean || biome == deepColdOcean || biome == deepFrozenOcean;
    }

    public static boolean isCold(BiomeGenBase biome, long seed, int x, int z) {
        if (biome == null) return false;
        if (isAquaOcean(biome)) return isCold(biome);
        if (isAquaRiver(biome)) return biome == frozenRiver;
        if (biome == BiomeGenBase.frozenOcean || biome.getEnableSnow()
            || biome.temperature <= 0.35F
            || BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.SNOWY)
            || BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.COLD)) {
            return true;
        }
        if (BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.HOT) || biome.temperature >= 0.7F) {
            return false;
        }
        if (biome.biomeName != null) {
            String name = biome.biomeName.toLowerCase(Locale.ROOT);
            if (name.contains("kelp") || name.contains("cold") || name.contains("frozen") || name.contains("ice")) {
                return true;
            }
            if (name.contains("coral") || name.contains("warm") || name.contains("tropical")) return false;
        }
        return GenLayerAquaOceans.climateAt(seed, x, z) <= -0.15D;
    }

    /** True for true Warm Oceans (coral reef zone, matching 26.4 warm_ocean). */
    public static boolean isWarmReef(BiomeGenBase biome, long seed, int x, int z) {
        if (biome == null) return false;
        if (biome == warmOcean || biome == deepWarmOcean) return true;
        if (isAquaOcean(biome)) return false;
        if (biome == BiomeGenBase.frozenOcean || biome.getEnableSnow()
            || biome.temperature <= 0.15F
            || BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.SNOWY)
            || BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.COLD)) {
            return false;
        }
        if (BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.HOT) || biome.temperature >= 0.9F) {
            return true;
        }
        if (biome.biomeName != null) {
            String name = biome.biomeName.toLowerCase(Locale.ROOT);
            if (name.contains("coral") || name.contains("warm") || name.contains("tropical")) return true;
            if (name.contains("frozen") || name.contains("cold") || name.contains("ice")) return false;
        }
        return GenLayerAquaOceans.climateAt(seed, x, z) > 0.45D;
    }

    /** True for Lukewarm Oceans (matching 26.4 lukewarm_ocean: kelp_warm + seagrass_warm). */
    public static boolean isLukewarm(BiomeGenBase biome, long seed, int x, int z) {
        if (biome == null) return false;
        if (biome == lukewarmOcean || biome == deepLukewarmOcean) return true;
        if (isAquaOcean(biome)) return false;
        if (biome == BiomeGenBase.frozenOcean || biome.getEnableSnow()
            || biome.temperature <= 0.35F
            || BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.SNOWY)
            || BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.COLD)
            || BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.HOT)
            || biome.temperature >= 0.9F) {
            return false;
        }
        if (biome.temperature >= 0.65F) return true;
        double climate = GenLayerAquaOceans.climateAt(seed, x, z);
        return climate > 0.15D && climate <= 0.45D;
    }

    public static boolean isFrozen(BiomeGenBase biome) {
        if (biome == null) return false;
        return biome == frozenOcean || biome == deepFrozenOcean
            || biome == frozenRiver
            || biome == BiomeGenBase.frozenOcean;
    }

    public static boolean isFrozen(BiomeGenBase biome, long seed, int x, int z) {
        if (biome == null) return false;
        if (isFrozen(biome)) return true;
        if (isAquaOcean(biome) || isAquaRiver(biome)) return false;
        if (biome.getEnableSnow() || biome.temperature <= 0.15F
            || BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.SNOWY)) {
            return true;
        }
        if (BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.HOT) || biome.temperature >= 0.65F) {
            return false;
        }
        if (biome.biomeName != null) {
            String name = biome.biomeName.toLowerCase(Locale.ROOT);
            if (name.contains("frozen") || name.contains("ice")) return true;
        }
        return GenLayerAquaOceans.climateAt(seed, x, z) <= -0.45D;
    }

    public static boolean isInitialised() {
        return initialised;
    }
}
