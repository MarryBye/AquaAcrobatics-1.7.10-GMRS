package com.marrybye.aquaacrobatics.common.world;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenAbstractTree;

import com.marrybye.aquaacrobatics.common.block.BlockMangrovePropagule;
import com.marrybye.aquaacrobatics.common.block.ModBlocks;
import com.marrybye.aquaacrobatics.common.fluid.FluidlogManager;

/**
 * Minecraft 26.4 mangrove tree port ({@code mangrove.json}, {@code tall_mangrove.json},
 * {@code mangrove_vegetation.json}, {@code trees_mangrove.json}):
 *
 * <ul>
 * <li>25 placement attempts per chunk, in-square, with the 5-block surface water depth filter and OCEAN_FLOOR
 * origin;</li>
 * <li>85% tall (base height 4, random 1 + 9) and 15% short (base height 2, random 1 + 4);</li>
 * <li>root placer offset 3..7 (tall) / 1..3 (short) above the floor, with the 26.4 recursive arched root simulation
 * ({@code maxRootWidth=8}, {@code maxRootLength=15}, {@code randomSkewChance=0.2}); roots replace mud with muddy
 * mangrove roots and waterlog roots standing in water;</li>
 * <li>upwards branching trunk with a 50% branch chance per log, 1..6 (tall) / 1..4 (short) branch steps;</li>
 * <li>random spread foliage (radius 3, height 2, 70 leaf attempts per attachment);</li>
 * <li>hanging vines ({@code leave_vine}, probability 0.125, up to 4 extra blocks downward) and hanging propagules
 * ({@code attached_to_leaves}, probability 0.14, 2 empty blocks below, exclusion radius 1).</li>
 * </ul>
 *
 * <p>
 * World generation writes only into loaded chunks through {@link OceanBlockPlacer#setBlockFast}, so it never causes
 * chunk cascading. Player-grown propagules use normal {@code world.setBlock} updates so the client stays in sync.
 * </p>
 */
public class WorldGenMangroveTree extends WorldGenAbstractTree {

    private static final int[][] HORIZONTAL = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };
    private static final int TREE_ATTEMPTS = 25;
    private static final int MAX_WATER_DEPTH = 5;
    private static final int MAX_ROOT_LENGTH = 15;
    private static final int MAX_ROOT_WIDTH = 8;
    private static final float RANDOM_SKEW_CHANCE = 0.2F;
    private static final int FOLIAGE_RADIUS = 3;
    private static final int FOLIAGE_HEIGHT = 2;
    private static final int LEAF_PLACEMENT_ATTEMPTS = 70;

    public WorldGenMangroveTree(boolean notify) {
        super(notify);
    }

    @Override
    public boolean generate(World world, Random random, int x, int y, int z) {
        return generateTree(world, random, x, y, z);
    }

    /** Generates mangrove trees, hanging decorators, seagrass and lily pads inside one loaded chunk. */
    public static void generateChunk(World world, Random random, int chunkX, int chunkZ) {
        if (AquaBiomes.mangroveSwamp == null) return;
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        if (!OceanBlockPlacer.isChunkLoaded(world, baseX + 8, baseZ + 8)) return;

        // 26.4 trees_mangrove: count 25, in-square, surface water depth <= 5, OCEAN_FLOOR heightmap, and the
        // mangrove_checked would_survive(mangrove_propagule) predicate at the origin.
        for (int i = 0; i < TREE_ATTEMPTS; i++) {
            int x = baseX + random.nextInt(16);
            int z = baseZ + random.nextInt(16);
            if (!OceanBlockPlacer.isChunkLoaded(world, x, z)) continue;
            if (!AquaBiomes.isMangroveSwamp(world.getBiomeGenForCoords(x, z))) continue;

            int floorY = findOceanFloorY(world, x, z);
            if (floorY < 2) continue;
            int originY = floorY + 1;
            if (originY >= 254) continue;
            if (waterDepth(world, x, floorY, z) > MAX_WATER_DEPTH) continue;

            Block floorBlock = world.getBlock(x, floorY, z);
            if (!supportsMangrovePropagule(floorBlock)) continue;
            if (!isReplaceableForTree(world.getBlock(x, originY, z))) continue;

            growTreeAt(world, random, x, floorY, z, false);
        }

        generateLilyPads(world, random, chunkX, chunkZ);
        WorldGenSeagrass.generateSwamp(world, random, chunkX, chunkZ);
        // The tree, root, leaf and lily writes bypass Chunk.setBlock, so rebuild the height map and skylight once
        // per chunk instead of leaving rain/skylight 15 shining through the new canopy.
        OceanBlockPlacer.relightChunk(world, chunkX, chunkZ);
    }

    /** Player-triggered growth from a planted propagule; the propagule position is replaced by the tree. */
    public static boolean generateTree(World world, Random random, int x, int y, int z) {
        int floorY = y - 1;
        if (floorY < 1 || !world.blockExists(x, floorY, z)) return false;
        return growTreeAt(world, random, x, floorY, z, true);
    }

    private static boolean growTreeAt(World world, Random random, int x, int floorY, int z, boolean live) {
        if (ModBlocks.mangroveLog == null) return false;
        // 26.4 mangrove_vegetation: 85% tall mangrove, otherwise short mangrove.
        boolean tall = random.nextFloat() < 0.85F;
        // TrunkPlacer.getTreeHeight: baseHeight + nextInt(heightRandA + 1) + nextInt(heightRandB + 1).
        int treeHeight = tall ? 4 + random.nextInt(2) + random.nextInt(10) : 2 + random.nextInt(2) + random.nextInt(5);
        // RootPlacer trunk_offset_y: uniform 3..7 for tall, 1..3 for short.
        int trunkOffset = tall ? 3 + random.nextInt(5) : 1 + random.nextInt(3);
        int originY = floorY + 1;
        int trunkBaseY = originY + trunkOffset;
        if (trunkBaseY + treeHeight + 2 >= 254) return false;

        // MangroveRootPlacer verifies the full column from origin to the trunk origin before placing anything.
        for (int y = originY; y < trunkBaseY; y++) {
            if (!canPlaceRoot(world, x, y, z)) return false;
        }
        if (!OceanBlockPlacer.isChunkLoaded(world, x, z)) return false;

        // TreeFeature.getMaxFreeTreeHeight with two_layers_feature_size (lower_size = 0, upper_size = 2).
        int lowerRadiusLimit = tall ? 3 : 2;
        for (int dy = 0; dy <= treeHeight + 1; dy++) {
            int radius = dy < lowerRadiusLimit ? 0 : 2;
            int cy = trunkBaseY + dy;
            if (cy >= 254) return false;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    int tx = x + dx;
                    int tz = z + dz;
                    if (!OceanBlockPlacer.isChunkLoaded(world, tx, tz)) return false;
                    if (!isFreeForTrunk(world.getBlock(tx, cy, tz))) return false;
                }
            }
        }

        List<int[]> rootPositions = new ArrayList<int[]>();
        rootPositions.add(new int[] { x, trunkBaseY - 1, z });
        for (int dir = 0; dir < HORIZONTAL.length; dir++) {
            int dx = HORIZONTAL[dir][0];
            int dz = HORIZONTAL[dir][1];
            int sx = x + dx;
            int sz = z + dz;
            List<int[]> positionsInDirection = new ArrayList<int[]>();
            if (!simulateRoots(world, random, sx, trunkBaseY, sz, dx, dz, x, trunkBaseY, z, positionsInDirection, 0)) {
                return false;
            }
            rootPositions.addAll(positionsInDirection);
            rootPositions.add(new int[] { sx, trunkBaseY, sz });
        }

        // The 1.7.10 trunk needs the central column below the elevated trunk base; fill it with roots from the
        // ocean floor origin up to the trunk origin, matching the visible stilt-root cage of the modern tree.
        for (int y = originY; y < trunkBaseY; y++) {
            placeRoot(world, x, y, z, random, live);
        }
        for (int[] rootPos : rootPositions) {
            placeRoot(world, rootPos[0], rootPos[1], rootPos[2], random, live);
        }

        List<int[]> foliageAttachments = new ArrayList<int[]>();
        for (int dy = 0; dy < treeHeight; dy++) {
            int currentHeight = trunkBaseY + dy;
            boolean placed = placeWood(world, x, currentHeight, z, ModBlocks.mangroveLog, 0, live);
            if (placed && dy < treeHeight - 1 && random.nextFloat() < 0.5F) {
                int dir = random.nextInt(HORIZONTAL.length);
                int branchLen = random.nextInt(2);
                int branchLen2 = random.nextInt(2);
                int branchPos = Math.max(0, branchLen - branchLen2 - 1);
                int branchSteps = tall ? 1 + random.nextInt(6) : 1 + random.nextInt(4);
                placeBranch(
                    world,
                    x,
                    currentHeight,
                    z,
                    dir,
                    branchPos,
                    branchSteps,
                    treeHeight,
                    foliageAttachments,
                    live);
            }
            if (dy == treeHeight - 1) {
                foliageAttachments.add(new int[] { x, currentHeight + 1, z });
            }
        }

        // RandomSpreadFoliagePlacer with radius 3, foliageHeight 2 and 70 leaf attempts per attachment.
        Set<Long> leafPositions = new HashSet<Long>();
        for (int[] attachment : foliageAttachments) {
            int ox = attachment[0];
            int oy = attachment[1];
            int oz = attachment[2];
            for (int attempt = 0; attempt < LEAF_PLACEMENT_ATTEMPTS; attempt++) {
                int lx = ox + random.nextInt(FOLIAGE_RADIUS) - random.nextInt(FOLIAGE_RADIUS);
                int ly = oy + random.nextInt(FOLIAGE_HEIGHT) - random.nextInt(FOLIAGE_HEIGHT);
                int lz = oz + random.nextInt(FOLIAGE_RADIUS) - random.nextInt(FOLIAGE_RADIUS);
                if (ly <= 0 || ly >= 255) continue;
                if (!OceanBlockPlacer.isChunkLoaded(world, lx, lz)) continue;
                Block current = world.getBlock(lx, ly, lz);
                if (!isReplaceableForLeaves(current)) continue;
                if (!placeLeaf(world, lx, ly, lz, live)) continue;
                leafPositions.add(pack(lx, ly, lz));
            }
        }

        // 26.4 decorator order: leave_vine (probability 0.125), then attached_to_leaves (probability 0.14).
        placeHangingVines(world, random, leafPositions, live);
        placeHangingPropagules(world, random, leafPositions, live);
        return !leafPositions.isEmpty();
    }

    private static void placeBranch(World world, int trunkX, int currentHeight, int trunkZ, int dir, int branchPos,
        int branchSteps, int treeHeight, List<int[]> foliageAttachments, boolean live) {
        int dx = HORIZONTAL[dir][0];
        int dz = HORIZONTAL[dir][1];
        int heightAlongBranch = currentHeight + branchPos;
        int logX = trunkX;
        int logZ = trunkZ;
        int branchPlacementIndex = branchPos;
        int axisMeta = dx != 0 ? 4 : 8;

        while (branchPlacementIndex < treeHeight && branchSteps > 0) {
            if (branchPlacementIndex >= 1) {
                int placementHeight = currentHeight + branchPlacementIndex;
                logX += dx;
                logZ += dz;
                heightAlongBranch = placementHeight;
                if (placeWood(world, logX, placementHeight, logZ, ModBlocks.mangroveLog, axisMeta, live)) {
                    heightAlongBranch = placementHeight + 1;
                }
                foliageAttachments.add(new int[] { logX, placementHeight, logZ });
            }
            branchPlacementIndex++;
            branchSteps--;
        }

        if (heightAlongBranch - currentHeight > 1) {
            foliageAttachments.add(new int[] { logX, heightAlongBranch, logZ });
            foliageAttachments.add(new int[] { logX, heightAlongBranch - 2, logZ });
        }
    }

    private static boolean simulateRoots(World world, Random random, int x, int y, int z, int dx, int dz, int originX,
        int originY, int originZ, List<int[]> positions, int layer) {
        if (layer != MAX_ROOT_LENGTH && positions.size() <= MAX_ROOT_LENGTH) {
            int width = Math.abs(x - originX) + Math.abs(y - originY) + Math.abs(z - originZ);
            List<int[]> candidates = new ArrayList<int[]>(2);
            if (width > MAX_ROOT_WIDTH - 3 && width <= MAX_ROOT_WIDTH) {
                if (random.nextFloat() < RANDOM_SKEW_CHANCE) {
                    candidates.add(new int[] { x, y - 1, z });
                    candidates.add(new int[] { x + dx, y - 1, z + dz });
                } else {
                    candidates.add(new int[] { x, y - 1, z });
                }
            } else if (width > MAX_ROOT_WIDTH) {
                candidates.add(new int[] { x, y - 1, z });
            } else if (random.nextFloat() < RANDOM_SKEW_CHANCE) {
                candidates.add(new int[] { x, y - 1, z });
            } else if (random.nextBoolean()) {
                candidates.add(new int[] { x + dx, y, z + dz });
            } else {
                candidates.add(new int[] { x, y - 1, z });
            }

            for (int[] candidate : candidates) {
                if (canPlaceRoot(world, candidate[0], candidate[1], candidate[2])) {
                    positions.add(candidate);
                    if (!simulateRoots(
                        world,
                        random,
                        candidate[0],
                        candidate[1],
                        candidate[2],
                        dx,
                        dz,
                        originX,
                        originY,
                        originZ,
                        positions,
                        layer + 1)) {
                        return false;
                    }
                }
            }
            return true;
        }
        return false;
    }

    private static void placeHangingVines(World world, Random random, Set<Long> leafPositions, boolean live) {
        if (leafPositions.isEmpty()) return;
        List<Long> shuffled = new ArrayList<Long>(leafPositions);
        Collections.shuffle(shuffled, random);
        for (long key : shuffled) {
            int lx = x(key);
            int ly = y(key);
            int lz = z(key);
            for (int[] dir : HORIZONTAL) {
                if (random.nextFloat() >= 0.125F) continue;
                int vx = lx + dir[0];
                int vz = lz + dir[1];
                if (!OceanBlockPlacer.isChunkLoaded(world, vx, vz)) continue;
                if (!world.isAirBlock(vx, ly, vz)) continue;
                int meta = vineMetaFacingSupport(-dir[0], -dir[1]);
                if (meta == 0) continue;
                placeVineColumn(world, vx, ly, vz, meta, live);
            }
        }
    }

    private static void placeVineColumn(World world, int x, int y, int z, int meta, boolean live) {
        for (int dy = 0; dy <= 4; dy++) {
            int cy = y - dy;
            if (cy <= 0 || cy >= 255) break;
            if (!OceanBlockPlacer.isChunkLoaded(world, x, z)) break;
            if (!world.isAirBlock(x, cy, z)) break;
            placeBlock(world, x, cy, z, Blocks.vine, meta, live);
        }
    }

    private static int vineMetaFacingSupport(int supportDx, int supportDz) {
        // 1.7.10 BlockVine bits: 1 south (+Z), 2 west (-X), 4 north (-Z), 8 east (+X).
        if (supportDx == 0 && supportDz == 1) return 1;
        if (supportDx == -1 && supportDz == 0) return 2;
        if (supportDx == 0 && supportDz == -1) return 4;
        if (supportDx == 1 && supportDz == 0) return 8;
        return 0;
    }

    private static void placeHangingPropagules(World world, Random random, Set<Long> leafPositions, boolean live) {
        if (leafPositions.isEmpty()) return;
        List<Long> shuffled = new ArrayList<Long>(leafPositions);
        Collections.shuffle(shuffled, random);
        Set<Long> blacklist = new HashSet<Long>();
        for (long key : shuffled) {
            int lx = x(key);
            int ly = y(key);
            int lz = z(key);
            int py = ly - 1;
            if (py <= 1) continue;
            if (!OceanBlockPlacer.isChunkLoaded(world, lx, lz)) continue;
            if (random.nextFloat() >= 0.14F) continue;
            // required_empty_blocks = 2, direction down.
            if (!world.isAirBlock(lx, py, lz) || !world.isAirBlock(lx, py - 1, lz)) continue;
            long placementKey = pack(lx, py, lz);
            if (blacklist.contains(placementKey)) continue;
            // exclusion_radius_xz = 1, exclusion_radius_y = 0 around the placement position.
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    blacklist.add(pack(lx + dx, py, lz + dz));
                }
            }
            int age = random.nextInt(5);
            placeBlock(world, lx, py, lz, ModBlocks.mangrovePropagule, BlockMangrovePropagule.HANGING | age, live);
        }
    }

    private static void generateLilyPads(World world, Random random, int chunkX, int chunkZ) {
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        int seaLevel = OceanBlockPlacer.seaLevel(world);
        // 26.4 patch_waterlily: count 4, in_square, heightmap, biome, count 10 with trapezoid offset 7/3 and air
        // predicate. We sample the water surface at each offset target so pads always sit on source water.
        for (int anchor = 0; anchor < 4; anchor++) {
            int anchorX = baseX + random.nextInt(16);
            int anchorZ = baseZ + random.nextInt(16);
            for (int attempt = 0; attempt < 10; attempt++) {
                int x = anchorX + random.nextInt(8) - random.nextInt(8);
                int z = anchorZ + random.nextInt(8) - random.nextInt(8);
                if (!OceanBlockPlacer.isChunkLoaded(world, x, z)) continue;
                if (!AquaBiomes.isMangroveSwamp(world.getBiomeGenForCoords(x, z))) continue;
                for (int y = Math.min(250, seaLevel - 1); y >= 2; y--) {
                    Block block = OceanBlockPlacer.getBlockLoaded(world, x, y, z);
                    if (block == null || block == Blocks.air) continue;
                    if (block == Blocks.water && world.getBlockMetadata(x, y, z) == 0
                        && world.isAirBlock(x, y + 1, z)) {
                        OceanBlockPlacer.setBlockFast(world, x, y + 1, z, Blocks.waterlily, 0);
                    }
                    break;
                }
            }
        }
    }

    private static boolean placeLeaf(World world, int x, int y, int z, boolean live) {
        // 26.4 FoliagePlacer sets the leaves WATERLOGGED state from the fluid in the replaced cell, so leaves placed
        // into source water (or water plants) stay waterlogged. setBlockFast propagates the water cell through the
        // placement; do not clear it here.
        return placeBlock(world, x, y, z, ModBlocks.mangroveLeaves, 0, live);
    }

    private static boolean placeBlock(World world, int x, int y, int z, Block block, int meta, boolean live) {
        if (y <= 0 || y >= 255) return false;
        if (live) return world.setBlock(x, y, z, block, meta, 3);
        return OceanBlockPlacer.setBlockFast(world, x, y, z, block, meta);
    }

    private static boolean placeWood(World world, int x, int y, int z, Block block, int meta, boolean live) {
        if (!OceanBlockPlacer.isChunkLoaded(world, x, z)) return false;
        if (y <= 0 || y >= 255) return false;
        if (!isReplaceableForWood(world.getBlock(x, y, z))) return false;
        return placeBlock(world, x, y, z, block, meta, live);
    }

    private static void placeRoot(World world, int x, int y, int z, Random random, boolean live) {
        if (!OceanBlockPlacer.isChunkLoaded(world, x, z)) return;
        if (y <= 0 || y >= 255) return;
        if (!canPlaceRoot(world, x, y, z)) return;
        Block current = world.getBlock(x, y, z);
        if (current == ModBlocks.mud || current == ModBlocks.muddyMangroveRoots) {
            // MangroveRootPlacer.placeRoot: muddy_roots_in -> muddy_mangrove_roots.
            placeBlock(world, x, y, z, ModBlocks.muddyMangroveRoots, 0, live);
            return;
        }
        boolean wasWater = current == Blocks.water || current == Blocks.flowing_water;
        placeBlock(world, x, y, z, ModBlocks.mangroveRoots, 0, live);
        if (wasWater) {
            if (live) {
                FluidlogManager.setWaterLevel(world, x, y, z, 0);
            } else {
                FluidlogManager.setWaterloggedWorldgen(world, x, y, z);
            }
        }
    }

    private static boolean canPlaceRoot(World world, int x, int y, int z) {
        if (y <= 0 || y >= 255 || !OceanBlockPlacer.isChunkLoaded(world, x, z)) return false;
        Block block = world.getBlock(x, y, z);
        return isReplaceableForTree(block) || block == ModBlocks.mud
            || block == ModBlocks.muddyMangroveRoots
            || block == ModBlocks.mangroveRoots
            || block == ModBlocks.mangrovePropagule
            || block == Blocks.vine;
    }

    private static boolean isReplaceableForTree(Block block) {
        if (block == null) return false;
        if (block == Blocks.air || block == Blocks.water || block == Blocks.flowing_water) return true;
        if (block == ModBlocks.mangroveLeaves || block == Blocks.vine) return true;
        Material material = block.getMaterial();
        return material == Material.plants || material == Material.vine || material == Material.water;
    }

    private static boolean isReplaceableForLeaves(Block block) {
        return isReplaceableForTree(block) || block == ModBlocks.mangroveLeaves;
    }

    private static boolean isReplaceableForWood(Block block) {
        if (block == null) return false;
        if (isReplaceableForTree(block)) return true;
        return block == ModBlocks.mangroveLeaves || block == ModBlocks.seagrass
            || block == ModBlocks.kelp
            || block == Blocks.tallgrass
            || block == Blocks.vine;
    }

    private static boolean isFreeForTrunk(Block block) {
        if (isReplaceableForTree(block)) return true;
        return block == ModBlocks.mangroveLog || block == ModBlocks.strippedMangroveLog;
    }

    private static boolean supportsMangrovePropagule(Block block) {
        return block != null && (block == ModBlocks.mud || block == Blocks.clay || block.isOpaqueCube());
    }

    private static int findOceanFloorY(World world, int x, int z) {
        if (!OceanBlockPlacer.isChunkLoaded(world, x, z)) return -1;
        int seaLevel = OceanBlockPlacer.seaLevel(world);
        int top = Math.min(250, seaLevel + 24);
        for (int y = top; y > 1; y--) {
            Block block = world.getBlock(x, y, z);
            if (block == Blocks.air || block.getMaterial() == Material.water) continue;
            if (block == ModBlocks.mangroveLeaves || block == ModBlocks.mangroveLog
                || block == ModBlocks.strippedMangroveLog
                || block == ModBlocks.mangroveRoots
                || block == ModBlocks.muddyMangroveRoots
                || block == ModBlocks.mangrovePropagule
                || block == ModBlocks.seagrass
                || block == ModBlocks.kelp
                || block == Blocks.vine
                || block == Blocks.tallgrass) {
                continue;
            }
            return y;
        }
        return -1;
    }

    private static int waterDepth(World world, int x, int floorY, int z) {
        int depth = 0;
        for (int y = floorY + 1; y < 255; y++) {
            Block block = world.getBlock(x, y, z);
            if (block == Blocks.water || block == Blocks.flowing_water) {
                depth++;
            } else {
                break;
            }
        }
        return depth;
    }

    private static long pack(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
    }

    private static int x(long key) {
        int value = (int) ((key >>> 38) & 0x3FFFFFFL);
        return (value & 0x2000000) != 0 ? value | ~0x3FFFFFF : value;
    }

    private static int y(long key) {
        return (int) (key & 0xFFF);
    }

    private static int z(long key) {
        int value = (int) ((key >>> 12) & 0x3FFFFFFL);
        return (value & 0x2000000) != 0 ? value | ~0x3FFFFFF : value;
    }
}
