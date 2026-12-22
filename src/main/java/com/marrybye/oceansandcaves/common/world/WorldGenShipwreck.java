package com.marrybye.oceansandcaves.common.world;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

import com.marrybye.oceansandcaves.common.fluid.FluidlogManager;

/**
 * Direct port of Minecraft 26.4 {@code ShipwreckPieces} using the official 20 shipwreck {@code .nbt} structure
 * templates, spacing=24, separation=4, salt=165745295.
 *
 * <p>
 * Every template is smaller than 32x32, so the hull is placed in one go inside the 2x2 chunks that are loaded while the
 * origin chunk is populated.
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

    public static void tryGenerate(World world, int chunkX, int chunkZ) {
        int regionX = Math.floorDiv(chunkX, SPACING);
        int regionZ = Math.floorDiv(chunkZ, SPACING);
        long regionSeed = (long) regionX * 341873128712L + (long) regionZ * 132897987541L + world.getSeed() + SALT;
        Random shipRand = new Random(regionSeed);
        int range = SPACING - SEPARATION;
        if (chunkX != regionX * SPACING + shipRand.nextInt(range)) return;
        if (chunkZ != regionZ * SPACING + shipRand.nextInt(range)) return;

        int windowX = chunkX * 16;
        int windowZ = chunkZ * 16;
        int rotation = shipRand.nextInt(4);
        BiomeGenBase biome = world.getBiomeGenForCoords(windowX + 16, windowZ + 16);
        boolean beached = AquaBiomes.isBeach(biome);
        if (!beached && !AquaBiomes.isOcean(biome)) return;

        String[] pool = beached ? BEACHED_TEMPLATES : OCEAN_TEMPLATES;
        ModernStructureTemplate template = ModernStructureTemplate.load(pool[shipRand.nextInt(pool.length)]);
        if (template == null) return;
        int palette = shipRand.nextInt(template.paletteCount());

        int sizeX = template.rotatedSizeX(rotation);
        int sizeZ = template.rotatedSizeZ(rotation);
        int startX = windowX + (32 - sizeX) / 2;
        int startZ = windowZ + (32 - sizeZ) / 2;
        int seaLevel = OceanBlockPlacer.seaLevel(world);
        int baseY = findBaseY(world, shipRand, startX, startZ, sizeX, sizeZ, template.sizeY, beached, seaLevel);
        if (baseY < 0) return;

        template.placeInChunk(
            world,
            new Random(regionSeed ^ 0x9E3779B97F4A7C15L),
            startX,
            baseY,
            startZ,
            rotation,
            palette,
            windowX,
            windowX + 31,
            windowZ,
            windowZ + 31,
            1.0F,
            !beached,
            (w, r, wx, wy, wz, marker,
                markerRot) -> handleMarker(w, r, wx, wy, wz, marker, !beached, seaLevel, markerRot));
    }

    /**
     * 26.4 {@code ShipwreckPieces.postProcess}: a sunken hull rests on the mean floor height of its footprint, a
     * beached one is half buried below the lowest point. Returns -1 when the real terrain does not suit the wreck:
     * biomes only say where water should be, not where it is.
     */
    private static int findBaseY(World world, Random random, int startX, int startZ, int sizeX, int sizeZ, int sizeY,
        boolean beached, int seaLevel) {
        int sum = 0;
        int min = Integer.MAX_VALUE;
        int max = 0;
        int flooded = 0;
        for (int x = startX; x < startX + sizeX; x++) {
            for (int z = startZ; z < startZ + sizeZ; z++) {
                int y = beached ? findSurface(world, x, z) : OceanBlockPlacer.findFloorLoaded(world, x, z);
                if (y < 0) return -1;
                sum += y + 1;
                min = Math.min(min, y + 1);
                max = Math.max(max, y + 1);
                if (OceanBlockPlacer.isWaterLoaded(world, x, y + 1, z)) flooded++;
            }
        }
        int area = sizeX * sizeZ;
        if (beached) {
            if (min < seaLevel - 6 || max > seaLevel + 12 || max - min > 10) return -1;
            return min - sizeY / 2 - random.nextInt(3);
        }
        int mean = sum / area;
        if (flooded < area * 9 / 10 || mean > seaLevel - 5) return -1;
        return Math.max(2, mean);
    }

    /** Highest solid ground, looking through trees and water. */
    private static int findSurface(World world, int x, int z) {
        for (int y = Math.min(250, world.getHeightValue(x, z)); y > 2; y--) {
            Block block = world.getBlock(x, y, z);
            if (block.isOpaqueCube() && !block.isLeaves(world, x, y, z) && !block.isWood(world, x, y, z)) return y;
        }
        return -1;
    }

    private static void handleMarker(World world, Random rand, int x, int y, int z, String marker, boolean underwater,
        int seaLevel, int rotation) {
        if (!"map_chest".equals(marker) && !"treasure_chest".equals(marker)
            && !"supply_chest".equals(marker)
            && !"chest".equals(marker)) {
            return;
        }
        int cy = y;
        if (OceanBlockPlacer.getBlockLoaded(world, x, y - 1, z) == Blocks.chest) {
            cy = y - 1;
        } else if (OceanBlockPlacer.getBlockLoaded(world, x, y, z) != Blocks.chest) {
            OceanBlockPlacer
                .setBlockFast(world, x, y, z, Blocks.chest, ModernStructureTemplate.chestMetaForRotation(rotation));
        }
        if (underwater && cy < seaLevel) {
            FluidlogManager.setWaterloggedWorldgen(world, x, cy, z);
        }
        TileEntity tile = world.getTileEntity(x, cy, z);
        if (tile instanceof TileEntityChest) {
            if ("supply_chest".equals(marker)) {
                OceanLoot.fillShipwreckSupply((TileEntityChest) tile, rand);
            } else if ("treasure_chest".equals(marker)) {
                OceanLoot.fillShipwreckTreasure((TileEntityChest) tile, rand);
            } else {
                OceanLoot.fillShipwreckMap((TileEntityChest) tile, rand);
            }
        }
    }
}
