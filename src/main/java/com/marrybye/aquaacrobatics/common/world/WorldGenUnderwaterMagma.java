package com.marrybye.aquaacrobatics.common.world;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

import com.marrybye.aquaacrobatics.common.block.BlockBubbleColumn;
import com.marrybye.aquaacrobatics.common.block.ModBlocks;

/**
 * Direct port of Minecraft 26.4 {@code UnderwaterMagmaFeature} ({@code underwater_magma.json}:
 * {@code floor_search_range=5}, {@code placement_radius_around_floor=1},
 * {@code placement_probability_per_valid_position=0.5}).
 *
 * <p>
 * Places natural magma clusters embedded into underwater cave/ravine floors and deep ocean floor basins (only where all
 * 4 horizontal sides and the block below are solid opaque blocks, and water sits directly above), and immediately
 * populates the downward bubble column above each placed magma block. Works with Aqua Acrobatics' magma block or any
 * installed modded magma block (e.g. Et Futurum Requiem) when our magma block is disabled in config.
 */
public final class WorldGenUnderwaterMagma {

    private static final int FLOOR_SEARCH_RANGE = 5;
    private static final int PLACEMENT_RADIUS = 1;
    private static final float PLACEMENT_PROBABILITY = 0.5F;

    private WorldGenUnderwaterMagma() {}

    public static void generate(World world, Random random, int chunkX, int chunkZ, boolean deepOcean) {
        Block magma = BlockBubbleColumn.getPreferredMagmaBlock();
        if (magma == null) return;

        int baseX = chunkX * 16;
        int baseZ = chunkZ * 16;

        // 1. Exact 26.4 underwater_magma: probe underwater cavities/ravines below the ocean floor (count ~12 fast
        // samples per chunk; 26.4 uses 44..52 across full -64..256 height, scaled cleanly to 1.7.10's 0..62 water).
        for (int i = 0; i < 14; i++) {
            int x = baseX + random.nextInt(16);
            int z = baseZ + random.nextInt(16);
            int oceanFloor = OceanBlockPlacer.findFloorLoaded(world, x, z);
            if (oceanFloor < 12) continue;
            int y = 6 + random.nextInt(Math.max(1, oceanFloor - 7));
            if (!OceanBlockPlacer.isWaterLoaded(world, x, y, z)) continue;

            int cavityFloor = findFloorBelow(world, x, y, z);
            if (cavityFloor > 4) {
                placePatch(world, random, x, cavityFloor, z, magma);
            }
        }

        // 2. Deep ocean hydrothermal floor vents (sparse natural magma patches on deep ocean floors so downward bubble
        // columns are discoverable in open deep oceans too).
        if (deepOcean && random.nextInt(5) == 0) {
            int x = baseX + 2 + random.nextInt(12);
            int z = baseZ + 2 + random.nextInt(12);
            int floor = OceanBlockPlacer.findFloorLoaded(world, x, z);
            if (floor >= 14 && floor <= OceanBlockPlacer.seaLevel(world) - 21
                && OceanBlockPlacer.isWaterLoaded(world, x, floor + 1, z)) {
                placePatch(world, random, x, floor, z, magma);
            }
        }
    }

    private static int findFloorBelow(World world, int x, int startY, int z) {
        for (int dy = 1; dy <= FLOOR_SEARCH_RANGE; dy++) {
            int y = startY - dy;
            if (y <= 4) return -1;
            if (!OceanBlockPlacer.isWaterLoaded(world, x, y, z)) {
                return y;
            }
        }
        return -1;
    }

    private static boolean placePatch(World world, Random random, int cx, int cy, int cz, Block magma) {
        boolean placed = false;
        boolean bubblesEnabled = BlockBubbleColumn.isEnabled();
        for (int dx = -PLACEMENT_RADIUS; dx <= PLACEMENT_RADIUS; dx++) {
            for (int dy = -PLACEMENT_RADIUS; dy <= PLACEMENT_RADIUS; dy++) {
                for (int dz = -PLACEMENT_RADIUS; dz <= PLACEMENT_RADIUS; dz++) {
                    if (random.nextFloat() >= PLACEMENT_PROBABILITY) continue;
                    int px = cx + dx;
                    int py = cy + dy;
                    int pz = cz + dz;
                    if (!isValidPlacement(world, px, py, pz)) continue;
                    if (OceanBlockPlacer.setBlockFast(world, px, py, pz, magma, 0)) {
                        int lv = magma.getLightValue();
                        if (lv > 0) {
                            OceanBlockPlacer.propagateLocalBlockLight(world, px, py, pz, lv);
                        }
                        placed = true;
                        if (bubblesEnabled) {
                            populateDownwardColumn(world, px, py + 1, pz);
                        }
                    }
                }
            }
        }
        return placed;
    }

    /**
     * Exact 26.4 {@code UnderwaterMagmaFeature.isValidPlacement}: target must be a solid block (not water/air), with
     * water directly above, and solid full blocks below and on all 4 horizontal sides.
     */
    private static boolean isValidPlacement(World world, int x, int y, int z) {
        int seaLevel = OceanBlockPlacer.seaLevel(world);
        if (y <= 4 || y >= seaLevel - 5) return false;
        Block target = OceanBlockPlacer.getBlockLoaded(world, x, y, z);
        if (target == null || !target.isOpaqueCube() || target == Blocks.bedrock || target == Blocks.ice) {
            return false;
        }
        if (!OceanBlockPlacer.isWaterLoaded(world, x, y + 1, z)) return false;
        if (!isSolidFull(world, x, y - 1, z)) return false;
        if (!isSolidFull(world, x + 1, y, z)) return false;
        if (!isSolidFull(world, x - 1, y, z)) return false;
        if (!isSolidFull(world, x, y, z + 1)) return false;
        if (!isSolidFull(world, x, y, z - 1)) return false;
        return true;
    }

    private static boolean isSolidFull(World world, int x, int y, int z) {
        Block b = OceanBlockPlacer.getBlockLoaded(world, x, y, z);
        return b != null && b.isOpaqueCube();
    }

    private static void populateDownwardColumn(World world, int x, int startY, int z) {
        int seaLevel = OceanBlockPlacer.seaLevel(world);
        for (int y = startY; y <= seaLevel; y++) {
            if (!OceanBlockPlacer.isWaterLoaded(world, x, y, z)) break;
            OceanBlockPlacer.setBlockFast(world, x, y, z, ModBlocks.bubbleColumn, BlockBubbleColumn.DOWN);
        }
    }
}
