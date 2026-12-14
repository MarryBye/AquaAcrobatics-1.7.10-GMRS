package com.marrybye.aquaacrobatics.common.world;

import java.util.Random;

import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManager;

import com.marrybye.aquaacrobatics.common.fluid.FluidlogManager;

/**
 * Direct port of Minecraft 26.4 {@code ShipwreckPieces} using the official 20 shipwreck {@code .nbt} structure
 * templates, spacing=24, separation=4, salt=165745295.
 *
 * <p>
 * Every shipwreck template is at most 28 blocks long and fits completely inside the 32x32 {@code 2x2} chunk window
 * {@code (originChunkX..originChunkX+1, originChunkZ..originChunkZ+1)} that Forge guarantees is already generated and
 * loaded when {@code IWorldGenerator.generate(originChunkX, originChunkZ)} runs. Placing the full hull in a single
 * pass lets us sample the exact seabed under the footprint in any world generator (vanilla, RWG, BoP, etc.) with zero
 * floating hulls, zero chunk-border shearing, and zero cascading chunk loads.
 */
public final class WorldGenShipwreck {

    private static final int SPACING = 24;
    private static final int SEPARATION = 4;
    private static final int SALT = 165745295;

    private static final String[] BEACHED_TEMPLATES = { "shipwreck/with_mast", "shipwreck/sideways_full",
        "shipwreck/sideways_fronthalf", "shipwreck/sideways_backhalf", "shipwreck/rightsideup_full",
        "shipwreck/rightsideup_fronthalf", "shipwreck/rightsideup_backhalf", "shipwreck/with_mast_degraded",
        "shipwreck/rightsideup_full_degraded", "shipwreck/rightsideup_fronthalf_degraded",
        "shipwreck/rightsideup_backhalf_degraded" };

    private static final String[] OCEAN_TEMPLATES = { "shipwreck/with_mast", "shipwreck/upsidedown_full",
        "shipwreck/upsidedown_fronthalf", "shipwreck/upsidedown_backhalf", "shipwreck/sideways_full",
        "shipwreck/sideways_fronthalf", "shipwreck/sideways_backhalf", "shipwreck/rightsideup_full",
        "shipwreck/rightsideup_fronthalf", "shipwreck/rightsideup_backhalf", "shipwreck/with_mast_degraded",
        "shipwreck/upsidedown_full_degraded", "shipwreck/upsidedown_fronthalf_degraded",
        "shipwreck/upsidedown_backhalf_degraded", "shipwreck/sideways_full_degraded",
        "shipwreck/sideways_fronthalf_degraded", "shipwreck/sideways_backhalf_degraded",
        "shipwreck/rightsideup_full_degraded", "shipwreck/rightsideup_fronthalf_degraded",
        "shipwreck/rightsideup_backhalf_degraded" };

    private WorldGenShipwreck() {}

    public static void tryGenerate(World world, Random random, int chunkX, int chunkZ) {
        WorldChunkManager wcm = world.getWorldChunkManager();
        if (wcm == null) return;

        int regionX = Math.floorDiv(chunkX, SPACING);
        int regionZ = Math.floorDiv(chunkZ, SPACING);
        long seed = world.getSeed();

        long regionSeed = (long) regionX * 341873128712L + (long) regionZ * 132897987541L + seed + SALT;
        Random shipRand = new Random(regionSeed);
        int range = SPACING - SEPARATION;
        int originChunkX = regionX * SPACING + shipRand.nextInt(range);
        int originChunkZ = regionZ * SPACING + shipRand.nextInt(range);
        if (chunkX != originChunkX || chunkZ != originChunkZ) return;

        int windowMinX = originChunkX * 16;
        int windowMinZ = originChunkZ * 16;
        int windowMaxX = windowMinX + 31;
        int windowMaxZ = windowMinZ + 31;

        int rotation = shipRand.nextInt(4);
        BiomeGenBase biome = wcm.getBiomeGenAt(windowMinX + 16, windowMinZ + 16);
        boolean isBeach = AquaBiomes.isBeach(biome);
        boolean isOcean = AquaBiomes.isOcean(biome);
        if (!isOcean && !isBeach) return;

        String[] pool = isBeach ? BEACHED_TEMPLATES : OCEAN_TEMPLATES;
        String templateName = pool[shipRand.nextInt(pool.length)];
        ModernStructureTemplate template = ModernStructureTemplate.load(templateName);
        if (template == null) return;
        int paletteIdx = template.paletteCount() > 1 ? shipRand.nextInt(template.paletteCount()) : 0;

        int rotX = template.rotatedSizeX(rotation);
        int rotZ = template.rotatedSizeZ(rotation);
        // Center the hull inside the guaranteed-loaded 32x32 2x2 population window.
        int startX = windowMinX + Math.max(1, (32 - rotX) / 2);
        int startZ = windowMinZ + Math.max(1, (32 - rotZ) / 2);

        int seaLevel = OceanBlockPlacer.seaLevel(world);
        int baseY = sampleHullFloor(world, startX, startZ, rotX, rotZ, isBeach, seaLevel);
        if (baseY < 0) return;

        final boolean underwater = !isBeach;
        boolean placed = template.placeInChunk(
            world,
            new Random(regionSeed ^ 0x9E3779B97F4A7C15L),
            startX,
            baseY,
            startZ,
            rotation,
            paletteIdx,
            windowMinX,
            windowMaxX,
            windowMinZ,
            windowMaxZ,
            1.0F,
            underwater,
            (w, r, wx, wy, wz, marker, rot) -> handleMarker(w, r, wx, wy, wz, marker, underwater, seaLevel));
        if (placed) {
            int maxCX = (startX + rotX - 1) >> 4;
            int maxCZ = (startZ + rotZ - 1) >> 4;
            for (int cx = startX >> 4; cx <= maxCX; cx++) {
                for (int cz = startZ >> 4; cz <= maxCZ; cz++) {
                    OceanBlockPlacer.relightChunk(world, cx, cz);
                }
            }
        }
    }

    /**
     * Samples the actual loaded terrain/seabed across the hull's footprint (matching 26.4
     * {@code ShipwreckPieces.postProcess} averaging for beached wrecks and min-floor anchoring for sunken hulls).
     */
    private static int sampleHullFloor(World world, int startX, int startZ, int sizeX, int sizeZ, boolean isBeach,
        int seaLevel) {
        int sum = 0;
        int count = 0;
        int min = Integer.MAX_VALUE;
        int centerFloor = -1;
        int stepX = Math.max(1, sizeX - 1);
        int stepZ = Math.max(1, sizeZ - 1);
        int cx = startX + sizeX / 2;
        int cz = startZ + sizeZ / 2;
        int[][] points = { { startX, startZ }, { startX + stepX, startZ }, { startX, startZ + stepZ },
            { startX + stepX, startZ + stepZ }, { cx, cz } };

        for (int i = 0; i < points.length; i++) {
            int[] p = points[i];
            int y = isBeach ? findSurfaceLoaded(world, p[0], p[1], seaLevel)
                : OceanBlockPlacer.findFloorLoaded(world, p[0], p[1]);
            if (y > 8) {
                sum += y;
                count++;
                if (y < min) min = y;
                if (i == 4) centerFloor = y;
            }
        }
        if (count == 0) return -1;

        int avg = sum / count;
        if (isBeach) {
            return Math.max(seaLevel - 2, Math.min(seaLevel + 12, avg));
        }
        // Sunken hull: verify the center column is actually submerged, then anchor midway between min and avg so the
        // hull rests naturally on sloped ocean floors without being rejected by a slope at one corner.
        int checkFloor = centerFloor > 8 ? centerFloor : avg;
        if (!OceanBlockPlacer.isWaterLoaded(world, cx, Math.min(seaLevel - 1, checkFloor + 1), cz)) {
            return -1;
        }
        int anchor = (min + avg) / 2;
        return Math.max(12, Math.min(seaLevel - 4, anchor));
    }

    private static int findSurfaceLoaded(World world, int x, int z, int seaLevel) {
        if (!OceanBlockPlacer.isChunkLoaded(world, x, z)) return -1;
        int top = Math.min(250, seaLevel + 24);
        for (int y = top; y > Math.max(4, seaLevel - 8); y--) {
            net.minecraft.block.Block b = OceanBlockPlacer.getBlockLoaded(world, x, y, z);
            if (b != null && b.isOpaqueCube()) return y;
        }
        return -1;
    }

    private static void handleMarker(World world, Random rand, int x, int y, int z, String marker, boolean underwater,
        int seaLevel) {
        if (!"map_chest".equals(marker) && !"treasure_chest".equals(marker)
            && !"supply_chest".equals(marker)
            && !"chest".equals(marker)) {
            return;
        }
        int cx = x;
        int cy = y;
        int cz = z;
        if (OceanBlockPlacer.getBlockLoaded(world, x, y - 1, z) == Blocks.chest) {
            cy = y - 1;
        } else if (OceanBlockPlacer.getBlockLoaded(world, x, y, z) != Blocks.chest) {
            world.setBlock(cx, cy, cz, Blocks.chest, 2, 2);
            if (underwater && cy < seaLevel) {
                FluidlogManager.setWaterloggedWorldgen(world, cx, cy, cz);
            }
        }
        TileEntity tile = world.getTileEntity(cx, cy, cz);
        if (tile instanceof TileEntityChest) {
            if ("supply_chest".equals(marker)) {
                OceanLoot.fillShipwreckSupply((TileEntityChest) tile, rand);
            } else if ("treasure_chest".equals(marker)) {
                OceanLoot.fillShipwreck((TileEntityChest) tile, rand, true);
            } else {
                OceanLoot.fillShipwreck((TileEntityChest) tile, rand, false);
            }
        }
    }
}
