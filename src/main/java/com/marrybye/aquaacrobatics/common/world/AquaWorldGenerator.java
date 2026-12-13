package com.marrybye.aquaacrobatics.common.world;

import java.util.Random;

import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.IChunkProvider;

import com.marrybye.aquaacrobatics.config.ConfigHandler;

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

        if (isOcean) {
            // Seal any stray floating air pockets submerged in ocean water before structures generate.
            OceanBlockPlacer.sealSubmergedAirPockets(world, chunkX, chunkZ);

            // Structures first so vegetation can grow cleanly around them and never be overwritten.
            if (ConfigHandler.oceanConfig.generateMonuments) {
                WorldGenMonument.tryGenerate(world, random, chunkX, chunkZ);
            }
            if (ConfigHandler.oceanConfig.generateOceanRuins) {
                WorldGenOceanRuins.tryGenerate(world, random, chunkX, chunkZ);
            }
            if (ConfigHandler.oceanConfig.generateUnderwaterMagma) {
                WorldGenUnderwaterMagma.generate(world, random, chunkX, chunkZ, AquaBiomes.isDeep(biome));
            }

            boolean frozen = AquaBiomes.isFrozen(biome, seed, centerX, centerZ);
            if (!frozen && !touchesRiver) {
                boolean warmReef = AquaBiomes.isWarmReef(biome, seed, centerX, centerZ);
                boolean lukewarm = !warmReef && AquaBiomes.isLukewarm(biome, seed, centerX, centerZ);
                boolean deep = AquaBiomes.isDeep(biome);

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
                        int sgCount = lukewarm ? 64 : (deep ? 48 : 40);
                        float tallChance = deep ? 0.5F : 0.3F;
                        WorldGenSeagrass.generate(world, random, chunkX, chunkZ, sgCount, tallChance);
                    }
                }
            }
        }

        if (isOcean || isBeach) {
            if (ConfigHandler.oceanConfig.generateOceanRuins) {
                WorldGenShipwreck.tryGenerate(world, random, chunkX, chunkZ);
            }
            if (ConfigHandler.oceanConfig.generateBuriedTreasure) {
                WorldGenBuriedTreasure.tryGenerate(world, random, chunkX, chunkZ);
            }
        }
    }

    private static boolean isRiverAt(World world, int x, int z) {
        return AquaBiomes.isRiver(world.getBiomeGenForCoords(x, z));
    }
}
