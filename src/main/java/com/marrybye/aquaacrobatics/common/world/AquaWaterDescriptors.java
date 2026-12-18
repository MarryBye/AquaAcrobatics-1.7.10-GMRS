package com.marrybye.aquaacrobatics.common.world;

import net.minecraft.world.biome.BiomeGenBase;

import com.marrybye.aquaacrobatics.AquaAcrobatics;
import com.marrybye.aquaacrobatics.config.ConfigHandler;
import com.marrybye.worldclimatecontroller.api.BiomeDescriptor;
import com.marrybye.worldclimatecontroller.api.BiomeRegistry;
import com.marrybye.worldclimatecontroller.api.BiomeRole;

/**
 * Declares Aqua's 12 modern water biomes to WorldClimateController. Positive priority marks Aqua as the water biome
 * owner, so WCC selects these biomes for vanilla and RWG worlds without any RWG-specific reflection bridge.
 */
public final class AquaWaterDescriptors {

    private static final int WATER_OWNER_PRIORITY = 100;

    private AquaWaterDescriptors() {}

    public static void register() {
        if (ConfigHandler.oceanConfig != null && !ConfigHandler.oceanConfig.generateOceans) {
            return;
        }
        if (AquaBiomes.frozenOcean != null) {
            ocean(AquaBiomes.frozenOcean, 0, 1.0F);
        }
        if (AquaBiomes.deepFrozenOcean != null) {
            deep(AquaBiomes.deepFrozenOcean, 0, 1.0F);
        }
        if (AquaBiomes.coldOcean != null) {
            ocean(AquaBiomes.coldOcean, 1, 1.0F);
        }
        if (AquaBiomes.deepColdOcean != null) {
            deep(AquaBiomes.deepColdOcean, 1, 1.0F);
        }
        if (AquaBiomes.oceanBiome != null) {
            ocean(AquaBiomes.oceanBiome, 2, 1.0F);
        }
        if (AquaBiomes.deepOceanBiome != null) {
            deep(AquaBiomes.deepOceanBiome, 2, 1.0F);
        }
        if (AquaBiomes.lukewarmOcean != null) {
            ocean(AquaBiomes.lukewarmOcean, 3, 1.0F);
        }
        if (AquaBiomes.deepLukewarmOcean != null) {
            deep(AquaBiomes.deepLukewarmOcean, 3, 1.0F);
        }
        if (AquaBiomes.warmOcean != null) {
            ocean(AquaBiomes.warmOcean, 4, 1.0F);
            deep(AquaBiomes.warmOcean, 4, 0.65F);
        }
        if (AquaBiomes.deepWarmOcean != null) {
            deep(AquaBiomes.deepWarmOcean, 4, 0.35F);
        }
        if (AquaBiomes.river != null) {
            river(AquaBiomes.river, 1, 4, 1.0F);
        }
        if (AquaBiomes.frozenRiver != null) {
            river(AquaBiomes.frozenRiver, 0, 0, 1.0F);
        }
    }

    private static void ocean(BiomeGenBase biome, int band, float weight) {
        register(
            new BiomeDescriptor(biome, AquaAcrobatics.MODID).roles(BiomeRole.OCEAN)
                .temperatureBand(band)
                .priority(WATER_OWNER_PRIORITY)
                .weight(weight));
    }

    private static void deep(BiomeGenBase biome, int band, float weight) {
        register(
            new BiomeDescriptor(biome, AquaAcrobatics.MODID).roles(BiomeRole.DEEP_OCEAN)
                .temperatureBand(band)
                .priority(WATER_OWNER_PRIORITY)
                .weight(weight));
    }

    private static void river(BiomeGenBase biome, int minBand, int maxBand, float weight) {
        register(
            new BiomeDescriptor(biome, AquaAcrobatics.MODID).roles(BiomeRole.RIVER)
                .temperatureBands(minBand, maxBand)
                .priority(WATER_OWNER_PRIORITY)
                .weight(weight));
    }

    private static void register(BiomeDescriptor descriptor) {
        BiomeRegistry.register(descriptor);
    }
}
