package com.marrybye.aquaacrobatics.common.world;

import java.util.Random;

import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.IChunkProvider;

import com.marrybye.aquaacrobatics.config.ConfigHandler;
import com.marrybye.aquaacrobatics.integration.rwg.RwgCompat;

import cpw.mods.fml.common.IWorldGenerator;

/**
 * Dispatches Minecraft 26.4 ocean features and structures strictly per-biome without cascading chunk generation:
 * <ul>
 * <li>Warm Ocean: {@code warm_ocean_vegetation} (coral tree/claw/mushroom), {@code sea_pickle},
 * {@code seagrass_warm}</li>
 * <li>Lukewarm Ocean: {@code kelp_warm}, {@code seagrass_warm}</li>
 * <li>Ocean / Deep Ocean / Cold Ocean: {@code kelp_cold}, {@code seagrass_normal/deep/cold}</li>
 * <li>Frozen Ocean: structures only (no coral, kelp or seagrass)</li>
 * </ul>
 */
public class AquaWorldGenerator implements IWorldGenerator {

    public static void init() {
        cpw.mods.fml.common.registry.GameRegistry.registerWorldGenerator(new AquaWorldGenerator(), 0);
    }

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkProvider chunkGenerator,
        IChunkProvider chunkProvider) {
        if (world.provider.dimensionId != 0) return;
        if (ConfigHandler.oceanConfig == null || !ConfigHandler.oceanConfig.generateOceans) return;

        int centerX = chunkX * 16 + 8;
        int centerZ = chunkZ * 16 + 8;
        long seed = world.getSeed();
        BiomeGenBase biome = world.getBiomeGenForCoords(centerX, centerZ);
        boolean isOcean = AquaBiomes.isOcean(biome);
        boolean isBeach = biome == BiomeGenBase.beach || biome == BiomeGenBase.coldBeach
            || biome == BiomeGenBase.stoneBeach;
        // Coral and kelp features can reach several blocks past the chunk border. Do not start them in an ocean
        // chunk that touches a river, otherwise a warm river receives coral appendages from the neighbouring ocean.
        boolean touchesRiver = isRiverAt(world, centerX - 7, centerZ - 7) || isRiverAt(world, centerX + 7, centerZ - 7)
            || isRiverAt(world, centerX - 7, centerZ + 7)
            || isRiverAt(world, centerX + 7, centerZ + 7);
        boolean deepOcean = AquaBiomes.isDeep(biome)
            || RwgCompat.isDeepOcean(world.getWorldChunkManager(), centerX, centerZ);

        if (isOcean) {
            // Seal any stray floating air pockets submerged in ocean water before structures generate.
            OceanBlockPlacer.sealSubmergedAirPockets(world, chunkX, chunkZ);

            if (ConfigHandler.oceanConfig.generateMonuments) {
                WorldGenMonument.tryGenerate(world, random, chunkX, chunkZ);
            }
        }

        // Structure methods check the biome at the structure origin themselves. They must also run in non-ocean
        // slices, otherwise multi-chunk wrecks and ruins lose everything outside the origin chunk.
        if (ConfigHandler.oceanConfig.generateOceanRuins) {
            WorldGenOceanRuins.tryGenerate(world, random, chunkX, chunkZ);
            WorldGenShipwreck.tryGenerate(world, random, chunkX, chunkZ);
        }

        if (isOcean) {
            if (ConfigHandler.oceanConfig.generateUnderwaterMagma) {
                WorldGenUnderwaterMagma.generate(world, random, chunkX, chunkZ, deepOcean);
            }

            boolean frozen = AquaBiomes.isFrozen(biome, seed, centerX, centerZ);
            if (!frozen && !touchesRiver) {
                boolean warmReef = AquaBiomes.isWarmReef(biome, seed, centerX, centerZ);
                boolean lukewarm = !warmReef && AquaBiomes.isLukewarm(biome, seed, centerX, centerZ);

                if (warmReef) {
                    if (ConfigHandler.oceanConfig.generateCoral) {
                        WorldGenCoral.generate(world, random, chunkX, chunkZ);
                    }
                    if (ConfigHandler.oceanConfig.generateSeagrass) {
                        WorldGenSeagrass.generate(world, random, chunkX, chunkZ, 64, 0.3F);
                    }
                } else {
                    if (ConfigHandler.oceanConfig.generateKelp) {
                        WorldGenKelp.generate(world, random, chunkX, chunkZ, lukewarm);
                    }
                    if (ConfigHandler.oceanConfig.generateSeagrass) {
                        int sgCount = lukewarm ? 64 : (deepOcean ? 48 : 40);
                        float tallChance = deepOcean ? 0.5F : 0.3F;
                        WorldGenSeagrass.generate(world, random, chunkX, chunkZ, sgCount, tallChance);
                    }
                }
            }
        }

        if ((isOcean || isBeach) && ConfigHandler.oceanConfig.generateBuriedTreasure) {
            WorldGenBuriedTreasure.tryGenerate(world, random, chunkX, chunkZ);
        }
    }

    private static boolean isRiverAt(World world, int x, int z) {
        return AquaBiomes.isRiver(world.getBiomeGenForCoords(x, z));
    }
}
