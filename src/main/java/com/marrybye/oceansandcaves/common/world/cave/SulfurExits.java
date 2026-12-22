package com.marrybye.oceansandcaves.common.world.cave;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.block.IWaterCellBlock;
import com.marrybye.oceansandcaves.common.block.cave.CaveBlocks;
import com.marrybye.oceansandcaves.common.world.AquaBiomes;
import com.marrybye.oceansandcaves.common.world.OceanBlockPlacer;
import com.marrybye.oceansandcaves.common.world.cave.SulfurFields.Chamber;
import com.marrybye.oceansandcaves.common.world.cave.SulfurFields.Field;

/**
 * Chambers of the sulfur fields and what shows them on the surface: lakes on land, patches with vents on the sea floor.
 * Works on the 16 by 16 columns in the middle of the loaded chunks; what is larger is built in slices.
 */
final class SulfurExits {

    /** Rock between a chamber and the ground above it. */
    private static final int ROOF = 9;
    private static final int LOWEST = 12;
    private static final int LAKE_TRIES = 32;
    /** Mountains have no flat ground; the lakes there cut into the slope. */
    private static final int MAX_SLOPE = 5;

    private static final int MIN_WATER = 5;
    private static final int MAX_MOUND = 4;
    private static final int MAX_VENTS = 3;
    /** Radius of a sea patch and of the loose fringe around it. */
    private static final int MIN_PATCH = 12;
    private static final int MAX_PATCH = 19;
    private static final double FRINGE = 1.4D;

    private SulfurExits() {}

    // --- chambers ----------------------------------------------------------------------------------------------------

    /** Digs the chambers and tunnels, a little beyond the slice, so that the walls at its border are known. */
    static void hollow(World world, int startX, int startZ) {
        Field field = CaveBiomes.sulfurField(world, startX + 8, startZ + 8);
        if (field == null) return;
        for (int x = startX - 4; x < startX + 20; x++) {
            for (int z = startZ - 4; z < startZ + 20; z++) {
                double dx = x - field.x;
                double dz = z - field.z;
                if (dx * dx + dz * dz > field.radius * field.radius || CaveBiomes.sulfurField(world, x, z) != field) {
                    continue;
                }
                int top = Math.min(48, CaveBiomes.ground(world, x, z) - ROOF);
                for (int y = LOWEST; y <= top; y++) {
                    if (CaveBiomes.isSulfurHollow(world, field, x, y, z) && isDiggable(world, x, y, z)) {
                        CaveTerrain.set(world, x, y, z, Blocks.air, 0);
                    }
                }
            }
        }
    }

    /** Rock and ore that holds back no liquid. */
    private static boolean isDiggable(World world, int x, int y, int z) {
        Block block = CaveTerrain.get(world, x, y, z);
        if (block == null || !block.isOpaqueCube() || block.hasTileEntity(0) || block == Blocks.bedrock) return false;
        if (!CaveTerrain.isCaveRock(world, x, y, z) && !isOre(block) && !isOwnRock(block)) return false;
        for (int side = 0; side < 6; side++) {
            Block beside = CaveTerrain.get(
                world,
                x + (side == 0 ? 1 : side == 1 ? -1 : 0),
                y + (side == 2 ? 1 : side == 3 ? -1 : 0),
                z + (side == 4 ? 1 : side == 5 ? -1 : 0));
            if (beside != null && beside.getMaterial()
                .isLiquid()) return false;
        }
        return true;
    }

    private static boolean isOre(Block block) {
        String name = Block.blockRegistry.getNameForObject(block);
        return block.getMaterial() == Material.rock && name != null
            && name.toLowerCase(java.util.Locale.ROOT)
                .contains("ore");
    }

    private static boolean isOwnRock(Block block) {
        return block == CaveBlocks.sulfur || block == CaveBlocks.cinnabar;
    }

    // --- exits -------------------------------------------------------------------------------------------------------

    static void generate(World world, Random random, int startX, int startZ) {
        Field field = CaveBiomes.sulfurField(world, startX + 8, startZ + 8);
        if (field == null) return;
        for (Chamber chamber : field.chambers) {
            if (!chamber.exit || !chamber.isAllowed(world)) continue;
            int x = chamber.x - startX;
            int z = chamber.z - startZ;
            int reach = (int) (MAX_PATCH * FRINGE) + 1;
            if (x < -reach || x >= 16 + reach || z < -reach || z >= 16 + reach) continue;
            seaPatch(world, chamber, startX, startZ);
            if (x >= 0 && x < 16 && z >= 0 && z < 16) lake(world, random, chamber, startX, startZ);
        }
    }

    /** A lake stands right above its chamber, and sulfur leads down to it. */
    private static void lake(World world, Random random, Chamber chamber, int startX, int startZ) {
        int size = 1 + random.nextInt(3);
        for (int i = 0; i < LAKE_TRIES; i++) {
            int reach = Math.min(7, i % 16);
            int slope = i < LAKE_TRIES / 2 ? 2 : MAX_SLOPE;
            int x = chamber.x + random.nextInt(reach * 2 + 1) - reach;
            int z = chamber.z + random.nextInt(reach * 2 + 1) - reach;
            if (x < startX || x >= startX + 16 || z < startZ || z >= startZ + 16) continue;
            int y = chamber.y;
            if (!CaveTerrain.isAir(CaveTerrain.get(world, x, y, z))
                || CaveBiomes.get(world, x, y, z) != CaveBiomes.Kind.SULFUR) continue;
            while (y < 128 && CaveTerrain.isAir(CaveTerrain.get(world, x, y, z))) y++;
            int ground = CaveBiomes.ground(world, x, z);
            if (y >= ground || !SulfurFeatures.spring(world, random, x, z, size, slope)) continue;
            SulfurFeatures.roots(world, random, x, y, ground - 7, z);
            return;
        }
    }

    // --- sea floor ---------------------------------------------------------------------------------------------------

    private static final class Patch {

        final Random random;
        final double radius;
        final int[] ventX;
        final int[] ventZ;

        Patch(Chamber chamber) {
            this.random = new Random(chamber.seed);
            this.radius = CaveTerrain.between(this.random, MIN_PATCH, MAX_PATCH);
            int vents = CaveTerrain.between(this.random, 1, MAX_VENTS);
            this.ventX = new int[vents];
            this.ventZ = new int[vents];
            double turn = this.random.nextDouble() * Math.PI * 2.0D;
            for (int i = 0; i < vents; i++) {
                double angle = turn + i * Math.PI * 2.0D / vents;
                double distance = vents == 1 ? 0.0D : this.radius * 0.4D;
                this.ventX[i] = chamber.x + (int) Math.round(Math.cos(angle) * distance);
                this.ventZ[i] = chamber.z + (int) Math.round(Math.sin(angle) * distance);
            }
        }

        /** Distance of a column to the next vent. */
        double toVent(int x, int z) {
            double nearest = 99.0D;
            for (int i = 0; i < this.ventX.length; i++) {
                double dx = x - this.ventX[i];
                double dz = z - this.ventZ[i];
                nearest = Math.min(nearest, Math.sqrt(dx * dx + dz * dz));
            }
            return nearest;
        }
    }

    /** Mounds of sulfur and cinnabar around craters with potent sulfur and magma, chimneys and spikes. */
    private static void seaPatch(World world, Chamber chamber, int startX, int startZ) {
        if (!AquaBiomes.isOcean(world.getBiomeGenForCoords(chamber.x, chamber.z))) return;
        Patch patch = new Patch(chamber);
        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                double dx = x - chamber.x;
                double dz = z - chamber.z;
                double ragged = CaveBiomes.sulfurBand(world, x * 3, 80, z * 3);
                double part = (Math.sqrt(dx * dx + dz * dz) + ragged * 4.0D) / patch.radius;
                if (part < FRINGE) seaColumn(world, chamber, patch, x, z, part);
            }
        }
    }

    private static void seaColumn(World world, Chamber chamber, Patch patch, int x, int z, double part) {
        int floor = OceanBlockPlacer.findFloorLoaded(world, x, z);
        int water = OceanBlockPlacer.seaLevel(world) - 1 - floor;
        if (floor < 8 || water < MIN_WATER || !SulfurFeatures.isNaturalGround(CaveTerrain.get(world, x, floor, z)))
            return;
        // Every column has its own dice, so that the slices do not depend on each other.
        Random random = new Random(chamber.seed ^ x * 341873128712L ^ z * 132897987541L);
        random.nextInt();
        if (part >= 1.0D) {
            if (random.nextDouble() * (FRINGE - 1.0D) < part - 1.0D) return;
            CaveTerrain.set(world, x, floor, z, random.nextInt(3) == 0 ? CaveBlocks.sulfur : CaveBlocks.tuff, 0);
            return;
        }
        double toVent = patch.toVent(x, z);
        double hill = (1.0D - part) * MAX_MOUND * (0.7D + CaveBiomes.sulfurBand(world, x * 4, 120, z * 4) * 0.8D);
        // A crater: the vent lies one block deep in a ring of rock.
        if (toVent < 0.5D) hill = 1.0D;
        else if (toVent < 2.0D) hill = 2.0D;
        else if (toVent < 3.3D) hill = Math.min(hill, 1.0D);
        int height = Math.max(0, Math.min(water - MIN_WATER + 1, (int) Math.round(hill)));
        boolean chimney = toVent >= 3.3D && part < 0.85D && random.nextInt(24) == 0;
        if (chimney) height = Math.min(water - MIN_WATER + 1, height + 2 + random.nextInt(4));
        int top = floor + height;
        clearPlants(world, x, floor + 1, z);
        for (int y = floor - 3; y <= top; y++) {
            Block old = CaveTerrain.get(world, x, y, z);
            if (y <= floor && !SulfurFeatures.isNaturalGround(old)) continue;
            Block block = chimney && y > floor + 1 ? CaveBlocks.sulfur : CaveFeatures.sulfurWall(world, x, y, z);
            CaveTerrain.set(world, x, y, z, block, 0);
        }
        root(world, chamber, x, floor - 4, z);
        if (toVent < 0.5D) {
            Block magma = SulfurFeatures.geyserMagma();
            if (magma != null) CaveTerrain.set(world, x, top - 1, z, magma, 0);
            CaveTerrain.set(world, x, top, z, CaveBlocks.potentSulfur, 0);
        } else if (toVent >= 1.0D && (chimney || part < 0.9D && random.nextInt(7) == 0)) {
            CaveTerrain.set(world, x, top, z, CaveBlocks.sulfur, 0);
            SpeleothemFeatures.single(world, random, x, top + 1, z, SpeleothemFeatures.Kind.SULFUR);
        }
    }

    /** Kelp and seagrass that a neighbour chunk already planted here. */
    private static void clearPlants(World world, int x, int y, int z) {
        while (CaveTerrain.get(world, x, y, z) instanceof IWaterCellBlock) {
            CaveTerrain.set(world, x, y++, z, Blocks.water, 0);
        }
    }

    /** The column of sulfur between the patch and its chamber. */
    private static void root(World world, Chamber chamber, int x, int fromY, int z) {
        double dx = x - chamber.x;
        double dz = z - chamber.z;
        for (int y = fromY; y > chamber.y; y--) {
            double size = 2.6D + CaveBiomes.sulfurBand(world, x * 2, y * 2, z * 2) * 1.5D;
            if (dx * dx + dz * dz < size * size && CaveTerrain.isCaveRock(world, x, y, z)) {
                CaveTerrain.set(world, x, y, z, CaveFeatures.sulfurWall(world, x, y, z), 0);
            }
        }
    }
}
