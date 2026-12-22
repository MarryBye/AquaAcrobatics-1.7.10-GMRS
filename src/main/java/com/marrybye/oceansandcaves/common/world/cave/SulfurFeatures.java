package com.marrybye.oceansandcaves.common.world.cave;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockBush;
import net.minecraft.block.BlockLog;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.block.BlockBubbleColumn;
import com.marrybye.oceansandcaves.common.block.cave.CaveBlocks;
import com.marrybye.oceansandcaves.common.world.ModernStructureTemplate;

/** Pools of the sulfur caves and the springs above them, 26.4 {@code sulfur_pool} and {@code rooted_sulfur_spring}. */
final class SulfurFeatures {

    private static final int WIDTH = 16;
    private static final int DEPTH = 8;
    /** Layers of a pool that hold water, the ones above are air. */
    private static final int WATER_LAYERS = 4;

    private static final int LEVEL_DISTANCE = 8;
    private static final int FREE_SPACE = 5;
    private static final int MAX_LOGS = 600;
    private static final int LEAF_REACH = 4;

    private static final String[][] SPRINGS = {
        { "sulfur_spring_small_1", "sulfur_spring_small_2", "sulfur_spring_small_3", "sulfur_spring_small_4" },
        { "sulfur_spring_medium_1", "sulfur_spring_medium_2", "sulfur_spring_medium_3" },
        { "sulfur_spring_large_1", "sulfur_spring_large_2" }, { "sulfur_spring_extra_large_1" } };
    private static final int[] TUFF_COUNT = { 64, 80, 96, 128 };

    private SulfurFeatures() {}

    // --- pools -------------------------------------------------------------------------------------------------------

    /** @param magma block that turns the potent sulfur of the pool into a geyser, or null */
    static void pool(World world, Random random, int x, int y, int z, Block magma) {
        if (y <= 5) return;
        int originX = x - 8;
        int originY = y - 4;
        int originZ = z - 8;
        boolean[] grid = new boolean[WIDTH * WIDTH * DEPTH];
        int spots = 4 + random.nextInt(4);
        for (int i = 0; i < spots; i++) dig(grid, random);
        for (int i = 0; i < grid.length; i++) {
            if (!isBorder(grid, i)) continue;
            int layer = i % DEPTH;
            Block block = CaveTerrain
                .get(world, originX + i / DEPTH / WIDTH, originY + layer, originZ + i / DEPTH % WIDTH);
            if (block == null || block == CaveBlocks.sulfurSpike) return;
            boolean liquid = block.getMaterial()
                .isLiquid();
            if (layer >= WATER_LAYERS ? liquid : !CaveTerrain.isSolid(block) && block != Blocks.water) return;
        }
        for (int i = 0; i < grid.length; i++) {
            if (!grid[i]) continue;
            int px = originX + i / DEPTH / WIDTH;
            int py = originY + i % DEPTH;
            int pz = originZ + i / DEPTH % WIDTH;
            if (!isReplaceable(CaveTerrain.get(world, px, py, pz))) continue;
            CaveTerrain.set(world, px, py, pz, i % DEPTH < WATER_LAYERS ? Blocks.water : Blocks.air, 0);
        }
        for (int i = 0; i < grid.length; i++) {
            if (!isBorder(grid, i) || i % DEPTH >= WATER_LAYERS && random.nextInt(2) == 0) continue;
            int px = originX + i / DEPTH / WIDTH;
            int py = originY + i % DEPTH;
            int pz = originZ + i / DEPTH % WIDTH;
            Block block = CaveTerrain.get(world, px, py, pz);
            if (CaveTerrain.isSolid(block) && isReplaceable(block) && !isWood(block)) {
                CaveTerrain.set(world, px, py, pz, CaveBlocks.sulfur, 0);
            }
        }
        for (int py = y; py >= y - 4; py--) {
            if (!CaveTerrain.isSolid(CaveTerrain.get(world, x, py, z))
                || !CaveTerrain.isWater(CaveTerrain.get(world, x, py + 1, z))) continue;
            CaveTerrain.set(world, x, py, z, CaveBlocks.potentSulfur, 0);
            if (magma != null && isReplaceable(CaveTerrain.get(world, x, py - 1, z))) {
                CaveTerrain.set(world, x, py - 1, z, magma, 0);
            }
            return;
        }
    }

    private static void dig(boolean[] grid, Random random) {
        double sizeX = random.nextDouble() * 6.0D + 3.0D;
        double sizeY = random.nextDouble() * 4.0D + 2.0D;
        double sizeZ = random.nextDouble() * 6.0D + 3.0D;
        double centerX = random.nextDouble() * (16.0D - sizeX - 2.0D) + 1.0D + sizeX / 2.0D;
        double centerY = random.nextDouble() * (8.0D - sizeY - 4.0D) + 2.0D + sizeY / 2.0D;
        double centerZ = random.nextDouble() * (16.0D - sizeZ - 2.0D) + 1.0D + sizeZ / 2.0D;
        for (int x = 1; x < 15; x++) {
            for (int z = 1; z < 15; z++) {
                for (int y = 1; y < 7; y++) {
                    double dx = (x - centerX) / (sizeX / 2.0D);
                    double dy = (y - centerY) / (sizeY / 2.0D);
                    double dz = (z - centerZ) / (sizeZ / 2.0D);
                    if (dx * dx + dy * dy + dz * dz < 1.0D) grid[(x * WIDTH + z) * DEPTH + y] = true;
                }
            }
        }
    }

    /** Whether a cell that stays touches one that is dug out. */
    private static boolean isBorder(boolean[] grid, int index) {
        if (grid[index]) return false;
        int x = index / DEPTH / WIDTH;
        int z = index / DEPTH % WIDTH;
        int y = index % DEPTH;
        return x < 15 && grid[index + WIDTH * DEPTH] || x > 0 && grid[index - WIDTH * DEPTH]
            || z < 15 && grid[index + DEPTH]
            || z > 0 && grid[index - DEPTH]
            || y < 7 && grid[index + 1]
            || y > 0 && grid[index - 1];
    }

    /** {@code features_cannot_replace}. */
    private static boolean isReplaceable(Block block) {
        return block != null && block != Blocks.bedrock
            && block != Blocks.mob_spawner
            && block != Blocks.chest
            && block != Blocks.end_portal_frame;
    }

    private static boolean isWood(Block block) {
        Material material = block.getMaterial();
        return material == Material.wood || material == Material.leaves;
    }

    // --- springs -----------------------------------------------------------------------------------------------------

    /**
     * Places a spring on the open ground of a column.
     *
     * @param size  of the largest spring to try, smaller ones follow when it does not fit
     * @param slope how much the ground around may be higher or lower; 2 in 26.4
     */
    static boolean spring(World world, Random random, int x, int z, int size, int slope) {
        int y = CaveBiomes.ground(world, x, z);
        if (y < 5 || !hasSpace(world, x, y, z, slope)) return false;
        for (int i = size; i >= 0; i--) if (tryPlace(world, random, x, y, z, i)) return true;
        return false;
    }

    /** Leads sulfur from a spring down to its cave. */
    static void roots(World world, Random random, int x, int fromY, int toY, int z) {
        for (int y = fromY; y < toY; y++) addRoots(world, random, x, y, z);
    }

    private static boolean hasSpace(World world, int x, int y, int z, int slope) {
        for (int i = 1; i <= FREE_SPACE; i++) {
            if (!isAirOrTree(CaveTerrain.get(world, x, y + i, z))) return false;
        }
        for (int side = 0; side < 4; side++) {
            int px = x + (side == 0 ? LEVEL_DISTANCE : side == 1 ? -LEVEL_DISTANCE : 0);
            int pz = z + (side == 2 ? LEVEL_DISTANCE : side == 3 ? -LEVEL_DISTANCE : 0);
            Block below = CaveTerrain.get(world, px, y - slope, pz);
            if (below == null || CaveTerrain.isAir(below) || !isAirOrTree(CaveTerrain.get(world, px, y + slope, pz)))
                return false;
        }
        return true;
    }

    private static void addRoots(World world, Random random, int x, int y, int z) {
        for (int i = 0; i < 20; i++) {
            int px = x + random.nextInt(3) - random.nextInt(3);
            int pz = z + random.nextInt(3) - random.nextInt(3);
            if (CaveTerrain.isAzaleaRootReplaceable(world, px, y, pz)) {
                CaveTerrain.set(world, px, y, pz, CaveBlocks.sulfur, 0);
            }
        }
    }

    private static boolean tryPlace(World world, Random random, int x, int y, int z, int size) {
        ModernStructureTemplate template = ModernStructureTemplate
            .load("spring/" + SPRINGS[size][random.nextInt(SPRINGS[size].length)]);
        if (template == null) return false;
        int rotation = random.nextInt(4);
        int minX = x - template.rotatedSizeX(rotation) / 2;
        int minZ = z - template.rotatedSizeZ(rotation) / 2;
        int maxX = minX + template.rotatedSizeX(rotation) - 1;
        int maxZ = minZ + template.rotatedSizeZ(rotation) - 1;
        if (!isOpenGround(world, minX, maxX, y, minZ, maxZ)) return false;
        clearTrees(world, minX, maxX, y, minZ, maxZ);
        int reach = 7 + size;
        for (int i = 0; i < TUFF_COUNT[size]; i++) {
            int px = x + trapezoid(random, reach);
            int py = y + trapezoid(random, 3);
            int pz = z + trapezoid(random, reach);
            for (int step = 0; step <= 4; step++) {
                if (!isNaturalGround(CaveTerrain.get(world, px, py - step, pz))) continue;
                CaveTerrain.set(world, px, py - step, pz, CaveBlocks.tuff, 0);
                break;
            }
        }
        return template
            .placeInChunk(world, random, minX, y - 7, minZ, rotation, 0, minX, maxX, minZ, maxZ, 1.0F, false, null);
    }

    private static int trapezoid(Random random, int range) {
        return random.nextInt(range + 1) - random.nextInt(range + 1);
    }

    /** In 1.7.10 trees and villages are there before the springs: trees make room, everything built does not. */
    private static boolean isOpenGround(World world, int minX, int maxX, int y, int minZ, int maxZ) {
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                for (int py = y - 1; py <= y + 5; py++) {
                    Block block = CaveTerrain.get(world, x, py, z);
                    if (block == null) return false;
                    boolean plant = !block.getMaterial()
                        .blocksMovement()
                        && !block.getMaterial()
                            .isLiquid();
                    if (!plant && !isNaturalGround(block) && !isAirOrTree(block)) return false;
                }
            }
        }
        return true;
    }

    private static boolean isTree(Block block) {
        return block == Blocks.log || block == Blocks.log2
            || block instanceof BlockLog
            || block == Blocks.brown_mushroom_block
            || block == Blocks.red_mushroom_block;
    }

    private static boolean isAirOrTree(Block block) {
        return block != null && (CaveTerrain.isAir(block) || isTree(block)
            || block.getMaterial() == Material.leaves
            || block.getMaterial() == Material.vine
            || block == Blocks.snow_layer
            || block instanceof BlockBush);
    }

    /** Removes every tree that stands in the area, whole, with the leaves that only it held. */
    private static void clearTrees(World world, int minX, int maxX, int minY, int minZ, int maxZ) {
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        for (int x = minX - 1; x <= maxX + 1; x++) {
            for (int z = minZ - 1; z <= maxZ + 1; z++) {
                for (int y = minY - 1; y <= minY + 6; y++) queue.add(new int[] { x, y, z });
            }
        }
        List<int[]> logs = new ArrayList<>();
        int[] cell;
        while ((cell = queue.poll()) != null && logs.size() < MAX_LOGS) {
            Block block = CaveTerrain.get(world, cell[0], cell[1], cell[2]);
            if (block == null || !isTree(block)) continue;
            CaveTerrain.set(world, cell[0], cell[1], cell[2], Blocks.air, 0);
            logs.add(cell);
            for (int i = 0; i < 27; i++) {
                queue.add(new int[] { cell[0] + i % 3 - 1, cell[1] + i / 3 % 3 - 1, cell[2] + i / 9 - 1 });
            }
        }
        for (int[] log : logs) {
            for (int dx = -LEAF_REACH; dx <= LEAF_REACH; dx++) {
                for (int dy = -LEAF_REACH; dy <= LEAF_REACH; dy++) {
                    for (int dz = -LEAF_REACH; dz <= LEAF_REACH; dz++) {
                        int x = log[0] + dx;
                        int y = log[1] + dy;
                        int z = log[2] + dz;
                        Block block = CaveTerrain.get(world, x, y, z);
                        if (block == null || block.getMaterial() != Material.leaves || hasLog(world, x, y, z)) continue;
                        CaveTerrain.set(world, x, y, z, Blocks.air, 0);
                        for (int down = 1; down < 24; down++) {
                            Block hanging = CaveTerrain.get(world, x, y - down, z);
                            if (hanging == null || hanging.getMaterial() != Material.vine) break;
                            CaveTerrain.set(world, x, y - down, z, Blocks.air, 0);
                        }
                    }
                }
            }
        }
    }

    private static boolean hasLog(World world, int x, int y, int z) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                for (int dz = -3; dz <= 3; dz++) {
                    Block block = CaveTerrain.get(world, x + dx, y + dy, z + dz);
                    if (block != null && isTree(block)) return true;
                }
            }
        }
        return false;
    }

    static boolean isNaturalGround(Block block) {
        if (block == null || !block.isOpaqueCube()) return false;
        Material material = block.getMaterial();
        return material == Material.grass || material == Material.ground
            || material == Material.sand
            || material == Material.clay
            || block == Blocks.stone
            || block == Blocks.hardened_clay
            || block == Blocks.stained_hardened_clay
            || block == Blocks.sandstone
            || block == CaveBlocks.tuff;
    }

    static Block geyserMagma() {
        return BlockBubbleColumn.getPreferredMagmaBlock();
    }
}
