package com.marrybye.aquaacrobatics.common.world;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManager;

import com.marrybye.aquaacrobatics.common.entity.EntityDrowned;
import com.marrybye.aquaacrobatics.common.fluid.FluidlogManager;
import com.marrybye.aquaacrobatics.config.ConfigHandler;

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
        int seaLevel = OceanBlockPlacer.seaLevel(world);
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

                if (Math.abs(chunkX - originChunkX) > 1 || Math.abs(chunkZ - originChunkZ) > 1) continue;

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

                boolean placed = false;
                if (chunkX == originChunkX && chunkZ == originChunkZ) {
                    int rotX = mainTpl.rotatedSizeX(mainRot);
                    int rotZ = mainTpl.rotatedSizeZ(mainRot);
                    int px = chunkMinX + Math.max(0, (16 - rotX) / 2);
                    int pz = chunkMinZ + Math.max(0, (16 - rotZ) / 2);
                    int floor = sampleRuinFloor(world, px, pz, rotX, rotZ, seaLevel);
                    final boolean mainLarge = isLarge;
                    if (floor >= 12) {
                        if (mainTpl.placeInChunk(
                            world,
                            new Random(regionSeed ^ 0x517CC1B727220A95L),
                            px,
                            floor,
                            pz,
                            mainRot,
                            0,
                            chunkMinX,
                            chunkMaxX,
                            chunkMinZ,
                            chunkMaxZ,
                            0.9F,
                            true,
                            (w, r, wx, wy, wz, marker,
                                rot) -> handleMarker(w, r, wx, wy, wz, marker, seaLevel, mainLarge, rot))) {
                            fillFoundation(world, px, floor, pz, rotX, rotZ, warm);
                            placed = true;
                        }
                    }
                }

                // 26.4 OceanRuinPieces.addClusterRuins: 90% chance for a cluster of 4..8 nearby small ruins, each
                // assigned a unique chunk slot from the 8 surrounding chunks (excluding the center chunk).
                if (ruinRand.nextFloat() < 0.9F) {
                    int extras = 4 + ruinRand.nextInt(5);
                    List<int[]> slots = new ArrayList<int[]>(8);
                    for (int sx = -1; sx <= 1; sx++) {
                        for (int sz = -1; sz <= 1; sz++) {
                            if (sx == 0 && sz == 0) continue;
                            slots.add(new int[] { sx, sz });
                        }
                    }
                    Collections.shuffle(slots, ruinRand);
                    for (int i = 0; i < extras; i++) {
                        int[] slot = slots.get(i);
                        int dcx = slot[0];
                        int dcz = slot[1];
                        int offX = ruinRand.nextInt(7);
                        int offZ = ruinRand.nextInt(7);
                        int eRot = ruinRand.nextInt(4);
                        String extraName = pickTemplate(warm, false, ruinRand);

                        int targetChunkX = originChunkX + dcx;
                        int targetChunkZ = originChunkZ + dcz;
                        if (targetChunkX != chunkX || targetChunkZ != chunkZ) continue;
                        if (dcx == 0 && dcz == 0) continue;

                        ModernStructureTemplate extraTpl = ModernStructureTemplate.load(extraName);
                        if (extraTpl == null) continue;
                        int rotX = extraTpl.rotatedSizeX(eRot);
                        int rotZ = extraTpl.rotatedSizeZ(eRot);
                        int ox = chunkMinX + Math.min(offX, Math.max(0, 16 - rotX));
                        int oz = chunkMinZ + Math.min(offZ, Math.max(0, 16 - rotZ));

                        if (!AquaBiomes.isOcean(wcm.getBiomeGenAt(ox + rotX / 2, oz + rotZ / 2))) continue;

                        int eFloor = sampleRuinFloor(world, ox, oz, rotX, rotZ, seaLevel);
                        if (eFloor < 12) continue;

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
                            (w, r, wx, wy, wz, marker,
                                rot) -> handleMarker(w, r, wx, wy, wz, marker, seaLevel, false, rot))) {
                            fillFoundation(world, ox, eFloor, oz, rotX, rotZ, warm);
                            placed = true;
                        }
                    }
                }

                if (placed) {
                    OceanBlockPlacer.relightChunk(world, chunkX, chunkZ);
                }
            }
        }
    }

    private static int sampleRuinFloor(World world, int startX, int startZ, int sizeX, int sizeZ, int seaLevel) {
        int maxFloor = seaLevel - 3;
        int min = Integer.MAX_VALUE;
        int valid = 0;
        int sx = Math.max(1, sizeX - 1);
        int sz = Math.max(1, sizeZ - 1);
        int[][] pts = { { startX, startZ }, { startX + sx, startZ }, { startX, startZ + sz },
            { startX + sx, startZ + sz }, { startX + sizeX / 2, startZ + sizeZ / 2 } };
        for (int[] p : pts) {
            int f = OceanBlockPlacer.findFloorLoaded(world, p[0], p[1]);
            if (f >= 10 && f <= maxFloor && OceanBlockPlacer.isWaterLoaded(world, p[0], f + 1, p[1])) {
                if (f < min) min = f;
                valid++;
            }
        }
        return valid >= 3 ? min : -1;
    }

    /** Fills downward foundation pillars beneath a ruin placed on a sloped seabed so edges never float. */
    private static void fillFoundation(World world, int startX, int baseY, int startZ, int sizeX, int sizeZ,
        boolean warm) {
        Block support = warm ? Blocks.sandstone : Blocks.stonebrick;
        for (int dx = 0; dx < sizeX; dx++) {
            for (int dz = 0; dz < sizeZ; dz++) {
                int wx = startX + dx;
                int wz = startZ + dz;
                Block base = OceanBlockPlacer.getBlockLoaded(world, wx, baseY, wz);
                if (base == null || !base.isOpaqueCube()) continue;
                for (int y = baseY - 1; y >= Math.max(4, baseY - 16); y--) {
                    Block below = OceanBlockPlacer.getBlockLoaded(world, wx, y, wz);
                    if (below == null || below.isOpaqueCube()) break;
                    OceanBlockPlacer.setBlockFast(world, wx, y, wz, support, 0);
                }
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

    private static void handleMarker(World world, Random rand, int x, int y, int z, String marker, int seaLevel,
        boolean large, int rotation) {
        if ("chest".equals(marker)) {
            Block existing = OceanBlockPlacer.getBlockLoaded(world, x, y, z);
            if (existing != Blocks.chest) {
                OceanBlockPlacer
                    .setBlockFast(world, x, y, z, Blocks.chest, ModernStructureTemplate.chestMetaForRotation(rotation));
            }
            if (y < seaLevel) {
                FluidlogManager.setWaterloggedWorldgen(world, x, y, z);
            }
            TileEntity tile = world.getTileEntity(x, y, z);
            if (tile instanceof TileEntityChest) {
                OceanLoot.fillRuinChest((TileEntityChest) tile, rand, large);
            }
        } else if ("drowned".equals(marker) && !world.isRemote) {
            if (world.difficultySetting == EnumDifficulty.PEACEFUL) return;
            if (!ConfigHandler.OceanConfig.spawnDrowned) return;
            EntityDrowned drowned = new EntityDrowned(world);
            drowned.setLocationAndAngles(x + 0.5D, y, z + 0.5D, rand.nextFloat() * 360.0F, 0.0F);
            drowned.onSpawnWithEgg(null);
            drowned.func_110163_bv();
            world.spawnEntityInWorld(drowned);
        }
    }
}
