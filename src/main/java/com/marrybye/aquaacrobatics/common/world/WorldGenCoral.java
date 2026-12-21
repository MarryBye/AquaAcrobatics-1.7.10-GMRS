package com.marrybye.aquaacrobatics.common.world;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.marrybye.aquaacrobatics.common.block.BlockCoralWallFan;
import com.marrybye.aquaacrobatics.common.block.ModBlocks;

/**
 * Direct port of Minecraft 26.4 {@code warm_ocean_vegetation} ({@code CoralTreeFeature}, {@code CoralClawFeature},
 * mushroom cuboid, and {@code coral/block_decoration}) plus {@code sea_pickle}.
 */
public final class WorldGenCoral {

    private static final int[] DX = { 0, 1, 0, -1 }; // N, E, S, W
    private static final int[] DZ = { -1, 0, 1, 0 };
    /** Direction each side wall fan faces outward from the coral block, matching {@link #DX}/{@link #DZ}. */
    private static final ForgeDirection[] FAN_FACING = { ForgeDirection.NORTH, ForgeDirection.EAST,
        ForgeDirection.SOUTH, ForgeDirection.WEST };

    private WorldGenCoral() {}

    public static void generate(World world, Random random, int chunkX, int chunkZ) {
        int baseX = chunkX * 16;
        int baseZ = chunkZ * 16;
        int seaLevel = OceanBlockPlacer.seaLevel(world);

        // 26.4 warm_ocean_vegetation: noise_based_count(noise_factor=400.0, ratio=20).
        double patchNoise = GenLayerAquaOceans.climateAt(world.getSeed() ^ 0x243F6A8885A308D3L, baseX, baseZ);
        int count = Math.max(4, Math.min(22, (int) Math.round(12.0D + patchNoise * 14.0D)));

        for (int i = 0; i < count; i++) {
            int x = baseX + random.nextInt(16);
            int z = baseZ + random.nextInt(16);
            if (!AquaBiomes.isOcean(world.getBiomeGenForCoords(x, z))) continue;
            int floor = OceanBlockPlacer.findFloorLoaded(world, x, z);
            if (floor < 10 || floor > seaLevel - 5) continue;
            int originY = floor + 1;
            if (!OceanBlockPlacer.isWaterLoaded(world, x, originY, z)) continue;

            int colour = random.nextInt(5);
            int shape = random.nextInt(3);
            if (shape == 0) {
                placeCoralTree(world, random, x, originY, z, colour, seaLevel);
            } else if (shape == 1) {
                placeCoralClaw(world, random, x, originY, z, colour, seaLevel);
            } else {
                placeCoralMushroom(world, random, x, originY, z, colour, seaLevel);
            }
        }

        // 26.4 sea_pickle: 1/16 rarity per chunk, 20 attempts in trapezoid [-7..7].
        if (random.nextInt(16) == 0) {
            int cx = baseX + random.nextInt(16);
            int cz = baseZ + random.nextInt(16);
            for (int i = 0; i < 20; i++) {
                int ox = random.nextInt(8) - random.nextInt(8);
                int oz = random.nextInt(8) - random.nextInt(8);
                int px = cx + ox;
                int pz = cz + oz;
                if (!OceanBlockPlacer.isChunkLoaded(world, px, pz)) continue;
                if (!AquaBiomes.isOcean(world.getBiomeGenForCoords(px, pz))) continue;
                int floor = OceanBlockPlacer.findFloorLoaded(world, px, pz);
                if (floor < 10 || floor > seaLevel - 3) continue;
                int py = floor + 1;
                if (OceanBlockPlacer.isWaterLoaded(world, px, py, pz)) {
                    Block below = OceanBlockPlacer.getBlockLoaded(world, px, floor, pz);
                    if (below != null && below.isOpaqueCube()) {
                        int meta = random.nextInt(4);
                        if (OceanBlockPlacer.setBlockFast(world, px, py, pz, ModBlocks.seaPickle, meta)) {
                            OceanBlockPlacer.propagateLocalBlockLight(world, px, py, pz, 6 + meta * 3);
                        }
                    }
                }
            }
        }
    }

    /** Exact port of Minecraft 26.4 {@code CoralTreeFeature.place}. */
    private static void placeCoralTree(World world, Random random, int ox, int oy, int oz, int colour, int seaLevel) {
        int y = oy;
        int trunkHeight = random.nextInt(3) + 1;
        for (int i = 0; i < trunkHeight; i++) {
            if (!placeCoralBlock(world, random, ox, y, oz, colour, seaLevel)) {
                return;
            }
            y++;
        }

        int trunkTopY = y;
        int nBranches = random.nextInt(3) + 2;
        int[] dirs = shuffledHorizontal(random);

        for (int b = 0; b < nBranches; b++) {
            int dir = dirs[b];
            int bx = ox + DX[dir];
            int by = trunkTopY;
            int bz = oz + DZ[dir];
            int branchHeight = random.nextInt(5) + 2;
            int segmentLength = 0;

            for (int j = 0; j < branchHeight && placeCoralBlock(world, random, bx, by, bz, colour, seaLevel); j++) {
                segmentLength++;
                by++;
                if (j == 0 || (segmentLength >= 2 && random.nextFloat() < 0.25F)) {
                    bx += DX[dir];
                    bz += DZ[dir];
                    segmentLength = 0;
                }
            }
        }
    }

    /** Exact port of Minecraft 26.4 {@code CoralClawFeature.place}. */
    private static void placeCoralClaw(World world, Random random, int ox, int oy, int oz, int colour, int seaLevel) {
        if (!placeCoralBlock(world, random, ox, oy, oz, colour, seaLevel)) {
            return;
        }
        int clawDir = random.nextInt(4);
        int nBranches = random.nextInt(2) + 2;
        int[] candidates = new int[] { clawDir, (clawDir + 1) & 3, (clawDir + 3) & 3 };
        shuffle(candidates, random);

        for (int b = 0; b < nBranches; b++) {
            int branchDir = candidates[b];
            int bx = ox + DX[branchDir];
            int by = oy;
            int bz = oz + DZ[branchDir];
            int sidewayLength = random.nextInt(2) + 1;
            int inwayLength;
            boolean segUp = false;
            int segDir;

            if (branchDir == clawDir) {
                segDir = clawDir;
                inwayLength = random.nextInt(3) + 2;
            } else {
                by++;
                if (random.nextBoolean()) {
                    segDir = branchDir;
                } else {
                    segDir = -1;
                    segUp = true;
                }
                inwayLength = random.nextInt(3) + 3;
            }

            for (int i = 0; i < sidewayLength && placeCoralBlock(world, random, bx, by, bz, colour, seaLevel); i++) {
                if (segUp) {
                    by++;
                } else {
                    bx += DX[segDir];
                    bz += DZ[segDir];
                }
            }

            // Step back one in segmentDirection, then move up.
            if (segUp) {
                by--;
            } else {
                bx -= DX[segDir];
                bz -= DZ[segDir];
            }
            by++;

            for (int i = 0; i < inwayLength; i++) {
                bx += DX[clawDir];
                bz += DZ[clawDir];
                if (!placeCoralBlock(world, random, bx, by, bz, colour, seaLevel)) {
                    break;
                }
                if (random.nextFloat() < 0.25F) {
                    by++;
                }
            }
        }
    }

    /** Exact port of Minecraft 26.4 mushroom cuboid in {@code warm_ocean_vegetation.json}. */
    private static void placeCoralMushroom(World world, Random random, int ox, int oy, int oz, int colour,
        int seaLevel) {
        int ySize = random.nextInt(3) + 4; // 4..6
        int xSize = random.nextInt(3) + 4; // 4..6
        int zSize = random.nextInt(3) + 4; // 4..6
        int startY = oy - (random.nextInt(3) + 1); // offset -1..-3
        int startX = ox - xSize / 2;
        int startZ = oz - zSize / 2;

        for (int dx = 0; dx < xSize; dx++) {
            for (int dy = 0; dy < ySize; dy++) {
                for (int dz = 0; dz < zSize; dz++) {
                    boolean onX = dx == 0 || dx == xSize - 1;
                    boolean onY = dy == 0 || dy == ySize - 1;
                    boolean onZ = dz == 0 || dz == zSize - 1;
                    // include_interior=false, include_edges=false: strictly single-face shell blocks only.
                    int faces = (onX ? 1 : 0) + (onY ? 1 : 0) + (onZ ? 1 : 0);
                    if (faces != 1) continue;
                    if (random.nextFloat() >= 0.9F) continue;
                    placeCoralBlock(world, random, startX + dx, startY + dy, startZ + dz, colour, seaLevel);
                }
            }
        }
    }

    /**
     * Exact port of Minecraft 26.4 {@code coral/*_block.json} + {@code coral/block_decoration.json}: requires the
     * target to be water/coral in an ocean biome with water above, places the coral block, then decorates top and
     * sides.
     */
    private static boolean placeCoralBlock(World world, Random random, int x, int y, int z, int colour, int seaLevel) {
        if (y <= 1 || y >= seaLevel - 2) return false;
        Block current = OceanBlockPlacer.getBlockLoaded(world, x, y, z);
        if (current == null) return false;
        if (!AquaBiomes.isOcean(world.getBiomeGenForCoords(x, z))) return false;
        boolean canReplace = OceanBlockPlacer.isWaterLoaded(world, x, y, z) || current == ModBlocks.coralPlant
            || current == ModBlocks.coralFan
            || current instanceof BlockCoralWallFan;
        if (!canReplace || !OceanBlockPlacer.isWaterLoaded(world, x, y + 1, z)) {
            return false;
        }

        OceanBlockPlacer.setBlockFast(world, x, y, z, ModBlocks.coralBlock, colour);
        OceanBlockPlacer.updateColumnHeightAndSkylight(world, x, y, z);

        // Top decoration: 20/80 coral, 3/80 sea pickle, 57/80 none.
        int topRoll = random.nextInt(80);
        if (topRoll < 20) {
            Block decor = random.nextBoolean() ? ModBlocks.coralPlant : ModBlocks.coralFan;
            OceanBlockPlacer.setBlockFast(world, x, y + 1, z, decor, random.nextInt(5));
        } else if (topRoll < 23) {
            int meta = random.nextInt(4);
            if (OceanBlockPlacer.setBlockFast(world, x, y + 1, z, ModBlocks.seaPickle, meta)) {
                OceanBlockPlacer.propagateLocalBlockLight(world, x, y + 1, z, 6 + meta * 3);
            }
        }

        // Side wall coral fans (20% chance per horizontal water neighbour).
        for (int dir = 0; dir < 4; dir++) {
            if (random.nextFloat() < 0.2F) {
                int sx = x + DX[dir];
                int sz = z + DZ[dir];
                if (OceanBlockPlacer.isWaterLoaded(world, sx, y, sz)
                    && AquaBiomes.isOcean(world.getBiomeGenForCoords(sx, sz))) {
                    OceanBlockPlacer
                        .setBlockFast(world, sx, y, sz, ModBlocks.coralWallFan(FAN_FACING[dir]), random.nextInt(5));
                }
            }
        }
        return true;
    }

    private static int[] shuffledHorizontal(Random random) {
        int[] dirs = new int[] { 0, 1, 2, 3 };
        shuffle(dirs, random);
        return dirs;
    }

    private static void shuffle(int[] arr, Random random) {
        for (int i = arr.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int tmp = arr[i];
            arr[i] = arr[j];
            arr[j] = tmp;
        }
    }
}
