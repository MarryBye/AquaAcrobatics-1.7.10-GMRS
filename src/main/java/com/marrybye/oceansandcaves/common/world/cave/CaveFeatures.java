package com.marrybye.oceansandcaves.common.world.cave;

import java.util.BitSet;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.block.ModBlocks;
import com.marrybye.oceansandcaves.common.block.cave.CaveBlocks;
import com.marrybye.oceansandcaves.common.world.cave.CaveBiomes.Kind;
import com.marrybye.oceansandcaves.common.world.cave.CaveVegetation.Patch;
import com.marrybye.oceansandcaves.config.ConfigHandler;

/**
 * Fills the caves of a chunk according to {@link CaveBiomes}. The order, counts and placement rules are those of the
 * 26.4 biomes; the counts are spread over 320 blocks of height there, so they shrink with the height of the land here.
 */
public final class CaveFeatures {

    private static final int MODERN_HEIGHT = 320;
    private static final int SCAN = 12;
    private static final int LONG_SCAN = 32;
    /** How far lava runs over a border between warm and cold land. */
    private static final int FROST_MARGIN = 7;
    /** Thickness of the special rock around the caves; 26.4 replaces all the stone of the biome. */
    private static final int SHELL = 3;

    @FunctionalInterface
    private interface Placer {

        void place(int x, int y, int z);
    }

    private final World world;
    private final Random random;
    private final int startX;
    private final int startZ;
    private final int height;

    private CaveFeatures(World world, Random random, int chunkX, int chunkZ) {
        this.world = world;
        this.random = random;
        this.startX = chunkX * 16 + 8;
        this.startZ = chunkZ * 16 + 8;
        int top = 0;
        for (int x = 0; x < 16; x += 5) {
            for (int z = 0; z < 16; z += 5) top = Math.max(top, world.getHeightValue(startX + x, startZ + z));
        }
        this.height = Math.max(16, top);
    }

    public static void generate(World world, Random random, int chunkX, int chunkZ) {
        new CaveFeatures(world, random, chunkX, chunkZ).run();
    }

    private void run() {
        CaveBiomes.forgetGround();
        boolean cold = false;
        boolean hot = false;
        double sulfurDepth = -SulfurFields.CELL;
        for (int x = -4; x <= 20; x += 8) {
            for (int z = -4; z <= 20; z += 8) {
                cold |= CaveBiomes.isColdAt(this.world, this.startX + x, this.startZ + z);
                hot |= CaveBiomes.isHotAt(this.world, this.startX + x, this.startZ + z);
                sulfurDepth = Math
                    .max(sulfurDepth, CaveBiomes.sulfurDepth(this.world, this.startX + x, this.startZ + z));
            }
        }
        boolean sulfur = sulfurDepth > -SCAN;
        if (sulfur) SulfurExits.hollow(this.world, this.startX, this.startZ);
        if (sulfur || cold && ConfigHandler.CaveConfig.generateIceCaves
            || hot && ConfigHandler.CaveConfig.generateHotCaves) {
            coverWalls();
        }
        if (sulfur) sulfur();
        if (cold && ConfigHandler.CaveConfig.generateIceCaves) {
            freezeLava();
            ice();
        }
        if (hot && ConfigHandler.CaveConfig.generateHotCaves) hot();
        if (ConfigHandler.CaveConfig.generateDripstoneCaves) dripstone();
        if (ConfigHandler.CaveConfig.generateLushCaves) lush();
    }

    private void dripstone() {
        repeat(
            10,
            48,
            (x, y, z) -> in(
                Kind.DRIPSTONE,
                x,
                y,
                z,
                () -> SpeleothemFeatures.large(this.world, this.random, x, y, z, SpeleothemFeatures.Kind.DRIPSTONE)));
        repeat(
            48,
            96,
            (x, y, z) -> in(
                Kind.DRIPSTONE,
                x,
                y,
                z,
                () -> SpeleothemFeatures.cluster(this.world, this.random, x, y, z, SpeleothemFeatures.Kind.DRIPSTONE)));
        singles(Kind.DRIPSTONE, SpeleothemFeatures.Kind.DRIPSTONE);
    }

    private void singles(Kind cave, SpeleothemFeatures.Kind kind) {
        repeat(192, 256, (x, y, z) -> {
            int count = 1 + this.random.nextInt(5);
            for (int i = 0; i < count; i++) {
                int px = x + spread(3.0D, 10);
                int py = y + spread(0.6D, 2);
                int pz = z + spread(3.0D, 10);
                in(cave, px, py, pz, () -> single(px, py, pz, kind));
            }
        });
    }

    private void sulfur() {
        if (ConfigHandler.CaveConfig.generateSulfurSprings) {
            SulfurExits.generate(this.world, this.random, this.startX, this.startZ);
        }
        repeat(256, 256, (x, y, z) -> {
            if (!CaveTerrain.isSolid(CaveTerrain.get(this.world, x, y, z))) return;
            for (int i = 1; i <= LONG_SCAN; i++) {
                if (!CaveTerrain.isAir(CaveTerrain.get(this.world, x, y + i, z))) continue;
                int top = y + i - 1;
                if (CaveTerrain.get(this.world, x, top, z) != CaveBlocks.sulfur) return;
                // In 26.4 the pools only smell. Some get magma here, so that geysers also erupt inside the caves.
                Block magma = this.random.nextInt(4) == 0 ? SulfurFeatures.geyserMagma() : null;
                in(Kind.SULFUR, x, top, z, () -> SulfurFeatures.pool(this.world, this.random, x, top, z, magma));
                return;
            }
        });
        repeat(
            48,
            96,
            (x, y, z) -> in(
                Kind.SULFUR,
                x,
                y,
                z,
                () -> SpeleothemFeatures.cluster(this.world, this.random, x, y, z, SpeleothemFeatures.Kind.SULFUR)));
        singles(Kind.SULFUR, SpeleothemFeatures.Kind.SULFUR);
        Placer crystal = onFloor(Kind.SULFUR, LONG_SCAN, (x, y, z) -> {
            if (CaveTerrain.get(this.world, x, y - 1, z) == CaveBlocks.sulfur) {
                CaveTerrain.set(this.world, x, y, z, CaveBlocks.sulfurCrystal, 1);
            }
        });
        repeat(24, 32, (x, y, z) -> crystal.place(x, y, z));
    }

    /** One of the two places a pointed dripstone looks for: the ceiling or the floor within twelve blocks. */
    private void single(int x, int y, int z, SpeleothemFeatures.Kind kind) {
        boolean down = this.random.nextBoolean();
        int edge = scan(x, y, z, down ? -1 : 1, SCAN, true);
        if (edge < 0) return;
        SpeleothemFeatures.single(this.world, this.random, x, down ? edge + 1 : edge - 1, z, kind);
    }

    private void lush() {
        repeat(
            125,
            125,
            onCeiling(
                Kind.LUSH,
                (x, y, z) -> CaveVegetation.patch(this.world, this.random, x, y, z, Patch.MOSS_CEILING)));
        repeat(
            188,
            188,
            onCeiling(Kind.LUSH, (x, y, z) -> CaveVegetation.vine(this.world, this.random, x, y, z, false)));
        repeat(
            62,
            62,
            onFloor(
                Kind.LUSH,
                SCAN,
                (x, y, z) -> CaveVegetation.patch(
                    this.world,
                    this.random,
                    x,
                    y,
                    z,
                    this.random.nextBoolean() ? Patch.CLAY : Patch.CLAY_POOL)));
        repeat(
            125,
            125,
            onFloor(Kind.LUSH, SCAN, (x, y, z) -> CaveVegetation.patch(this.world, this.random, x, y, z, Patch.MOSS)));
        // One or two trees for a chunk, however high the land is: they mark the cave on the surface.
        Placer tree = onCeiling(Kind.LUSH, (x, y, z) -> CaveVegetation.rootedTree(this.world, this.random, x, y, z));
        place(1 + this.random.nextInt(2), tree);
        repeat(25, 25, onCeiling(Kind.LUSH, (x, y, z) -> CaveVegetation.sporeBlossom(this.world, x, y, z)));
        repeat(256, 256, (x, y, z) -> in(Kind.LUSH, x, y, z, () -> CaveVegetation.ordinaryVine(this.world, x, y, z)));
    }

    private void ice() {
        repeat(
            48,
            64,
            (x, y, z) -> in(
                Kind.ICE,
                x,
                y,
                z,
                () -> SpeleothemFeatures.large(this.world, this.random, x, y, z, SpeleothemFeatures.Kind.ICE)));
        Placer snow = onFloor(Kind.ICE, LONG_SCAN, (x, y, z) -> {
            if (Blocks.snow_layer.canPlaceBlockAt(this.world, x, y, z)) {
                CaveTerrain.set(this.world, x, y, z, Blocks.snow_layer, 0);
            }
        });
        repeat(
            16,
            24,
            (x, y, z) -> { for (int i = 0; i < 32; i++) snow.place(x + trapezoid(4), y, z + trapezoid(4)); });
        Placer crystal = onFloor(Kind.ICE, LONG_SCAN, (x, y, z) -> {
            if (CaveTerrain.get(this.world, x, y - 1, z) == Blocks.packed_ice) {
                CaveTerrain.set(this.world, x, y, z, CaveBlocks.iceCrystal, 1);
            }
        });
        repeat(
            48,
            64,
            (x, y, z) -> { for (int i = 0; i < 2; i++) crystal.place(x + trapezoid(2), y, z + trapezoid(2)); });
        repeat(
            24,
            64,
            (x, y, z) -> in(
                Kind.ICE,
                x,
                y,
                z,
                () -> SpeleothemFeatures.cluster(this.world, this.random, x, y, z, SpeleothemFeatures.Kind.ICE)));
        repeat(16, 16, (x, y, z) -> {
            int floor = scan(x, y, z, -1, 8, false);
            if (floor > 0)
                in(Kind.ICE, x, floor, z, () -> Crevasse.generate(this.world, this.random, x, floor, z, false));
        });
    }

    /**
     * No lava lies under snowy land: its lakes are frozen solid, flowing lava and springs vanish. Lava of a warm
     * neighbour can run a few blocks over the border, so a strip beside the cold land is frozen too. The lakes hold no
     * water, because it would touch the lava of chunks that are not populated yet. Those chunks also bring lava later,
     * so the whole loaded area is looked at every time.
     */
    private void freezeLava() {
        int reach = 8 + FROST_MARGIN;
        int size = 16 + reach * 2;
        boolean[] cold = new boolean[size * size];
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                cold[x * size + z] = CaveBiomes.isColdAt(this.world, this.startX - reach + x, this.startZ - reach + z);
            }
        }
        for (int x = -8; x < 24; x++) {
            for (int z = -8; z < 24; z++) {
                int near = 0;
                for (int dx = 0; dx <= FROST_MARGIN * 2; dx += FROST_MARGIN) {
                    for (int dz = 0; dz <= FROST_MARGIN * 2; dz += FROST_MARGIN) {
                        if (cold[(x + 8 + dx) * size + z + 8 + dz]) near++;
                    }
                }
                if (near > 0) freezeColumn(this.startX + x, this.startZ + z, near == 9);
            }
        }
    }

    /** @param inland whether the column is far enough from warm land for ice that light can melt */
    private void freezeColumn(int x, int z, boolean inland) {
        boolean open = false;
        for (int y = Math.min(this.height, 62); y > 0; y--) {
            Block block = CaveTerrain.get(this.world, x, y, z);
            boolean air = CaveTerrain.isAir(block);
            if (CaveTerrain.isLava(block)) {
                air = this.world.getBlockMetadata(x, y, z) != 0;
                Block frozen = air ? Blocks.air : inland && open ? Blocks.ice : Blocks.packed_ice;
                CaveTerrain.set(this.world, x, y, z, frozen, 0);
            }
            open = air;
        }
    }

    /**
     * Hot caves have no 26.4 counterpart. They are the ice caves turned around: red dripstone for icicles, ember
     * crystals, cracks with lava under a brittle crust, and besides them pools and springs of lava on every level.
     */
    private void hot() {
        Block magma = ModBlocks.magmaBlock;
        repeat(
            90,
            130,
            onFloor(Kind.HOT, SCAN, (x, y, z) -> CaveVegetation.lavaPool(this.world, this.random, x, y, z, magma)));
        repeat(
            30,
            48,
            (x, y, z) -> in(
                Kind.HOT,
                x,
                y,
                z,
                () -> SpeleothemFeatures.large(this.world, this.random, x, y, z, SpeleothemFeatures.Kind.HOT)));
        repeat(
            48,
            96,
            (x, y, z) -> in(
                Kind.HOT,
                x,
                y,
                z,
                () -> SpeleothemFeatures.cluster(this.world, this.random, x, y, z, SpeleothemFeatures.Kind.HOT)));
        Placer crystal = onFloor(Kind.HOT, LONG_SCAN, (x, y, z) -> {
            if (CaveTerrain.isHotRock(this.world, x, y - 1, z)) {
                CaveTerrain.set(this.world, x, y, z, CaveBlocks.emberCrystal, 1);
            }
        });
        repeat(
            48,
            64,
            (x, y, z) -> { for (int i = 0; i < 2; i++) crystal.place(x + trapezoid(2), y, z + trapezoid(2)); });
        repeat(16, 16, (x, y, z) -> {
            int floor = scan(x, y, z, -1, 8, false);
            if (floor > 0) {
                in(Kind.HOT, x, floor, z, () -> Crevasse.generate(this.world, this.random, x, floor, z, true));
            }
        });
        repeat(200, 280, (x, y, z) -> in(Kind.HOT, x, y, z, () -> lavaSpring(x, y, z)));
    }

    /** 26.4 {@code SpringFeature}: rock above and on four of the other sides, air on the fifth. */
    private void lavaSpring(int x, int y, int z) {
        if (!CaveTerrain.isHotRock(this.world, x, y, z) || !CaveTerrain.isHotRock(this.world, x, y + 1, z)) return;
        int rock = 0;
        int holes = 0;
        for (int side = 0; side < 6; side++) {
            if (side == 1) continue;
            int px = x + (side == 4 ? -1 : side == 5 ? 1 : 0);
            int py = y - (side == 0 ? 1 : 0);
            int pz = z + (side == 2 ? -1 : side == 3 ? 1 : 0);
            if (CaveTerrain.isHotRock(this.world, px, py, pz)) rock++;
            else if (CaveTerrain.isAir(CaveTerrain.get(this.world, px, py, pz))) holes++;
        }
        if (rock != 4 || holes != 1) return;
        CaveTerrain.set(this.world, x, y, z, Blocks.flowing_lava, 0);
        this.world.scheduleBlockUpdate(x, y, z, Blocks.flowing_lava, 1);
    }

    // --- walls -------------------------------------------------------------------------------------------------------

    /** Turns the stone around the open space of ice, hot and sulfur caves into bands of their own rock. */
    private void coverWalls() {
        int size = 16;
        int border = SHELL;
        BitSet near = new BitSet(size * size * this.height);
        for (int x = -border; x < size + border; x++) {
            for (int z = -border; z < size + border; z++) {
                for (int y = 2; y < this.height; y++) {
                    Block block = CaveTerrain.get(this.world, this.startX + x, y, this.startZ + z);
                    if (block == null || block.isOpaqueCube()) continue;
                    markAround(near, x, y, z);
                }
            }
        }
        for (int i = near.nextSetBit(0); i >= 0; i = near.nextSetBit(i + 1)) {
            int y = i % this.height;
            int x = this.startX + i / this.height / size;
            int z = this.startZ + i / this.height % size;
            if (!CaveTerrain.isCaveRock(this.world, x, y, z)) continue;
            Kind kind = CaveBiomes.get(this.world, x, y, z);
            Block wall = kind == Kind.ICE ? iceWall(x, y, z)
                : kind == Kind.HOT ? hotWall(x, y, z) : kind == Kind.SULFUR ? sulfurWall(this.world, x, y, z) : null;
            if (wall != null) CaveTerrain.set(this.world, x, y, z, wall, 0);
        }
    }

    private void markAround(BitSet near, int x, int y, int z) {
        for (int dx = -SHELL; dx <= SHELL; dx++) {
            for (int dz = -SHELL; dz <= SHELL; dz++) {
                if (x + dx < 0 || x + dx >= 16 || z + dz < 0 || z + dz >= 16) continue;
                int left = SHELL * SHELL + 1 - dx * dx - dz * dz;
                for (int dy = -SHELL; dy <= SHELL; dy++) {
                    if (dy * dy > left || y + dy < 1 || y + dy >= this.height) continue;
                    near.set(((x + dx) * 16 + z + dz) * this.height + y + dy);
                }
            }
        }
    }

    /** 26.4 material rule {@code ice_cave_bands}. It leaves some stone, here the whole wall is ice and calcite. */
    private Block iceWall(int x, int y, int z) {
        double band = CaveBiomes.iceBand(this.world, x, y, z);
        if (band < -0.5D || band > 0.2D && band < 0.3D || band > 0.5D) return CaveBlocks.calcite;
        return Blocks.packed_ice;
    }

    /** 26.4 material rule {@code sulfur_cave_bands}, also without the stone in between. */
    static Block sulfurWall(World world, int x, int y, int z) {
        double band = CaveBiomes.sulfurBand(world, x, y, z);
        return band > 0.4D || band >= -0.4D && band <= -0.1D ? CaveBlocks.cinnabar : CaveBlocks.sulfur;
    }

    private Block hotWall(int x, int y, int z) {
        double band = CaveBiomes.iceBand(this.world, x, y, z);
        if (band > 0.2D && band < 0.24D && ModBlocks.magmaBlock != null) return ModBlocks.magmaBlock;
        if (band < -0.5D || band >= 0.24D && band < 0.3D || band > 0.5D) return CaveBlocks.redDripstoneBlock;
        return CaveBlocks.scorchedStone;
    }

    // --- placement ---------------------------------------------------------------------------------------------------

    private void repeat(int min, int max, Placer placer) {
        float count = CaveTerrain.between(this.random, min, max) * (float) this.height / MODERN_HEIGHT;
        place((int) (count + this.random.nextFloat()), placer);
    }

    private void place(int count, Placer placer) {
        for (int i = 0; i < count; i++) {
            placer.place(
                this.startX + this.random.nextInt(16),
                this.random.nextInt(this.height),
                this.startZ + this.random.nextInt(16));
        }
    }

    private void in(Kind kind, int x, int y, int z, Runnable feature) {
        if (CaveTerrain.get(this.world, x, y, z) != null && CaveBiomes.get(this.world, x, y, z) == kind) feature.run();
    }

    private Placer onFloor(Kind kind, int range, Placer placer) {
        return (x, y, z) -> {
            int floor = scan(x, y, z, -1, range, false);
            if (floor > 0) in(kind, x, floor + 1, z, () -> placer.place(x, floor + 1, z));
        };
    }

    private Placer onCeiling(Kind kind, Placer placer) {
        return (x, y, z) -> {
            int ceiling = scan(x, y, z, 1, SCAN, false);
            if (ceiling > 0) in(kind, x, ceiling - 1, z, () -> placer.place(x, ceiling - 1, z));
        };
    }

    /** 26.4 {@code environment_scan}: Y of the first solid block through nothing but air, or -1. */
    private int scan(int x, int y, int z, int step, int range, boolean throughWater) {
        for (int i = 0; i <= range; i++) {
            Block block = CaveTerrain.get(this.world, x, y + i * step, z);
            if (CaveTerrain.isAir(block) || throughWater && CaveTerrain.isWater(block)) continue;
            // A start inside the rock finds nothing.
            return i > 0 && CaveTerrain.isSolid(block) ? y + i * step : -1;
        }
        return -1;
    }

    private int spread(double deviation, int limit) {
        return Math.max(-limit, Math.min(limit, (int) Math.round(this.random.nextGaussian() * deviation)));
    }

    private int trapezoid(int range) {
        return this.random.nextInt(range + 1) - this.random.nextInt(range + 1);
    }
}
