package com.marrybye.oceansandcaves.common.world.cave;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.block.cave.CaveBlocks;

/**
 * 26.4 {@code CrevasseFeature} as the ice caves use it: a winding crack with water at its bottom, hidden under brittle
 * ice. The hot caves have the same crack with lava under a brittle crust. The halves are six blocks long instead of
 * eight, which keeps it inside the loaded chunks.
 */
final class Crevasse {

    private static final int HALF_LENGTH = 6;
    private static final int MAX_WIDTH = 4;
    private static final int MIN_FOOTPRINT = 10;
    private static final int SEARCH_RANGE = 8;
    private static final float TWISTINESS = 4.0F;
    private static final float TAPERING = 0.6F;
    private static final float TURN_FACTOR = 0.05F;

    private static final class Column {

        final int x;
        final int y;
        final int z;
        final int depth;
        final Block surface;

        Column(int x, int y, int z, int depth, Block surface) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.depth = depth;
            this.surface = surface;
        }
    }

    private final World world;
    private final Random random;
    private final boolean hot;
    /** Sorted by X and then by Z, the order in which 26.4 digs. */
    private final Map<Long, Column> columns = new TreeMap<>();

    private Crevasse(World world, Random random, boolean hot) {
        this.world = world;
        this.random = random;
        this.hot = hot;
    }

    static void generate(World world, Random random, int x, int y, int z, boolean hot) {
        new Crevasse(world, random, hot).place(x, y, z);
    }

    private static long key(int x, int z) {
        return ((long) x << 32) + z;
    }

    private void place(int x, int y, int z) {
        int carveDepth = 6 + this.random.nextInt(5);
        if (y <= carveDepth) return;
        float yaw = this.random.nextFloat() * (float) Math.PI * 2.0F;
        int fillDepth = 4 + this.random.nextInt(3);
        for (int half = 0; half < 2; half++) addBranch(x, y, z, carveDepth, yaw + half * (float) Math.PI);
        keepConnected(x, z);
        if (this.columns.size() < MIN_FOOTPRINT) return;
        int lowest = 256;
        for (Column column : this.columns.values()) lowest = Math.min(lowest, column.y);
        int fillLevel = Math.min(y - fillDepth, lowest - 1);
        for (Column column : this.columns.values()) carve(column, fillLevel);
    }

    private boolean isCarvable(int x, int y, int z) {
        Block block = CaveTerrain.get(this.world, x, y, z);
        return !this.hot && (block == Blocks.packed_ice || block == CaveBlocks.calcite)
            || this.hot && (block == CaveBlocks.scorchedStone || block == CaveBlocks.redDripstoneBlock)
            || CaveTerrain.isBaseStone(this.world, x, y, z);
    }

    private int findSurface(int x, int y, int z) {
        int top = y + SEARCH_RANGE / 2;
        boolean airAbove = CaveTerrain.isAir(CaveTerrain.get(this.world, x, top + 1, z));
        for (int py = top; py >= Math.max(1, top - SEARCH_RANGE); py--) {
            if (airAbove && isCarvable(x, py, z)) return py;
            airAbove = CaveTerrain.isAir(CaveTerrain.get(this.world, x, py, z));
        }
        return -1;
    }

    private void addBranch(int x, int y, int z, int carveDepth, float yaw) {
        double cursorX = x;
        double cursorZ = z;
        int surfaceY = y;
        float acceleration = 0.0F;
        for (int step = 0; step < HALF_LENGTH; step++) {
            cursorX += Math.cos(yaw);
            cursorZ += Math.sin(yaw);
            float turn = (float) this.random.nextGaussian();
            acceleration = acceleration * 0.5F + turn * this.random.nextFloat() * TWISTINESS;
            yaw += acceleration * TURN_FACTOR;
            int blockX = MathHelper.floor_double(cursorX);
            int blockZ = MathHelper.floor_double(cursorZ);
            int surface = findSurface(blockX, surfaceY, blockZ);
            if (surface < 0) continue;
            float taper = 1.0F - (float) step / HALF_LENGTH * TAPERING;
            float radius = Math.max(MAX_WIDTH * 0.5F * taper, 0.5F);
            int maxDepth = Math.max((int) (carveDepth * taper), 1);
            int reach = MathHelper.ceiling_float_int(radius);
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    if (dx * dx + dz * dz <= radius * radius) addColumn(blockX + dx, surface, blockZ + dz, maxDepth);
                }
            }
            surfaceY = surface;
        }
    }

    private void addColumn(int x, int nearY, int z, int maxDepth) {
        if (this.columns.containsKey(key(x, z))) return;
        int y = findSurface(x, nearY, z);
        if (y < 0) return;
        // Walls can only be closed in loaded chunks.
        for (int side = 0; side < 4; side++) {
            if (CaveTerrain.get(this.world, x + dx(side), y, z + dz(side)) == null) return;
        }
        int depth = 1;
        while (depth < maxDepth && isCarvable(x, y - depth, z)) depth++;
        this.columns.put(key(x, z), new Column(x, y, z, depth - 1, CaveTerrain.get(this.world, x, y, z)));
    }

    private static int dx(int side) {
        return side == 0 ? 1 : side == 1 ? -1 : 0;
    }

    private static int dz(int side) {
        return side == 2 ? 1 : side == 3 ? -1 : 0;
    }

    private Column neighbour(Column column, int side) {
        return this.columns.get(key(column.x + dx(side), column.z + dz(side)));
    }

    private boolean isSteep(Column column) {
        for (int side = 0; side < 4; side++) {
            Column other = neighbour(column, side);
            if (other != null && Math.abs(column.y - other.y) > 1) return true;
        }
        return false;
    }

    private void keepConnected(int x, int z) {
        Column origin = this.columns.get(key(x, z));
        List<Column> connected = new ArrayList<>();
        Set<Column> seen = new HashSet<>();
        if (origin != null && !isSteep(origin)) {
            connected.add(origin);
            seen.add(origin);
        }
        for (int i = 0; i < connected.size(); i++) {
            for (int side = 0; side < 4; side++) {
                Column other = neighbour(connected.get(i), side);
                if (other != null && !isSteep(other) && seen.add(other)) connected.add(other);
            }
        }
        this.columns.clear();
        for (Column column : connected) this.columns.put(key(column.x, column.z), column);
    }

    private static boolean isBarrier(Block block) {
        return block == null || block.getMaterial()
            .blocksMovement();
    }

    private void carve(Column column, int fillLevel) {
        int bottom = column.y - column.depth;
        boolean carved = false;
        for (int y = column.y; y >= bottom; y--) {
            boolean fill = y <= fillLevel;
            if (!fill && touchesLiquid(column.x, y, column.z)) break;
            Block block = fill ? this.hot ? Blocks.lava : Blocks.water : Blocks.air;
            closeWalls(column, y, block);
            CaveTerrain.set(this.world, column.x, y, column.z, block, 0);
            if (fill && y == bottom) {
                Block below = CaveTerrain.get(this.world, column.x, y - 1, column.z);
                if (!isBarrier(below) && below != block) {
                    CaveTerrain.set(this.world, column.x, y - 1, column.z, column.surface, 0);
                }
            }
            carved = true;
        }
        if (carved) CaveTerrain.set(
            this.world,
            column.x,
            column.y,
            column.z,
            this.hot ? CaveBlocks.brittleCrust : CaveBlocks.brittleIce,
            0);
    }

    private boolean touchesLiquid(int x, int y, int z) {
        for (int side = 0; side < 4; side++) {
            Block block = CaveTerrain.get(this.world, x + dx(side), y, z + dz(side));
            if (CaveTerrain.isWater(block) || CaveTerrain.isLava(block)) return true;
        }
        return false;
    }

    private void closeWalls(Column column, int y, Block placed) {
        for (int side = 0; side < 4; side++) {
            int x = column.x + dx(side);
            int z = column.z + dz(side);
            Block block = CaveTerrain.get(this.world, x, y, z);
            if (isBarrier(block) || block == placed) continue;
            Column other = neighbour(column, side);
            if (other != null && y >= other.y - other.depth && y <= other.y) continue;
            CaveTerrain.set(this.world, x, y, z, column.surface, 0);
        }
    }
}
