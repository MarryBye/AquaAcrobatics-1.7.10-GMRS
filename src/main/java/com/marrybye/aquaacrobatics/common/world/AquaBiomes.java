package com.marrybye.aquaacrobatics.common.world;

import java.util.Locale;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeManager;

import com.marrybye.aquaacrobatics.AquaAcrobatics;
import com.marrybye.aquaacrobatics.common.entity.EntityAquaFish;
import com.marrybye.aquaacrobatics.common.entity.EntityDrowned;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.EntityRegistry;

public final class AquaBiomes {

    public static BiomeGenBase warmOcean;
    public static BiomeGenBase lukewarmOcean;
    public static BiomeGenBase coldOcean;
    public static BiomeGenBase frozenOcean;
    public static BiomeGenBase deepWarmOcean;
    public static BiomeGenBase deepLukewarmOcean;
    public static BiomeGenBase deepColdOcean;
    public static BiomeGenBase deepFrozenOcean;

    private static boolean initialised;

    private AquaBiomes() {}

    public static void init() {
        if (initialised) return;

        int[] ids = allocateIds(8);
        if (ids == null) {
            AquaAcrobatics.LOGGER
                .error("Not enough free biome ids for the modern ocean biomes; ocean generation is disabled.");
            return;
        }
        initialised = true;

        warmOcean = register(ids[0], "Warm Ocean", 1.0F, false, false);
        lukewarmOcean = register(ids[1], "Lukewarm Ocean", 0.7F, false, false);
        coldOcean = register(ids[2], "Cold Ocean", 0.3F, false, false);
        frozenOcean = register(ids[3], "Frozen Ocean", 0.2F, false, true);
        deepWarmOcean = register(ids[4], "Deep Warm Ocean", 1.0F, true, false);
        deepLukewarmOcean = register(ids[5], "Deep Lukewarm Ocean", 0.7F, true, false);
        deepColdOcean = register(ids[6], "Deep Cold Ocean", 0.3F, true, false);
        deepFrozenOcean = register(ids[7], "Deep Frozen Ocean", 0.2F, true, true);

        for (BiomeGenBase biome : new BiomeGenBase[] { warmOcean, lukewarmOcean, coldOcean, frozenOcean, deepWarmOcean,
            deepLukewarmOcean, deepColdOcean, deepFrozenOcean }) {
            if (!BiomeManager.oceanBiomes.contains(biome)) BiomeManager.oceanBiomes.add(biome);
            BiomeDictionary.registerBiomeType(biome, BiomeDictionary.Type.OCEAN, BiomeDictionary.Type.WATER);
            if (biome instanceof BiomeGenAquaOcean) {
                BiomeGenAquaOcean ocean = (BiomeGenAquaOcean) biome;
                ocean.addWaterCreature(EntityAquaFish.class, 10, 1, 3);
                ocean.addWaterCreature(EntityDrowned.class, 6, 1, 2);
                // Guardians are monument-only in 26.4; OceanMonumentPieces spawns them directly.
            }
        }
    }

    /**
     * Registers aquatic mob spawns onto vanilla and modded ocean and river biomes (RWG, Biomes O' Plenty, etc.) after
     * all mods have registered their biomes.
     */
    public static void registerModdedOceanSpawns() {
        for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) {
            if (biome == null || biome instanceof BiomeGenAquaOcean) continue;
            if (isOcean(biome)) {
                EntityRegistry.addSpawn(EntityAquaFish.class, 10, 1, 3, EnumCreatureType.waterCreature, biome);
                EntityRegistry.addSpawn(EntityDrowned.class, 6, 1, 2, EnumCreatureType.waterCreature, biome);
                // No natural guardians: 26.4 only spawns them from the monument spawn override.
            } else if (isRiver(biome)) {
                EntityRegistry.addSpawn(EntityAquaFish.class, 6, 1, 3, EnumCreatureType.waterCreature, biome);
                EntityRegistry.addSpawn(EntityDrowned.class, 12, 1, 2, EnumCreatureType.waterCreature, biome);
            }
        }
    }

    private static BiomeGenBase register(int id, String name, float temperature, boolean deep, boolean frozen) {
        return new BiomeGenAquaOcean(id, name, temperature, deep, frozen);
    }

    private static int[] allocateIds(int count) {
        int[] ids = new int[count];
        int found = 0;
        // RWG reserves 200-224 for its base biomes. Keep Aqua's oceans after that range when both mods are installed;
        // Aqua-only worlds keep the original 200+ allocation so existing ocean chunks stay valid.
        int start = Loader.isModLoaded("rwg") || Loader.isModLoaded("RWG") ? 225 : 200;
        for (int id = start; id < 256 && found < count; id++) {
            if (BiomeGenBase.getBiome(id) == null) ids[found++] = id;
        }
        return found == count ? ids : null;
    }

    public static boolean isAquaOcean(BiomeGenBase biome) {
        if (biome == null) return false;
        return biome == warmOcean || biome == lukewarmOcean
            || biome == coldOcean
            || biome == frozenOcean
            || biome == deepWarmOcean
            || biome == deepLukewarmOcean
            || biome == deepColdOcean
            || biome == deepFrozenOcean;
    }

    /** Accepts Aqua's ocean biomes, vanilla oceans, and modded ocean biomes (RWG, Biomes O' Plenty, etc.). */
    public static boolean isOcean(BiomeGenBase biome) {
        if (biome == null) return false;
        if (isAquaOcean(biome)) return true;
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
        if (biome == BiomeGenBase.river || biome == BiomeGenBase.frozenRiver) return true;
        if (BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.RIVER)) return true;
        return biome.biomeName != null && biome.biomeName.toLowerCase(Locale.ROOT)
            .contains("river");
    }

    public static boolean isDeep(BiomeGenBase biome) {
        if (biome == null) return false;
        if (biome == deepWarmOcean || biome == deepLukewarmOcean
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
     * Climate-aware warm check: uses Aqua's biome directly when present, and falls back to the shared ocean climate
     * belt for vanilla/RWG/modded ocean biomes so coral reefs and warm fish still generate in RWG worlds.
     */
    public static boolean isWarm(BiomeGenBase biome, long seed, int x, int z) {
        if (biome == null) return false;
        if (isAquaOcean(biome)) return isWarm(biome);
        if (biome == BiomeGenBase.frozenOcean || biome.getEnableSnow() || biome.temperature <= 0.15F) return false;
        if (biome.biomeName != null) {
            String name = biome.biomeName.toLowerCase(Locale.ROOT);
            if (name.contains("hot ocean") || name.contains("wet ocean") || name.contains("ocean oasis")) {
                return true;
            }
            if (name.contains("temperate ocean") || name.contains("cold ocean") || name.contains("ice ocean")) {
                return false;
            }
            if (name.contains("coral") || name.contains("warm") || name.contains("tropical")) return true;
            if (name.contains("frozen") || name.contains("cold") || name.contains("ice")) return false;
        }
        return GenLayerAquaOceans.climateAt(seed, x, z) > 0.02D;
    }

    public static boolean isCold(BiomeGenBase biome) {
        return biome == coldOcean || biome == frozenOcean || biome == deepColdOcean || biome == deepFrozenOcean;
    }

    public static boolean isCold(BiomeGenBase biome, long seed, int x, int z) {
        if (biome == null) return false;
        if (isAquaOcean(biome)) return isCold(biome);
        if (biome == BiomeGenBase.frozenOcean || biome.getEnableSnow() || biome.temperature <= 0.25F) return true;
        if (biome.biomeName != null) {
            String name = biome.biomeName.toLowerCase(Locale.ROOT);
            if (name.contains("cold ocean") || name.contains("ice ocean")) return true;
            if (name.contains("hot ocean") || name.contains("wet ocean")
                || name.contains("ocean oasis")
                || name.contains("temperate ocean")) {
                return false;
            }
            if (name.contains("kelp") || name.contains("cold") || name.contains("frozen") || name.contains("ice")) {
                return true;
            }
            if (name.contains("coral") || name.contains("warm") || name.contains("tropical")) return false;
        }
        return GenLayerAquaOceans.climateAt(seed, x, z) <= 0.02D;
    }

    /** True for true Warm Oceans (coral reef zone, matching 26.4 warm_ocean). */
    public static boolean isWarmReef(BiomeGenBase biome, long seed, int x, int z) {
        if (biome == null) return false;
        if (biome == warmOcean || biome == deepWarmOcean) return true;
        if (isAquaOcean(biome)) return false;
        if (biome == BiomeGenBase.frozenOcean || biome.getEnableSnow() || biome.temperature <= 0.15F) return false;
        if (biome.biomeName != null) {
            String name = biome.biomeName.toLowerCase(Locale.ROOT);
            if (name.contains("hot ocean") || name.contains("wet ocean") || name.contains("ocean oasis")) {
                return true;
            }
            if (name.contains("temperate ocean") || name.contains("cold ocean") || name.contains("ice ocean")) {
                return false;
            }
            if (name.contains("coral") || name.contains("warm") || name.contains("tropical")) return true;
            if (name.contains("frozen") || name.contains("cold") || name.contains("ice")) return false;
        }
        return GenLayerAquaOceans.climateAt(seed, x, z) > 0.30D;
    }

    /** True for Lukewarm Oceans (matching 26.4 lukewarm_ocean: kelp_warm + seagrass_warm). */
    public static boolean isLukewarm(BiomeGenBase biome, long seed, int x, int z) {
        if (biome == null) return false;
        if (biome == lukewarmOcean || biome == deepLukewarmOcean) return true;
        if (isAquaOcean(biome)) return false;
        if (biome == BiomeGenBase.frozenOcean || biome.getEnableSnow() || biome.temperature <= 0.15F) return false;
        if (biome.biomeName != null) {
            String name = biome.biomeName.toLowerCase(Locale.ROOT);
            if (name.contains("temperate ocean")) return true;
            if (name.contains("hot ocean") || name.contains("wet ocean")
                || name.contains("ocean oasis")
                || name.contains("cold ocean")
                || name.contains("ice ocean")) {
                return false;
            }
        }
        double c = GenLayerAquaOceans.climateAt(seed, x, z);
        return c > 0.02D && c <= 0.30D;
    }

    public static boolean isFrozen(BiomeGenBase biome) {
        return biome == frozenOcean || biome == deepFrozenOcean || biome == BiomeGenBase.frozenOcean;
    }

    public static boolean isFrozen(BiomeGenBase biome, long seed, int x, int z) {
        if (biome == null) return false;
        if (isFrozen(biome)) return true;
        if (isAquaOcean(biome)) return false;
        if (biome.biomeName != null) {
            String name = biome.biomeName.toLowerCase(Locale.ROOT);
            if (name.contains("ice ocean")) return true;
            if (name.contains("hot ocean") || name.contains("wet ocean")
                || name.contains("ocean oasis")
                || name.contains("temperate ocean")
                || name.contains("cold ocean")) {
                return false;
            }
        }
        if (biome.getEnableSnow() || biome.temperature <= 0.15F) return true;
        return GenLayerAquaOceans.climateAt(seed, x, z) <= -0.30D;
    }

    public static boolean isInitialised() {
        return initialised;
    }
}
