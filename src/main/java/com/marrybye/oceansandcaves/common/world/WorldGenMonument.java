package com.marrybye.oceansandcaves.common.world;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManager;

/**
 * Places the full Minecraft 26.4 Ocean Monument ({@link OceanMonumentPieces.MonumentBuilding}, 58x23x58) on a 32-chunk
 * grid (matching 26.4 {@code ocean_monuments} structure_set spacing=32, separation=5).
 *
 * <p>
 * Biome checks sample {@link WorldChunkManager#getBiomeGenAt(int, int)} directly without loading neighbour chunks,
 * and every chunk writes strictly inside its own {@code [chunkX*16 .. chunkX*16+15]} slice so there is zero cascading
 * world generation. Support pillars extend down to any seabed depth via {@code fillColumnDown}, matching 26.4.
 */
public final class WorldGenMonument {

    private static final int SPACING = 32;
    private static final int SEPARATION = 5;
    private static final int SALT = 10387313;
    /** Distance between the vanilla deep ocean floor and y 39. */
    private static final int FLOOR_CLEARANCE = 7;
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
                if (!isValidMonumentSite(wcm, originX, originZ)) continue;

                int baseY = findBaseY(world, chunkX, chunkZ, originX, originZ);
                OceanMonumentPieces.MonumentBuilding building = getOrCreateBuilding(
                    world,
                    seed,
                    originChunkX,
                    originChunkZ,
                    originX - 29,
                    originZ - 29,
                    baseY);

                if (building.bb.intersectsXZ(chunkBB)) {
                    OceanStructureData.get(world)
                        .addMonument(originX, baseY, originZ);
                    Random pieceRand = new Random(regionSeed ^ (chunkX * 4987142L) ^ (chunkZ * 5947611L));
                    building.postProcess(world, pieceRand, chunkBB);
                }
            }
        }
    }

    /**
     * 26.4 puts every monument at y 39, a few blocks above its ocean floor. Where the real floor is much deeper the
     * monument follows it instead of standing on tall pillars. The first generated chunk decides for all others.
     */
    private static int findBaseY(World world, int chunkX, int chunkZ, int originX, int originZ) {
        int known = OceanStructureData.get(world)
            .monumentY(originX, originZ);
        if (known > 0) return known;
        int sum = 0;
        int count = 0;
        for (int x = chunkX * 16; x < chunkX * 16 + 32; x += 5) {
            for (int z = chunkZ * 16; z < chunkZ * 16 + 32; z += 5) {
                int floor = OceanBlockPlacer.findFloorLoaded(world, x, z);
                if (floor < 0) continue;
                sum += floor;
                count++;
            }
        }
        int usual = Math.max(15, OceanBlockPlacer.seaLevel(world) - 24);
        return count == 0 ? usual : Math.max(10, Math.min(usual, sum / count + FLOOR_CLEARANCE));
    }

    /**
     * Returns the bounding box of a monument whose center is within {@code maxDistBlocks} horizontally of
     * {@code (blockX, blockZ)}, or {@code null} if none is nearby. Used by {@code OceanSpawnHandler} for ongoing
     * monument guardian respawning without extra world save bloat.
     */
    public static OceanMonumentPieces.BBox findNearbyMonument(World world, int blockX, int blockZ, int maxDistBlocks) {
        int[] monument = OceanStructureData.get(world)
            .findNearestMonument(blockX, blockZ, maxDistBlocks);
        if (monument == null) return null;
        int originX = monument[0];
        int baseY = monument[1];
        int originZ = monument[2];
        return new OceanMonumentPieces.BBox(originX - 29, baseY, originZ - 29, originX + 28, baseY + 22, originZ + 28);
    }

    public static synchronized void clearCache() {
        CACHE.clear();
    }

    private static boolean isValidMonumentSite(WorldChunkManager wcm, int originX, int originZ) {
        // 26.4 OceanMonumentStructure biome check: center must be deep ocean, 4 corners at +/-29 must be ocean.
        BiomeGenBase centerBiome = wcm.getBiomeGenAt(originX, originZ);
        if (!AquaBiomes.isOcean(centerBiome) || !AquaBiomes.isDeep(centerBiome)) {
            return false;
        }
        return AquaBiomes.isOcean(wcm.getBiomeGenAt(originX - 29, originZ - 29))
            && AquaBiomes.isOcean(wcm.getBiomeGenAt(originX + 29, originZ - 29))
            && AquaBiomes.isOcean(wcm.getBiomeGenAt(originX - 29, originZ + 29))
            && AquaBiomes.isOcean(wcm.getBiomeGenAt(originX + 29, originZ + 29));
    }

    private static synchronized OceanMonumentPieces.MonumentBuilding getOrCreateBuilding(World world, long seed,
        int originChunkX, int originChunkZ, int west, int north, int baseY) {
        int dimensionId = world.provider != null ? world.provider.dimensionId : 0;
        long key = (seed * 31L) ^ (((long) originChunkX << 32) | (originChunkZ & 0xFFFFFFFFL))
            ^ (baseY * 0x9E3779B9L)
            ^ ((long) dimensionId * 0xC2B2AE3D27D4EB4FL);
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
