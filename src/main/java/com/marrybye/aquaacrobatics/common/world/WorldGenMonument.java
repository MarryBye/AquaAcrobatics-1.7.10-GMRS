package com.marrybye.aquaacrobatics.common.world;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManager;

import com.marrybye.aquaacrobatics.integration.rwg.RwgCompat;

/**
 * Places the full Minecraft 26.4 Ocean Monument ({@link OceanMonumentPieces.MonumentBuilding}, 58x23x58) on a 32-chunk
 * grid (matching 26.4 {@code ocean_monuments} structure_set spacing=32, separation=5).
 *
 * <p>
 * Biome checks sample {@link WorldChunkManager#getBiomeGenAt(int, int)} directly without loading neighbour chunks,
 * and every chunk writes strictly inside its own {@code [chunkX*16 .. chunkX*16+15]} slice so there is zero cascading
 * world generation.
 */
public final class WorldGenMonument {

    private static final int SPACING = 32;
    private static final int SEPARATION = 5;
    private static final int SALT = 10387313;
    private static final int[] HORIZONTAL_DIRS = { OceanMonumentPieces.DIR_NORTH, OceanMonumentPieces.DIR_SOUTH,
        OceanMonumentPieces.DIR_WEST, OceanMonumentPieces.DIR_EAST };

    private static final Map<Long, OceanMonumentPieces.MonumentBuilding> CACHE = new LinkedHashMap<Long, OceanMonumentPieces.MonumentBuilding>(
        16,
        0.75F,
        true) {

        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, OceanMonumentPieces.MonumentBuilding> eldest) {
            return size() > 16;
        }
    };

    private WorldGenMonument() {}

    public static void tryGenerate(World world, Random random, int chunkX, int chunkZ) {
        int regionX = Math.floorDiv(chunkX, SPACING);
        int regionZ = Math.floorDiv(chunkZ, SPACING);
        long seed = world.getSeed();
        WorldChunkManager wcm = world.getWorldChunkManager();
        if (wcm == null) return;

        OceanMonumentPieces.BBox chunkBB = new OceanMonumentPieces.BBox(
            chunkX * 16,
            0,
            chunkZ * 16,
            chunkX * 16 + 15,
            255,
            chunkZ * 16 + 15);

        for (int rx = regionX - 1; rx <= regionX + 1; rx++) {
            for (int rz = regionZ - 1; rz <= regionZ + 1; rz++) {
                long regionSeed = (long) rx * 341873128712L + (long) rz * 132897987541L + seed + SALT;
                Random regionRand = new Random(regionSeed);
                int range = SPACING - SEPARATION;
                int originChunkX = rx * SPACING + (regionRand.nextInt(range) + regionRand.nextInt(range)) / 2;
                int originChunkZ = rz * SPACING + (regionRand.nextInt(range) + regionRand.nextInt(range)) / 2;

                // Monument is 58x58 blocks centered around origin (originX - 29 .. originX + 28).
                if (Math.abs(chunkX - originChunkX) > 3 || Math.abs(chunkZ - originChunkZ) > 3) continue;

                int originX = originChunkX * 16 + 8;
                int originZ = originChunkZ * 16 + 8;

                // 26.4 OceanMonumentStructure biome check: center and 4 corners at +/-29 must be ocean, center deep
                // (or ocean in custom generators like RWG).
                BiomeGenBase centerBiome = wcm.getBiomeGenAt(originX, originZ);
                if (!AquaBiomes.isOcean(centerBiome)) continue;
                boolean rwg = RwgCompat.isRwg(wcm);
                int terrainY = RwgCompat.terrainHeight(wcm, originX, originZ);
                if (rwg) {
                    // Monuments need a deep column; anchoring them at a fixed y=39 made them float or bury
                    // themselves in the varying RWG sea floor.
                    if (terrainY < 15 || terrainY > 42) continue;
                } else if (AquaBiomes.isAquaOcean(centerBiome) && !AquaBiomes.isDeep(centerBiome)) {
                    continue;
                }
                if (!AquaBiomes.isOcean(wcm.getBiomeGenAt(originX - 29, originZ - 29))
                    || !AquaBiomes.isOcean(wcm.getBiomeGenAt(originX + 29, originZ - 29))
                    || !AquaBiomes.isOcean(wcm.getBiomeGenAt(originX - 29, originZ + 29))
                    || !AquaBiomes.isOcean(wcm.getBiomeGenAt(originX + 29, originZ + 29))) {
                    continue;
                }

                int baseY = rwg ? terrainY : 39;
                OceanMonumentPieces.MonumentBuilding building = getOrCreateBuilding(
                    seed,
                    originChunkX,
                    originChunkZ,
                    originX - 29,
                    originZ - 29,
                    baseY);

                if (building.bb.intersectsXZ(chunkBB)) {
                    Random pieceRand = new Random(regionSeed ^ (chunkX * 4987142L) ^ (chunkZ * 5947611L));
                    building.postProcess(world, pieceRand, chunkBB);
                    OceanBlockPlacer.relightChunk(world, chunkX, chunkZ);
                }
                return;
            }
        }
    }

    private static synchronized OceanMonumentPieces.MonumentBuilding getOrCreateBuilding(long seed, int originChunkX,
        int originChunkZ, int west, int north, int baseY) {
        long key = (seed * 31L) ^ (((long) originChunkX << 32) | (originChunkZ & 0xFFFFFFFFL)) ^ (baseY * 0x9E3779B9L);
        OceanMonumentPieces.MonumentBuilding building = CACHE.get(key);
        if (building == null) {
            Random buildRand = new Random(seed ^ (originChunkX * 341873128712L) ^ (originChunkZ * 132897987541L));
            int direction = HORIZONTAL_DIRS[buildRand.nextInt(4)];
            building = new OceanMonumentPieces.MonumentBuilding(buildRand, west, north, direction);
            if (baseY != 39) {
                building.moveY(baseY - 39);
            }
            CACHE.put(key, building);
        }
        return building;
    }
}
