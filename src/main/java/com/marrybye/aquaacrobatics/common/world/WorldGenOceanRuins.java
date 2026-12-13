package com.marrybye.aquaacrobatics.common.world;

import java.util.Random;

import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManager;

import com.marrybye.aquaacrobatics.common.entity.EntityDrowned;
import com.marrybye.aquaacrobatics.common.fluid.FluidlogManager;
import com.marrybye.aquaacrobatics.integration.rwg.RwgCompat;

/**
 * Direct port of Minecraft 26.4 {@code OceanRuinPieces} using the official 48 underwater ruin {@code .nbt} templates
 * (warm sandstone ruins in warm/lukewarm oceans, stone-brick/mossy/cracked ruins in cold/normal oceans), with
 * spacing=20, separation=8, salt=14357621, integrity decay and drowned guardians.
 */
public final class WorldGenOceanRuins {

    private static final int SPACING = 20;
    private static final int SEPARATION = 8;
    private static final int SALT = 14357621;

    private static final String[] WARM_SMALL = { "underwater_ruin/warm_1", "underwater_ruin/warm_2",
        "underwater_ruin/warm_3", "underwater_ruin/warm_4", "underwater_ruin/warm_5", "underwater_ruin/warm_6",
        "underwater_ruin/warm_7", "underwater_ruin/warm_8" };
    private static final String[] WARM_BIG = { "underwater_ruin/big_warm_4", "underwater_ruin/big_warm_5",
        "underwater_ruin/big_warm_6", "underwater_ruin/big_warm_7" };

    private static final String[] COLD_BRICK = { "underwater_ruin/brick_1", "underwater_ruin/brick_2",
        "underwater_ruin/brick_3", "underwater_ruin/brick_4", "underwater_ruin/brick_5", "underwater_ruin/brick_6",
        "underwater_ruin/brick_7", "underwater_ruin/brick_8" };
    private static final String[] COLD_CRACKED = { "underwater_ruin/cracked_1", "underwater_ruin/cracked_2",
        "underwater_ruin/cracked_3", "underwater_ruin/cracked_4", "underwater_ruin/cracked_5",
        "underwater_ruin/cracked_6", "underwater_ruin/cracked_7", "underwater_ruin/cracked_8" };
    private static final String[] COLD_MOSSY = { "underwater_ruin/mossy_1", "underwater_ruin/mossy_2",
        "underwater_ruin/mossy_3", "underwater_ruin/mossy_4", "underwater_ruin/mossy_5", "underwater_ruin/mossy_6",
        "underwater_ruin/mossy_7", "underwater_ruin/mossy_8" };

    private static final String[] COLD_BIG_BRICK = { "underwater_ruin/big_brick_1", "underwater_ruin/big_brick_2",
        "underwater_ruin/big_brick_3", "underwater_ruin/big_brick_8" };
    private static final String[] COLD_BIG_CRACKED = { "underwater_ruin/big_cracked_1", "underwater_ruin/big_cracked_2",
        "underwater_ruin/big_cracked_3", "underwater_ruin/big_cracked_8" };
    private static final String[] COLD_BIG_MOSSY = { "underwater_ruin/big_mossy_1", "underwater_ruin/big_mossy_2",
        "underwater_ruin/big_mossy_3", "underwater_ruin/big_mossy_8" };

    private WorldGenOceanRuins() {}

    public static void tryGenerate(World world, Random random, int chunkX, int chunkZ) {
        WorldChunkManager wcm = world.getWorldChunkManager();
        if (wcm == null) return;

        int regionX = Math.floorDiv(chunkX, SPACING);
        int regionZ = Math.floorDiv(chunkZ, SPACING);
        long seed = world.getSeed();
        int chunkMinX = chunkX * 16;
        int chunkMaxX = chunkMinX + 15;
        int chunkMinZ = chunkZ * 16;
        int chunkMaxZ = chunkMinZ + 15;

        for (int rx = regionX - 1; rx <= regionX + 1; rx++) {
            for (int rz = regionZ - 1; rz <= regionZ + 1; rz++) {
                long regionSeed = (long) rx * 341873128712L + (long) rz * 132897987541L + seed + SALT;
                Random ruinRand = new Random(regionSeed);
                int range = SPACING - SEPARATION;
                int originChunkX = rx * SPACING + ruinRand.nextInt(range);
                int originChunkZ = rz * SPACING + ruinRand.nextInt(range);

                if (Math.abs(chunkX - originChunkX) > 2 || Math.abs(chunkZ - originChunkZ) > 2) continue;

                int originX = originChunkX * 16;
                int originZ = originChunkZ * 16;
                BiomeGenBase biome = wcm.getBiomeGenAt(originX + 8, originZ + 8);
                if (!AquaBiomes.isOcean(biome)) continue;

                boolean warm = AquaBiomes.isWarm(biome, seed, originX + 8, originZ + 8);
                boolean isLarge = ruinRand.nextFloat() < 0.3F;
                String mainName = pickTemplate(warm, isLarge, ruinRand);
                ModernStructureTemplate mainTpl = ModernStructureTemplate.load(mainName);
                if (mainTpl == null) continue;

                int mainRot = ruinRand.nextInt(4);
                int terrainFloor = RwgCompat.terrainHeight(wcm, originX + 8, originZ + 8);
                int defaultFloor = terrainFloor >= 14 && terrainFloor <= 56 ? terrainFloor
                    : (AquaBiomes.isDeep(biome) ? 33 : 44);
                int mainFloor = defaultFloor;
                if (!RwgCompat.isRwg(wcm) && chunkX == originChunkX
                    && chunkZ == originChunkZ
                    && mainTpl.rotatedSizeX(mainRot) <= 15
                    && mainTpl.rotatedSizeZ(mainRot) <= 15) {
                    int sampled = OceanBlockPlacer.findFloorLoaded(world, originX + 6, originZ + 6);
                    if (sampled >= 14 && sampled <= 56
                        && OceanBlockPlacer.isWaterLoaded(world, originX + 6, sampled + 1, originZ + 6)) {
                        mainFloor = sampled;
                    }
                }

                boolean placed = mainTpl.placeInChunk(
                    world,
                    new Random(regionSeed ^ 0x517CC1B727220A95L),
                    originX,
                    mainFloor,
                    originZ,
                    mainRot,
                    0,
                    chunkMinX,
                    chunkMaxX,
                    chunkMinZ,
                    chunkMaxZ,
                    0.9F,
                    true,
                    (w, r, wx, wy, wz, marker, rot) -> handleMarker(w, r, wx, wy, wz, marker));

                // 26.4 OceanRuinPieces.addClusterRuins: 90% chance for a cluster of 4..8 nearby small ruins.
                if (ruinRand.nextFloat() < 0.9F) {
                    int extras = 4 + ruinRand.nextInt(5);
                    for (int i = 0; i < extras; i++) {
                        int ox = originX + ruinRand.nextInt(33) - 16;
                        int oz = originZ + ruinRand.nextInt(33) - 16;
                        int eRot = ruinRand.nextInt(4);
                        String extraName = pickTemplate(warm, false, ruinRand);
                        ModernStructureTemplate extraTpl = ModernStructureTemplate.load(extraName);
                        if (extraTpl == null) continue;
                        int eFloor = defaultFloor;
                        int extraTerrain = RwgCompat.terrainHeight(wcm, ox, oz);
                        if (extraTerrain >= 14 && extraTerrain <= 56) {
                            eFloor = extraTerrain;
                        } else if (!RwgCompat.isRwg(wcm) && ox >= chunkMinX
                            && ox <= chunkMaxX
                            && oz >= chunkMinZ
                            && oz <= chunkMaxZ) {
                                int sampled = OceanBlockPlacer.findFloorLoaded(world, ox, oz);
                                if (sampled >= 14 && sampled <= 56
                                    && OceanBlockPlacer.isWaterLoaded(world, ox, sampled + 1, oz)) {
                                    eFloor = sampled;
                                }
                            }
                        if (extraTpl.placeInChunk(
                            world,
                            new Random(regionSeed + i * 7919L),
                            ox,
                            eFloor,
                            oz,
                            eRot,
                            0,
                            chunkMinX,
                            chunkMaxX,
                            chunkMinZ,
                            chunkMaxZ,
                            0.85F,
                            true,
                            (w, r, wx, wy, wz, marker, rot) -> handleMarker(w, r, wx, wy, wz, marker))) {
                            placed = true;
                        }
                    }
                }

                if (placed) {
                    OceanBlockPlacer.relightChunk(world, chunkX, chunkZ);
                }
                return;
            }
        }
    }

    private static String pickTemplate(boolean warm, boolean large, Random rand) {
        if (warm) {
            String[] pool = large ? WARM_BIG : WARM_SMALL;
            return pool[rand.nextInt(pool.length)];
        }
        int style = rand.nextInt(3);
        if (large) {
            String[] pool = style == 0 ? COLD_BIG_BRICK : style == 1 ? COLD_BIG_CRACKED : COLD_BIG_MOSSY;
            return pool[rand.nextInt(pool.length)];
        }
        String[] pool = style == 0 ? COLD_BRICK : style == 1 ? COLD_CRACKED : COLD_MOSSY;
        return pool[rand.nextInt(pool.length)];
    }

    private static void handleMarker(World world, Random rand, int x, int y, int z, String marker) {
        if ("chest".equals(marker)) {
            world.setBlock(x, y, z, Blocks.chest, 2, 2);
            if (y < 63) {
                FluidlogManager.setWaterloggedWorldgen(world, x, y, z);
            }
            TileEntity tile = world.getTileEntity(x, y, z);
            if (tile instanceof TileEntityChest) {
                OceanLoot.fillRuinChest((TileEntityChest) tile, rand);
            }
        } else if ("drowned".equals(marker) && !world.isRemote) {
            EntityDrowned drowned = new EntityDrowned(world);
            drowned.setLocationAndAngles(x + 0.5D, y, z + 0.5D, rand.nextFloat() * 360.0F, 0.0F);
            drowned.onSpawnWithEgg(null);
            drowned.func_110163_bv(); // persist at the ruin just like 26.4 OceanRuinPieces
            world.spawnEntityInWorld(drowned);
        }
    }
}
