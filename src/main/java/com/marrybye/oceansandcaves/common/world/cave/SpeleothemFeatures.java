package com.marrybye.oceansandcaves.common.world.cave;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.block.cave.BlockSpeleothem;
import com.marrybye.oceansandcaves.common.block.cave.CaveBlocks;

/**
 * 26.4 {@code SpeleothemClusterFeature}, {@code LargeSpeleothemFeature} and {@code SpeleothemFeature} for dripstone,
 * for icicles and for the red dripstone of the hot caves.
 */
final class SpeleothemFeatures {

    /** Features start in the middle of the four loaded chunks, so eight blocks on each side are safe. */
    private static final int MAX_REACH = 8;

    /** What the kinds differ in. */
    enum Kind {

        DRIPSTONE,
        ICE,
        HOT,
        SULFUR;

        Block base() {
            return this == DRIPSTONE ? CaveBlocks.dripstoneBlock
                : this == HOT ? CaveBlocks.redDripstoneBlock : this == SULFUR ? CaveBlocks.sulfur : Blocks.packed_ice;
        }

        Block pointed() {
            return this == DRIPSTONE ? CaveBlocks.pointedDripstone
                : this == HOT ? CaveBlocks.pointedRedDripstone
                    : this == SULFUR ? CaveBlocks.sulfurSpike : CaveBlocks.icicle;
        }

        /** {@code dripstone_replaceable_blocks} and {@code large_icicle_replaceable}. */
        boolean isReplaceable(World world, int x, int y, int z) {
            if (this == ICE) {
                Block block = CaveTerrain.get(world, x, y, z);
                if (block == CaveBlocks.calcite || block == Blocks.packed_ice) return true;
            }
            if (this == SULFUR) {
                Block block = CaveTerrain.get(world, x, y, z);
                return block == CaveBlocks.sulfur || block == CaveBlocks.cinnabar;
            }
            if (this == HOT && CaveTerrain.get(world, x, y, z) == CaveBlocks.scorchedStone) return true;
            return CaveTerrain.isBaseStone(world, x, y, z);
        }

        boolean isBase(World world, int x, int y, int z) {
            return CaveTerrain.get(world, x, y, z) == base() || isReplaceable(world, x, y, z);
        }
    }

    private SpeleothemFeatures() {}

    private static boolean placeBase(World world, int x, int y, int z, Kind kind) {
        return kind.isReplaceable(world, x, y, z) && CaveTerrain.set(world, x, y, z, kind.base(), 0);
    }

    /** Builds a stalactite or stalagmite of the given length away from its base. */
    static void grow(World world, int x, int y, int z, boolean up, int length, boolean merged, Kind kind) {
        int step = up ? 1 : -1;
        if (length <= 0 || !kind.isBase(world, x, y - step, z)) return;
        for (int left = length; left > 0; left--) {
            int thickness = left == 2 ? BlockSpeleothem.FRUSTUM
                : left == 1 ? merged ? BlockSpeleothem.TIP_MERGE : BlockSpeleothem.TIP
                    : left == length ? BlockSpeleothem.BASE : BlockSpeleothem.MIDDLE;
            CaveTerrain.set(world, x, y, z, kind.pointed(), thickness | (up ? BlockSpeleothem.UP : 0));
            y += step;
        }
    }

    // --- single ones -------------------------------------------------------------------------------------------------

    static void single(World world, Random random, int x, int y, int z, Kind kind) {
        boolean above = kind.isBase(world, x, y + 1, z);
        boolean below = kind.isBase(world, x, y - 1, z);
        if (!above && !below) return;
        boolean up = above && below ? random.nextBoolean() : below;
        int root = up ? y - 1 : y + 1;
        placeBase(world, x, root, z, kind);
        for (int side = 2; side < 6; side++) {
            if (random.nextFloat() > 0.7F) continue;
            int[] spot = { x, root, z };
            move(spot, side);
            placeBase(world, spot[0], spot[1], spot[2], kind);
            for (int i = 0; i < 2 && random.nextFloat() <= 0.5F; i++) {
                move(spot, random.nextInt(6));
                placeBase(world, spot[0], spot[1], spot[2], kind);
            }
        }
        boolean tall = random.nextFloat() < 0.2F
            && CaveTerrain.isAirOrWater(CaveTerrain.get(world, x, up ? y + 1 : y - 1, z));
        grow(world, x, y, z, up, tall ? 2 : 1, false, kind);
    }

    private static void move(int[] spot, int side) {
        spot[0] += side == 4 ? -1 : side == 5 ? 1 : 0;
        spot[1] += side == 0 ? -1 : side == 1 ? 1 : 0;
        spot[2] += side == 2 ? -1 : side == 3 ? 1 : 0;
    }

    // --- clusters ----------------------------------------------------------------------------------------------------

    static void cluster(World world, Random random, int x, int y, int z, Kind kind) {
        boolean ice = kind == Kind.ICE;
        if (!CaveTerrain.isAirOrWater(CaveTerrain.get(world, x, y, z))) return;
        int height = ice ? CaveTerrain.between(random, 3, 5)
            : kind == Kind.SULFUR ? CaveTerrain.between(random, 1, 4) : CaveTerrain.between(random, 3, 6);
        float wetness = kind != Kind.DRIPSTONE ? 0.0F : clampedNormal(random, 0.1F, 0.3F, 0.1F, 0.9F);
        float density = CaveTerrain.between(random, 0.3F, 0.7F);
        int radiusX = ice ? 6 : CaveTerrain.between(random, 2, 8);
        int radiusZ = ice ? 6 : CaveTerrain.between(random, 2, 8);
        for (int dx = -radiusX; dx <= radiusX; dx++) {
            for (int dz = -radiusZ; dz <= radiusZ; dz++) {
                int edge = Math.min(radiusX - Math.abs(dx), radiusZ - Math.abs(dz));
                float chance = 0.1F + 0.9F * Math.min(edge, 3) / 3.0F;
                float mean = Math.max(0.0F, 1.0F - (Math.abs(dx) + Math.abs(dz)) / 8.0F) / 2.0F;
                column(world, random, x + dx, y, z + dz, wetness, chance, height, density, mean, kind);
            }
        }
    }

    private static boolean isInside(Block block, Kind kind) {
        return kind == Kind.ICE ? CaveTerrain.isAir(block) : CaveTerrain.isAirOrWater(block);
    }

    /** @return Y of the first block that is neither air nor water, or -1 */
    private static int findEdge(World world, int x, int y, int z, int step, int range, Kind kind) {
        for (int i = 1; i <= range; i++) {
            Block block = CaveTerrain.get(world, x, y + i * step, z);
            if (isInside(block, kind)) continue;
            return block == null || CaveTerrain.isAirOrWater(block) ? -1 : y + i * step;
        }
        return -1;
    }

    private static void column(World world, Random random, int x, int y, int z, float wetness, float chance, int height,
        float density, float mean, Kind kind) {
        if (!isInside(CaveTerrain.get(world, x, y, z), kind)) return;
        int range = kind == Kind.ICE ? 32 : 12;
        int ceiling = findEdge(world, x, y, z, 1, range, kind);
        int scannedFloor = findEdge(world, x, y, z, -1, range, kind);
        int floor = kind == Kind.ICE ? -1 : scannedFloor;
        if (ceiling < 0 && floor < 0) return;

        if (random.nextFloat() < wetness && floor > 0 && canHoldPool(world, x, floor, z, kind)) {
            CaveTerrain.set(world, x, floor, z, Blocks.water, 0);
            floor--;
        }

        int down = 0;
        if (ceiling > 0 && random.nextFloat() < chance && !CaveTerrain.isLava(CaveTerrain.get(world, x, ceiling, z))) {
            int thickness = kind == Kind.ICE ? CaveTerrain.between(random, 2, 3) : CaveTerrain.between(random, 2, 4);
            // The icicle cluster has no blocks to replace, it only hangs from packed ice.
            if (kind != Kind.ICE) placeLayers(world, x, ceiling, z, 1, thickness, kind);
            int max = height;
            if (kind == Kind.ICE) {
                if (scannedFloor > 0) max = Math.min(height, ceiling - scannedFloor - 1);
            } else if (floor > 0) max = Math.min(height, ceiling - floor);
            down = length(random, density, mean, max);
        }
        int up = 0;
        if (floor > 0 && random.nextFloat() < chance && !CaveTerrain.isLava(CaveTerrain.get(world, x, floor, z))) {
            placeLayers(world, x, floor, z, -1, CaveTerrain.between(random, 2, 4), kind);
            up = ceiling > 0 ? Math.max(0, down + CaveTerrain.between(random, -1, 1))
                : length(random, density, mean, height);
        }
        if (ceiling > 0 && floor > 0 && ceiling - down <= floor + up) {
            int lowest = Math.max(ceiling - down, floor + 1);
            int highest = Math.min(floor + up, ceiling - 1);
            int bottom = CaveTerrain.between(random, Math.min(lowest, highest + 1), highest + 1);
            down = ceiling - bottom;
            up = bottom - 1 - floor;
        }
        down = freeLength(world, x, ceiling - 1, z, -1, down, kind);
        up = freeLength(world, x, floor + 1, z, 1, up, kind);
        boolean merged = random.nextBoolean() && down > 0 && up > 0 && down + up == ceiling - floor - 1;
        if (kind == Kind.ICE && down > 0 && CaveTerrain.get(world, x, ceiling, z) != Blocks.packed_ice) return;
        if (ceiling > 0) grow(world, x, ceiling - 1, z, false, down, merged, kind);
        if (floor > 0) grow(world, x, floor + 1, z, true, up, merged, kind);
    }

    private static int freeLength(World world, int x, int y, int z, int step, int wanted, Kind kind) {
        for (int i = 0; i < wanted; i++) {
            if (!isInside(CaveTerrain.get(world, x, y + i * step, z), kind)) return i;
        }
        return wanted;
    }

    private static void placeLayers(World world, int x, int y, int z, int step, int count, Kind kind) {
        for (int i = 0; i < count; i++) {
            if (!placeBase(world, x, y + i * step, z, kind)) return;
        }
    }

    private static int length(Random random, float density, float mean, int max) {
        if (random.nextFloat() > density) return 0;
        return (int) clampedNormal(random, mean * max, 3.0F, 0.0F, max);
    }

    private static float clampedNormal(Random random, float mean, float deviation, float min, float max) {
        return MathHelper.clamp_float((float) (mean + random.nextGaussian() * deviation), min, max);
    }

    private static boolean canHoldPool(World world, int x, int y, int z, Kind kind) {
        Block block = CaveTerrain.get(world, x, y, z);
        if (CaveTerrain.isWater(block) || block == kind.base() || block == kind.pointed()) return false;
        return !CaveTerrain.isWater(CaveTerrain.get(world, x, y + 1, z)) && canBorderWater(world, x + 1, y, z)
            && canBorderWater(world, x - 1, y, z)
            && canBorderWater(world, x, y, z + 1)
            && canBorderWater(world, x, y, z - 1)
            && canBorderWater(world, x, y - 1, z);
    }

    private static boolean canBorderWater(World world, int x, int y, int z) {
        return CaveTerrain.isWater(CaveTerrain.get(world, x, y, z)) || CaveTerrain.isBaseStone(world, x, y, z);
    }

    // --- large columns -----------------------------------------------------------------------------------------------

    /**
     * 26.4 lets the columns grow up to 16 blocks wide. Caves of 1.7.10 are lower, and only eight blocks around the
     * start are loaded for sure, so eight is the limit here.
     */
    static void large(World world, Random random, int x, int y, int z, Kind kind) {
        if (!CaveTerrain.isAirOrWater(CaveTerrain.get(world, x, y, z))) return;
        int ceiling = findLargeEdge(world, x, y, z, 1, kind);
        int floor = findLargeEdge(world, x, y, z, -1, kind);
        int height = ceiling - floor - 1;
        if (ceiling < 0 || floor < 0 || height < 4) return;
        int maxRadius = MathHelper.clamp_int((int) (height * 0.33F), 3, MAX_REACH);
        int radius = CaveTerrain.between(random, 3, maxRadius);
        Column down = new Column(x, ceiling - 1, z, false, radius, random, 0.3F, 0.9F, kind);
        Column up = new Column(x, floor + 1, z, true, radius, random, 0.4F, 1.0F, kind);
        Wind wind = down.isWindy() && up.isWindy() ? new Wind(y, random, MAX_REACH - radius) : new Wind(y);
        boolean hangs = down.embed(world, wind);
        boolean stands = up.embed(world, wind);
        if (hangs) down.place(world, random, wind);
        if (stands) up.place(world, random, wind);
    }

    private static int findLargeEdge(World world, int x, int y, int z, int step, Kind kind) {
        for (int i = 1; i <= 30; i++) {
            Block block = CaveTerrain.get(world, x, y + i * step, z);
            if (CaveTerrain.isAirOrWater(block)) continue;
            return kind.isBase(world, x, y + i * step, z) || CaveTerrain.isLava(block) ? y + i * step : -1;
        }
        return -1;
    }

    private static final class Wind {

        private final int originY;
        private final double speedX;
        private final double speedZ;
        private final int max;

        Wind(int originY) {
            this.originY = originY;
            this.speedX = 0.0D;
            this.speedZ = 0.0D;
            this.max = 0;
        }

        Wind(int originY, Random random, int max) {
            this.originY = originY;
            this.max = max;
            float speed = random.nextFloat() * 0.3F;
            double direction = random.nextFloat() * Math.PI;
            this.speedX = Math.cos(direction) * speed;
            this.speedZ = Math.sin(direction) * speed;
        }

        int x(int x, int y) {
            return x + MathHelper.clamp_int(MathHelper.floor_double(speedX * (originY - y)), -max, max);
        }

        int z(int z, int y) {
            return z + MathHelper.clamp_int(MathHelper.floor_double(speedZ * (originY - y)), -max, max);
        }
    }

    private static final class Column {

        private final int x;
        private int y;
        private final int z;
        private final boolean up;
        private int radius;
        private final double bluntness;
        private final double scale;
        private final Kind kind;

        Column(int x, int y, int z, boolean up, int radius, Random random, float minBluntness, float maxBluntness,
            Kind kind) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.up = up;
            this.radius = radius;
            this.bluntness = CaveTerrain.between(random, minBluntness, maxBluntness);
            this.scale = CaveTerrain.between(random, 0.4F, 2.0F);
            this.kind = kind;
        }

        boolean isWindy() {
            return radius >= 4 && bluntness >= 0.6D;
        }

        private int height(double distance) {
            double r = Math.max(distance, bluntness) / radius * 0.384D;
            double height = scale * (0.75D * Math.pow(r, 4.0D / 3.0D) - Math.pow(r, 2.0D / 3.0D) - Math.log(r) / 3.0D);
            return (int) (Math.max(height, 0.0D) / 0.384D * radius);
        }

        /** Moves the base into the rock, or makes the column thinner until it fits. */
        boolean embed(World world, Wind wind) {
            int start = y;
            while (radius > 1) {
                int tries = Math.min(10, height(0.0D));
                for (int i = 0; i < tries; i++) {
                    y = up ? start - i : start + i;
                    if (CaveTerrain.isLava(CaveTerrain.get(world, x, y, z))) return false;
                    if (isEmbedded(world, wind.x(x, y), y, wind.z(z, y))) return true;
                }
                radius /= 2;
            }
            return false;
        }

        private static boolean isOpen(World world, int x, int y, int z) {
            Block block = CaveTerrain.get(world, x, y, z);
            return block == null || CaveTerrain.isAirOrWater(block) || CaveTerrain.isLava(block);
        }

        private boolean isEmbedded(World world, int cx, int cy, int cz) {
            if (isOpen(world, cx, cy, cz)) return false;
            for (float angle = 0.0F; angle < Math.PI * 2.0D; angle += 6.0F / radius) {
                if (isOpen(world, cx + (int) (Math.cos(angle) * radius), cy, cz + (int) (Math.sin(angle) * radius)))
                    return false;
            }
            return true;
        }

        void place(World world, Random random, Wind wind) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    double distance = Math.sqrt(dx * dx + dz * dz);
                    int height = distance > radius ? 0 : height(distance);
                    if (height <= 0) continue;
                    if (random.nextFloat() < 0.2F) height = (int) (height * CaveTerrain.between(random, 0.8F, 1.0F));
                    boolean outside = false;
                    for (int i = 0; i < height; i++) {
                        int py = up ? y + i : y - i;
                        int px = wind.x(x + dx, py);
                        int pz = wind.z(z + dz, py);
                        Block block = CaveTerrain.get(world, px, py, pz);
                        if (CaveTerrain.isAirOrWater(block) || CaveTerrain.isLava(block)) {
                            outside = true;
                            CaveTerrain.set(world, px, py, pz, kind.base(), 0);
                        } else if (outside && CaveTerrain.isBaseStone(world, px, py, pz)) {
                            break;
                        }
                    }
                }
            }
        }
    }
}
