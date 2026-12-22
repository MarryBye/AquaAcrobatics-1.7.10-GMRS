package com.marrybye.oceansandcaves.common.world.cave;

import java.util.Random;

import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManager;

/**
 * The areas of the sulfur caves. The map is divided into large cells and some of them hold one field: a round area with
 * a ragged border, a few big chambers with tunnels between them, and exits above the chambers. Everything depends only
 * on the seed and the coordinates.
 */
final class SulfurFields {

    static final int CELL = 448;
    private static final double CHANCE = 0.75D;
    private static final int MIN_RADIUS = 76;
    private static final int MAX_RADIUS = 108;
    /** How much the border swings, as a part of the radius. */
    private static final double SWING = 0.2D;
    /** Room that keeps a field and the gap around it inside its cell. */
    private static final int ROOM = 160;
    private static final int OUTER_CHAMBERS = 5;

    private final long seed;
    private final CaveNoise border;
    private final CaveNoise shape;
    /** The last fields, a direct mapped cache. */
    private final long[] keys = new long[64];
    private final boolean[] known = new boolean[64];
    private final Field[] fields = new Field[64];

    SulfurFields(long seed) {
        this.seed = seed;
        this.border = new CaveNoise(seed, "sulfur_border", -6, 1.0D, 1, 1);
        this.shape = new CaveNoise(seed, "sulfur_chambers", -4, 1.0D, 1, 1);
    }

    static final class Field {

        final int x;
        final int z;
        final int radius;
        /** The first one lies in the middle. */
        final Chamber[] chambers = new Chamber[OUTER_CHAMBERS + 1];

        private Field(int x, int z, int radius) {
            this.x = x;
            this.z = z;
            this.radius = radius;
        }
    }

    static final class Chamber {

        final int x;
        final int y;
        final int z;
        final int width;
        final int height;
        /** Whether a lake or a patch on the sea floor belongs above it. */
        final boolean exit;
        final long seed;
        private int allowed;

        private Chamber(Random random, int x, int z, boolean middle) {
            this.x = x;
            this.z = z;
            this.y = CaveTerrain.between(random, 18, 22);
            this.width = CaveTerrain.between(random, middle ? 11 : 8, middle ? 14 : 12);
            this.height = CaveTerrain.between(random, 5, 8);
            this.exit = middle || random.nextInt(5) < 3;
            this.seed = random.nextLong();
        }

        /** Chambers do not reach below cold and hot land, where other caves begin. */
        boolean isAllowed(World world) {
            if (this.allowed == 0) {
                WorldChunkManager manager = world.getWorldChunkManager();
                boolean mild = true;
                int reach = CaveBiomes.CLIMATE_GAP + CaveBiomes.BANK + this.width;
                for (int dx = -reach; mild && dx <= reach; dx += reach / 6) {
                    for (int dz = -reach; mild && dz <= reach; dz += reach / 6) {
                        BiomeGenBase biome = manager.getBiomeGenAt(this.x + dx, this.z + dz);
                        mild = !CaveBiomes.isCold(biome) && !CaveBiomes.isHot(biome);
                    }
                }
                this.allowed = mild ? 1 : -1;
            }
            return this.allowed > 0;
        }
    }

    /** The only field that can reach a column, or null. */
    synchronized Field at(int x, int z) {
        int cellX = Math.floorDiv(x, CELL);
        int cellZ = Math.floorDiv(z, CELL);
        long key = (long) cellX << 32 ^ cellZ & 0xFFFFFFFFL;
        int slot = (cellX & 7) << 3 | cellZ & 7;
        if (!this.known[slot] || this.keys[slot] != key) {
            this.fields[slot] = create(cellX, cellZ);
            this.keys[slot] = key;
            this.known[slot] = true;
        }
        return this.fields[slot];
    }

    private Field create(int cellX, int cellZ) {
        Random random = new Random(this.seed ^ cellX * 341873128712L ^ cellZ * 132897987541L ^ 0x5F356495L);
        random.nextInt();
        if (random.nextDouble() >= CHANCE) return null;
        int x = cellX * CELL + CaveTerrain.between(random, ROOM, CELL - ROOM);
        int z = cellZ * CELL + CaveTerrain.between(random, ROOM, CELL - ROOM);
        Field field = new Field(x, z, CaveTerrain.between(random, MIN_RADIUS, MAX_RADIUS));
        field.chambers[0] = new Chamber(random, x, z, true);
        double turn = random.nextDouble() * Math.PI * 2.0D;
        for (int i = 0; i < OUTER_CHAMBERS; i++) {
            double angle = turn + (i + random.nextDouble() * 0.5D) * Math.PI * 2.0D / OUTER_CHAMBERS;
            double distance = field.radius * (0.45D + random.nextDouble() * 0.2D);
            field.chambers[i + 1] = new Chamber(
                random,
                x + (int) (Math.cos(angle) * distance),
                z + (int) (Math.sin(angle) * distance),
                false);
        }
        return field;
    }

    /** Blocks from a column to the border of its field: positive inside, negative outside. */
    double depth(int x, int z) {
        Field field = at(x, z);
        if (field == null) return -CELL;
        double dx = x - field.x;
        double dz = z - field.z;
        double distance = Math.sqrt(dx * dx + dz * dz);
        double most = field.radius * (1.0D + SWING) - distance;
        if (most < -40.0D) return most;
        return field.radius * (1.0D + SWING * CaveDensity.clamp(this.border.get(x, 0.0D, z), -1.0D, 1.0D)) - distance;
    }

    /** Whether a block belongs to the open space of a chamber or of a tunnel that leads to the middle. */
    boolean isHollow(World world, Field field, int x, int y, int z) {
        double wobble = this.shape.get(x, y * 1.5D, z);
        Chamber middle = field.chambers[0];
        for (Chamber chamber : field.chambers) {
            if (!chamber.isAllowed(world)) continue;
            double dx = (x - chamber.x) / (double) chamber.width;
            double dy = (y - chamber.y) / (double) chamber.height;
            double dz = (z - chamber.z) / (double) chamber.width;
            if (dx * dx + dy * dy + dz * dz + wobble * 0.45D < 1.0D) return true;
            if (chamber != middle && middle.isAllowed(world) && isTunnel(middle, chamber, x, y, z, wobble)) return true;
        }
        return false;
    }

    private boolean isTunnel(Chamber from, Chamber to, int x, int y, int z, double wobble) {
        double lengthX = to.x - from.x;
        double lengthZ = to.z - from.z;
        double part = CaveDensity.clamp(
            ((x - from.x) * lengthX + (z - from.z) * lengthZ) / (lengthX * lengthX + lengthZ * lengthZ),
            0.0D,
            1.0D);
        double dx = x - from.x - part * lengthX;
        double dz = z - from.z - part * lengthZ;
        if (dx * dx + dz * dz > 196.0D) return false;
        // The tunnel winds around the straight line, but meets both chambers.
        double bend = Math.sin(part * Math.PI) * 9.0D;
        dx += this.border.get(x * 2.0D, 64.0D, z * 2.0D) * bend;
        dz += this.border.get(x * 2.0D, 192.0D, z * 2.0D) * bend;
        double dy = y - from.y - part * (to.y - from.y);
        double size = 3.6D + wobble * 1.5D;
        return dx * dx + dy * dy + dz * dz < size * size;
    }
}
