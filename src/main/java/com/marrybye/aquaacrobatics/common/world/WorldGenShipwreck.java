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
 * templates, spacing=24, separation=4, salt=165745295, and chunk-clipped non-cascading placement.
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
        int chunkMinX = chunkX * 16;
        int chunkMaxX = chunkMinX + 15;
        int chunkMinZ = chunkZ * 16;
        int chunkMaxZ = chunkMinZ + 15;

        for (int rx = regionX - 1; rx <= regionX + 1; rx++) {
            for (int rz = regionZ - 1; rz <= regionZ + 1; rz++) {
                long regionSeed = (long) rx * 341873128712L + (long) rz * 132897987541L + seed + SALT;
                Random shipRand = new Random(regionSeed);
                int range = SPACING - SEPARATION;
                int originChunkX = rx * SPACING + shipRand.nextInt(range);
                int originChunkZ = rz * SPACING + shipRand.nextInt(range);

                if (Math.abs(chunkX - originChunkX) > 2 || Math.abs(chunkZ - originChunkZ) > 2) continue;

                int originX = originChunkX * 16;
                int originZ = originChunkZ * 16;
                BiomeGenBase biome = wcm.getBiomeGenAt(originX + 8, originZ + 8);
                boolean isBeach = biome == BiomeGenBase.beach || biome == BiomeGenBase.coldBeach
                    || biome == BiomeGenBase.stoneBeach;
                boolean isOcean = AquaBiomes.isOcean(biome);
                if (!isOcean && !isBeach) continue;

                int rotation = shipRand.nextInt(4);
                String[] pool = isBeach ? BEACHED_TEMPLATES : OCEAN_TEMPLATES;
                String templateName = pool[shipRand.nextInt(pool.length)];
                ModernStructureTemplate template = ModernStructureTemplate.load(templateName);
                if (template == null) continue;
                int paletteIdx = template.paletteCount() > 1 ? shipRand.nextInt(template.paletteCount()) : 0;

                // Deterministic sea-floor elevation without loading neighbour chunks: sample local floor inside the
                // current chunk or default ocean floor height so multi-chunk slices always align seamlessly.
                int baseY = isBeach ? 62 : (AquaBiomes.isDeep(biome) ? 33 : 42);
                if (chunkX == originChunkX && chunkZ == originChunkZ) {
                    int sampled = OceanBlockPlacer.findFloorLoaded(world, originX + 8, originZ + 8);
                    if (sampled > 18 && sampled <= 63) {
                        // Keep multi-chunk slices aligned by anchoring only for small single-chunk ships or using the
                        // deterministic height for multi-chunk hulls.
                        if (template.rotatedSizeX(rotation) <= 15 && template.rotatedSizeZ(rotation) <= 15) {
                            baseY = sampled;
                        }
                    }
                }

                final boolean underwater = !isBeach;
                boolean placed = template.placeInChunk(
                    world,
                    new Random(regionSeed ^ 0x9E3779B97F4A7C15L),
                    originX,
                    baseY,
                    originZ,
                    rotation,
                    paletteIdx,
                    chunkMinX,
                    chunkMaxX,
                    chunkMinZ,
                    chunkMaxZ,
                    1.0F,
                    underwater,
                    (w, r, wx, wy, wz, marker, rot) -> handleMarker(w, r, wx, wy, wz, marker, underwater));
                if (placed) {
                    OceanBlockPlacer.relightChunk(world, chunkX, chunkZ);
                }
                return;
            }
        }
    }

    private static void handleMarker(World world, Random rand, int x, int y, int z, String marker, boolean underwater) {
        if (!"map_chest".equals(marker) && !"treasure_chest".equals(marker)
            && !"supply_chest".equals(marker)
            && !"chest".equals(marker)) {
            return;
        }
        // In 26.4 shipwreck templates, the marker structure_block sits directly on top of or at the chest position;
        // fill the chest at (x, y-1, z) if present, otherwise place a chest at (x, y, z).
        int cx = x;
        int cy = y;
        int cz = z;
        if (OceanBlockPlacer.getBlockLoaded(world, x, y - 1, z) == Blocks.chest) {
            cy = y - 1;
        } else if (OceanBlockPlacer.getBlockLoaded(world, x, y, z) != Blocks.chest) {
            world.setBlock(cx, cy, cz, Blocks.chest, 2, 2);
            if (underwater && cy < 63) {
                FluidlogManager.setWaterloggedWorldgen(world, cx, cy, cz);
            }
        }
        TileEntity tile = world.getTileEntity(cx, cy, cz);
        if (tile instanceof TileEntityChest) {
            if ("supply_chest".equals(marker)) {
                OceanLoot.fillRuinChest((TileEntityChest) tile, rand);
            } else {
                OceanLoot.fillShipwreck((TileEntityChest) tile, rand);
            }
        }
    }
}
