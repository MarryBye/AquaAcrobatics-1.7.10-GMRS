package com.marrybye.oceansandcaves.common.world.cave;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.util.ForgeDirection;

import com.marrybye.oceansandcaves.common.block.cave.BlockCaveVines;
import com.marrybye.oceansandcaves.common.block.cave.BlockSmallDripleaf;
import com.marrybye.oceansandcaves.common.block.cave.CaveBlocks;
import com.marrybye.oceansandcaves.common.world.OceanBlockPlacer;

/**
 * Plants of the lush caves, 26.4 {@code VegetationPatchFeature}, {@code BlockColumnFeature} and {@code VinesFeature}.
 */
public final class CaveVegetation {

    /** What a patch covers the ground with and what grows on it. */
    enum Patch {

        MOSS(4, 7, 5, 0.3F, 0.8F),
        MOSS_CEILING(4, 7, 5, 0.3F, 0.08F),
        MOSS_BONEMEAL(1, 2, 5, 0.75F, 0.6F),
        CLAY(4, 7, 2, 0.7F, 0.05F),
        CLAY_POOL(4, 7, 2, 0.7F, 0.1F),
        LAVA_POOL(2, 5, 2, 0.7F, 0.0F);

        private final int minRadius;
        private final int maxRadius;
        private final int verticalRange;
        private final float edgeChance;
        private final float plantChance;

        Patch(int minRadius, int maxRadius, int verticalRange, float edgeChance, float plantChance) {
            this.minRadius = minRadius;
            this.maxRadius = maxRadius;
            this.verticalRange = verticalRange;
            this.edgeChance = edgeChance;
            this.plantChance = plantChance;
        }

        private boolean isPool() {
            return this == CLAY_POOL || this == LAVA_POOL;
        }

        private Block ground() {
            return this == LAVA_POOL ? CaveBlocks.scorchedStone
                : this == CLAY || this == CLAY_POOL ? Blocks.clay : CaveBlocks.mossBlock;
        }

        private boolean isReplaceable(World world, int x, int y, int z) {
            return switch (this) {
                case LAVA_POOL -> CaveTerrain.isHotRock(world, x, y, z)
                    || CaveTerrain.isAzaleaRootReplaceable(world, x, y, z)
                    || CaveTerrain.get(world, x, y, z) == Blocks.sandstone;
                case CLAY, CLAY_POOL -> CaveTerrain.isLushGroundReplaceable(world, x, y, z);
                default -> CaveTerrain.isMossReplaceable(world, x, y, z);
            };
        }

        private int depth(Random random) {
            return switch (this) {
                case MOSS_CEILING -> 1 + random.nextInt(2);
                case CLAY, CLAY_POOL, LAVA_POOL -> random.nextFloat() < 0.8F ? 4 : 3;
                default -> 1;
            };
        }
    }

    private CaveVegetation() {}

    /** Bone meal on moss: the patch starts from the air block above it. */
    public static void spreadMoss(World world, Random random, int x, int y, int z) {
        patch(world, random, x, y, z, Patch.MOSS_BONEMEAL);
        OceanBlockPlacer.flushLight(world);
    }

    static void patch(World world, Random random, int x, int y, int z, Patch patch) {
        int inwards = patch == Patch.MOSS_CEILING ? 1 : -1;
        int radiusX = CaveTerrain.between(random, patch.minRadius, patch.maxRadius) + 1;
        int radiusZ = CaveTerrain.between(random, patch.minRadius, patch.maxRadius) + 1;
        List<int[]> surface = new ArrayList<>();
        for (int dx = -radiusX; dx <= radiusX; dx++) {
            boolean edgeX = Math.abs(dx) == radiusX;
            for (int dz = -radiusZ; dz <= radiusZ; dz++) {
                boolean edgeZ = Math.abs(dz) == radiusZ;
                if (edgeX && edgeZ || (edgeX || edgeZ) && random.nextFloat() > patch.edgeChance) continue;
                int px = x + dx;
                int pz = z + dz;
                int py = y;
                for (int i = 0; i < patch.verticalRange && CaveTerrain.isAir(CaveTerrain.get(world, px, py, pz)); i++) {
                    py += inwards;
                }
                for (int i = 0; i < patch.verticalRange
                    && !CaveTerrain.isAir(CaveTerrain.get(world, px, py, pz)); i++) {
                    py -= inwards;
                }
                if (!CaveTerrain.isAir(CaveTerrain.get(world, px, py, pz))) continue;
                int ground = py + inwards;
                Block block = CaveTerrain.get(world, px, ground, pz);
                if (block == null || !block.isOpaqueCube()) continue;
                if (placeGround(world, random, px, ground, pz, inwards, patch)) {
                    surface.add(new int[] { px, ground, pz });
                }
            }
        }
        if (patch.isPool()) surface = fillPool(world, surface, patch == Patch.LAVA_POOL ? Blocks.lava : Blocks.water);
        for (int[] spot : surface) {
            if (random.nextFloat() >= patch.plantChance) continue;
            int py = patch == Patch.CLAY_POOL ? spot[1] : spot[1] - inwards;
            switch (patch) {
                case MOSS_CEILING -> vine(world, random, spot[0], py, spot[2], true);
                case CLAY, CLAY_POOL -> dripleaf(world, random, spot[0], py, spot[2]);
                default -> mossPlant(world, random, spot[0], py, spot[2]);
            }
        }
    }

    private static boolean placeGround(World world, Random random, int x, int y, int z, int inwards, Patch patch) {
        int depth = patch.depth(random);
        for (int i = 0; i < depth; i++) {
            // 26.4 does not move on past blocks that are already right.
            if (CaveTerrain.get(world, x, y, z) == patch.ground()) continue;
            if (!patch.isReplaceable(world, x, y, z)) return i != 0;
            CaveTerrain.set(world, x, y, z, patch.ground(), 0);
            y += inwards;
        }
        return true;
    }

    /** Only cells that are closed on all sides and below take the liquid, so nothing flows out. */
    private static List<int[]> fillPool(World world, List<int[]> surface, Block liquid) {
        List<int[]> pool = new ArrayList<>();
        for (int[] spot : surface) {
            boolean closed = true;
            for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
                if (side == ForgeDirection.UP) continue;
                Block block = CaveTerrain
                    .get(world, spot[0] + side.offsetX, spot[1] + side.offsetY, spot[2] + side.offsetZ);
                closed &= block != null && block.isOpaqueCube();
            }
            if (closed) pool.add(spot);
        }
        for (int[] spot : pool) CaveTerrain.set(world, spot[0], spot[1], spot[2], liquid, 0);
        return pool;
    }

    /** {@code moss_vegetation}. */
    private static void mossPlant(World world, Random random, int x, int y, int z) {
        if (!CaveTerrain.isAir(CaveTerrain.get(world, x, y, z))) return;
        int pick = random.nextInt(96);
        if (pick < 4) CaveTerrain.set(world, x, y, z, CaveBlocks.azalea, 1);
        else if (pick < 11) CaveTerrain.set(world, x, y, z, CaveBlocks.azalea, 0);
        else if (pick < 36) CaveTerrain.set(world, x, y, z, CaveBlocks.mossCarpet, 0);
        else if (pick < 86) CaveTerrain.set(world, x, y, z, Blocks.tallgrass, 1);
        else if (CaveTerrain.isAir(CaveTerrain.get(world, x, y + 1, z))) {
            CaveTerrain.set(world, x, y, z, Blocks.double_plant, 2);
            CaveTerrain.set(world, x, y + 1, z, Blocks.double_plant, 8);
        }
    }

    /** {@code dripleaf}: one small plant or four big ones out of five. */
    private static void dripleaf(World world, Random random, int x, int y, int z) {
        int facing = random.nextInt(4);
        if (random.nextInt(5) == 0) {
            if (CaveTerrain.get(world, x, y - 1, z) != Blocks.clay
                || !CaveTerrain.isAirOrWater(CaveTerrain.get(world, x, y + 1, z))) return;
            CaveTerrain.set(world, x, y, z, CaveBlocks.smallDripleaf, facing);
            CaveTerrain.set(world, x, y + 1, z, CaveBlocks.smallDripleaf, facing | BlockSmallDripleaf.UPPER);
            return;
        }
        int stem = random.nextInt(3) < 2 ? random.nextInt(5) : 0;
        int free = 0;
        while (free <= stem && CaveTerrain.isAirOrWater(CaveTerrain.get(world, x, y + free, z))) free++;
        if (free == 0) return;
        for (int i = 0; i < free - 1; i++) CaveTerrain.set(world, x, y + i, z, CaveBlocks.bigDripleafStem, facing);
        CaveTerrain.set(world, x, y + free - 1, z, CaveBlocks.bigDripleaf, facing);
    }

    /** {@code cave_vine} and the shorter {@code cave_vine_in_moss}. */
    static void vine(World world, Random random, int x, int y, int z, boolean inMoss) {
        Block above = CaveTerrain.get(world, x, y + 1, z);
        if (above == null || !above.isOpaqueCube()) return;
        int length;
        if (inMoss) {
            length = random.nextInt(6) < 5 ? random.nextInt(4) : 1 + random.nextInt(7);
        } else {
            int pick = random.nextInt(15);
            length = pick < 2 ? random.nextInt(20) : pick < 5 ? random.nextInt(3) : random.nextInt(7);
        }
        for (int i = 0; i <= length && CaveTerrain.isAir(CaveTerrain.get(world, x, y - i, z)); i++) {
            CaveTerrain.set(world, x, y - i, z, CaveBlocks.caveVines, BlockCaveVines.generatedMeta(random));
        }
    }

    static void sporeBlossom(World world, int x, int y, int z) {
        Block above = CaveTerrain.get(world, x, y + 1, z);
        if (above != null && above.isOpaqueCube() && CaveTerrain.isAir(CaveTerrain.get(world, x, y, z))) {
            CaveTerrain.set(world, x, y, z, CaveBlocks.sporeBlossom, 0);
        }
    }

    static void ordinaryVine(World world, int x, int y, int z) {
        if (!CaveTerrain.isAir(CaveTerrain.get(world, x, y, z))) return;
        if (isFull(world, x, y + 1, z)) CaveTerrain.set(world, x, y, z, Blocks.vine, 0);
        else if (isFull(world, x, y, z - 1)) CaveTerrain.set(world, x, y, z, Blocks.vine, 4);
        else if (isFull(world, x, y, z + 1)) CaveTerrain.set(world, x, y, z, Blocks.vine, 1);
        else if (isFull(world, x - 1, y, z)) CaveTerrain.set(world, x, y, z, Blocks.vine, 2);
        else if (isFull(world, x + 1, y, z)) CaveTerrain.set(world, x, y, z, Blocks.vine, 8);
    }

    private static boolean isFull(World world, int x, int y, int z) {
        Block block = CaveTerrain.get(world, x, y, z);
        return block != null && block.isOpaqueCube();
    }

    /** {@code rooted_azalea_tree}: a tree on the surface whose roots lead down to the cave. */
    static void rootedTree(World world, Random random, int x, int y, int z) {
        if (!CaveTerrain.isAir(CaveTerrain.get(world, x, y, z))) return;
        // Huge mushrooms are the only trees of mushroom land.
        if (BiomeDictionary.isBiomeOfType(world.getBiomeGenForCoords(x, z), BiomeDictionary.Type.MUSHROOM)) return;
        int top = -1;
        for (int i = 1; i <= 100 && y + i <= world.getHeightValue(x, z) + 1; i++) {
            if (canHoldTree(world, x, y + i, z) && WorldGenAzaleaTree.generate(world, random, x, y + i, z)) {
                top = y + i;
                break;
            }
        }
        if (top < 0) return;
        for (int py = y; py < top; py++) {
            for (int i = 0; i < 20; i++) {
                int px = x + random.nextInt(3) - random.nextInt(3);
                int pz = z + random.nextInt(3) - random.nextInt(3);
                if (CaveTerrain.isAzaleaRootReplaceable(world, px, py, pz)) {
                    CaveTerrain.set(world, px, py, pz, CaveBlocks.rootedDirt, 0);
                }
            }
        }
        for (int i = 0; i < 20; i++) {
            int px = x + random.nextInt(3) - random.nextInt(3);
            int py = y + random.nextInt(2) - random.nextInt(2);
            int pz = z + random.nextInt(3) - random.nextInt(3);
            if (CaveTerrain.isAir(CaveTerrain.get(world, px, py, pz)) && isFull(world, px, py + 1, pz)) {
                CaveTerrain.set(world, px, py, pz, CaveBlocks.hangingRoots, 0);
            }
        }
    }

    private static boolean canHoldTree(World world, int x, int y, int z) {
        if (!WorldGenAzaleaTree.isFree(CaveTerrain.get(world, x, y, z))) return false;
        Block ground = CaveTerrain.get(world, x, y - 1, z);
        if (ground == Blocks.clay || ground == Blocks.gravel
            || ground == null
            || !ground.isOpaqueCube()
            || CaveTerrain.isBaseStone(world, x, y - 1, z)
            || !CaveTerrain.isAzaleaRootReplaceable(world, x, y - 1, z)) return false;
        for (int i = 1; i <= 3; i++) {
            Block block = CaveTerrain.get(world, x, y + i, z);
            if (!CaveTerrain.isAir(block) && !(CaveTerrain.isWater(block) && i < 3)) return false;
        }
        return true;
    }

    /** Lava pool with a rim of magma. */
    static void lavaPool(World world, Random random, int x, int y, int z, Block magma) {
        patch(world, random, x, y, z, Patch.LAVA_POOL);
        if (magma == null) return;
        for (int i = 0; i < 40; i++) {
            int px = x + random.nextInt(13) - 6;
            int py = y - random.nextInt(4);
            int pz = z + random.nextInt(13) - 6;
            if (CaveTerrain.get(world, px, py, pz) != CaveBlocks.scorchedStone) continue;
            for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
                if (CaveTerrain
                    .isLava(CaveTerrain.get(world, px + side.offsetX, py + side.offsetY, pz + side.offsetZ))) {
                    CaveTerrain.set(world, px, py, pz, magma, 0);
                    break;
                }
            }
        }
    }
}
