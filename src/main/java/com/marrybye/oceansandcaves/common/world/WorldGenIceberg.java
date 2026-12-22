package com.marrybye.oceansandcaves.common.world;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

import com.marrybye.oceansandcaves.common.block.ModBlocks;

/**
 * The 26.4 frozen ocean features {@code iceberg_packed}, {@code iceberg_blue} and {@code blue_ice}. An iceberg reaches
 * at most 11 blocks from its centre and the centre stays near the corner shared by the four chunks that are loaded
 * during population, so it is always placed whole and never loads another chunk.
 */
public final class WorldGenIceberg {

    private final World world;
    private final Random random;
    private final int originX;
    private final int originY;
    private final int originZ;
    private final Block mainBlock;

    private WorldGenIceberg(World world, Random random, int originX, int originY, int originZ, Block mainBlock) {
        this.world = world;
        this.random = random;
        this.originX = originX;
        this.originY = originY;
        this.originZ = originZ;
        this.mainBlock = mainBlock;
    }

    public static void generate(World world, Random random, int chunkX, int chunkZ) {
        if (random.nextInt(16) == 0) tryPlace(world, random, chunkX, chunkZ, Blocks.packed_ice);
        if (random.nextInt(200) == 0) tryPlace(world, random, chunkX, chunkZ, ModBlocks.blueIce);
        int count = random.nextInt(20);
        for (int i = 0; i < count; i++) {
            placeBlueIce(
                world,
                random,
                chunkX * 16 + 8 + random.nextInt(16),
                30 + random.nextInt(32),
                chunkZ * 16 + 8 + random.nextInt(16));
        }
    }

    private static boolean isFrozenOcean(World world, int x, int z) {
        BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
        return AquaBiomes.isOcean(biome) && AquaBiomes.isFrozen(biome, world.getSeed(), x, z);
    }

    private static void tryPlace(World world, Random random, int chunkX, int chunkZ, Block mainBlock) {
        int x = chunkX * 16 + 11 + random.nextInt(10);
        int z = chunkZ * 16 + 11 + random.nextInt(10);
        if (!isFrozenOcean(world, x, z)) return;
        new WorldGenIceberg(world, random, x, OceanBlockPlacer.seaLevel(world), z, mainBlock).place();
    }

    /** 26.4 {@code BlueIceFeature}: a vein that grows from packed ice touching the water. */
    private static void placeBlueIce(World world, Random random, int x, int y, int z) {
        if (y > OceanBlockPlacer.seaLevel(world) - 1 || !isFrozenOcean(world, x, z)) return;
        if (!OceanBlockPlacer.isWaterLoaded(world, x, y, z) && !OceanBlockPlacer.isWaterLoaded(world, x, y - 1, z)) {
            return;
        }
        if (!isTouching(world, x, y, z, Blocks.packed_ice, false)) return;
        OceanBlockPlacer.setBlockFast(world, x, y, z, ModBlocks.blueIce, 0);
        for (int i = 0; i < 200; i++) {
            int yOff = random.nextInt(5) - random.nextInt(6);
            int spread = yOff < 2 ? 3 + yOff / 2 : 3;
            if (spread < 1) continue;
            int px = x + random.nextInt(spread) - random.nextInt(spread);
            int py = y + yOff;
            int pz = z + random.nextInt(spread) - random.nextInt(spread);
            Block block = OceanBlockPlacer.getBlockLoaded(world, px, py, pz);
            if (block != Blocks.air && block != Blocks.packed_ice
                && block != Blocks.ice
                && block != Blocks.water
                && block != Blocks.flowing_water) continue;
            if (isTouching(world, px, py, pz, ModBlocks.blueIce, true)) {
                OceanBlockPlacer.setBlockFast(world, px, py, pz, ModBlocks.blueIce, 0);
            }
        }
    }

    private static boolean isTouching(World world, int x, int y, int z, Block block, boolean below) {
        return OceanBlockPlacer.getBlockLoaded(world, x, y + 1, z) == block
            || OceanBlockPlacer.getBlockLoaded(world, x + 1, y, z) == block
            || OceanBlockPlacer.getBlockLoaded(world, x - 1, y, z) == block
            || OceanBlockPlacer.getBlockLoaded(world, x, y, z + 1) == block
            || OceanBlockPlacer.getBlockLoaded(world, x, y, z - 1) == block
            || below && OceanBlockPlacer.getBlockLoaded(world, x, y - 1, z) == block;
    }

    private void place() {
        boolean snowOnTop = this.random.nextDouble() > 0.7D;
        double angle = this.random.nextDouble() * 2.0D * Math.PI;
        int ellipseA = 11 - this.random.nextInt(5);
        int ellipseC = 3 + this.random.nextInt(3);
        boolean isEllipse = this.random.nextDouble() > 0.7D;
        int overWaterHeight = isEllipse ? this.random.nextInt(6) + 6 : this.random.nextInt(15) + 3;
        if (!isEllipse && this.random.nextDouble() > 0.9D) {
            overWaterHeight += this.random.nextInt(19) + 7;
        }
        int underWaterHeight = Math.min(overWaterHeight + this.random.nextInt(11), 18);
        int width = Math.min(overWaterHeight + this.random.nextInt(7) - this.random.nextInt(5), 11);
        int a = isEllipse ? ellipseA : 11;

        for (int xo = -a; xo < a; xo++) {
            for (int zo = -a; zo < a; zo++) {
                for (int yOff = 0; yOff < overWaterHeight; yOff++) {
                    int radius = isEllipse ? radiusEllipse(yOff, overWaterHeight, width)
                        : radiusRound(yOff, overWaterHeight, width);
                    if (isEllipse || xo < radius) {
                        placeBlock(overWaterHeight, xo, yOff, zo, radius, a, isEllipse, ellipseC, angle, snowOnTop);
                    }
                }
            }
        }

        smooth(isEllipse ? ellipseA : width / 2, overWaterHeight);

        for (int xo = -a; xo < a; xo++) {
            for (int zo = -a; zo < a; zo++) {
                for (int yOff = -1; yOff > -underWaterHeight; yOff--) {
                    int newA = isEllipse
                        ? MathHelper.ceiling_float_int(a * (1.0F - yOff * yOff / (underWaterHeight * 8.0F)))
                        : a;
                    int radius = radiusSteep(-yOff, underWaterHeight, width);
                    if (xo < radius) {
                        placeBlock(underWaterHeight, xo, yOff, zo, radius, newA, isEllipse, ellipseC, angle, snowOnTop);
                    }
                }
            }
        }

        if (this.random.nextDouble() > (isEllipse ? 0.1D : 0.7D)) {
            cutOut(width, overWaterHeight, isEllipse, ellipseA, angle, ellipseC);
        }
    }

    private void placeBlock(int height, int xo, int yOff, int zo, int radius, int a, boolean isEllipse, int ellipseC,
        double angle, boolean snowOnTop) {
        double distance = isEllipse ? distanceEllipse(xo, zo, 0, 0, a, taperedC(yOff, height, ellipseC), angle)
            : distanceCircle(xo, zo, radius);
        if (distance >= 0.0D) return;
        double edge = isEllipse ? -0.5D : -6 - this.random.nextInt(3);
        if (distance > edge && this.random.nextDouble() > 0.9D) return;

        Block block = get(xo, yOff, zo);
        boolean water = block == Blocks.water || block == Blocks.flowing_water;
        if (!water && block != Blocks.air && block != Blocks.snow && block != Blocks.snow_layer && block != Blocks.ice)
            return;
        boolean randomness = !isEllipse || this.random.nextDouble() > 0.05D;
        int heightLeft = height - yOff;
        if (snowOnTop && !water
            && heightLeft <= this.random.nextInt(Math.max(1, height / (isEllipse ? 3 : 2))) + height * 0.6D
            && randomness) {
            set(xo, yOff, zo, Blocks.snow);
        } else {
            set(xo, yOff, zo, this.mainBlock);
        }
    }

    /** Removes floating pieces and single columns that stick out of the visible part. */
    private void smooth(int a, int height) {
        for (int xo = -a; xo <= a; xo++) {
            for (int zo = -a; zo <= a; zo++) {
                for (int yOff = 0; yOff <= height; yOff++) {
                    Block block = get(xo, yOff, zo);
                    boolean iceberg = isIceberg(block);
                    if (!iceberg && block != Blocks.snow_layer) continue;
                    if (get(xo, yOff - 1, zo) == Blocks.air) {
                        set(xo, yOff, zo, Blocks.air);
                        set(xo, yOff + 1, zo, Blocks.air);
                    } else if (iceberg) {
                        int open = 0;
                        if (!isIceberg(get(xo - 1, yOff, zo))) open++;
                        if (!isIceberg(get(xo + 1, yOff, zo))) open++;
                        if (!isIceberg(get(xo, yOff, zo - 1))) open++;
                        if (!isIceberg(get(xo, yOff, zo + 1))) open++;
                        if (open >= 3) set(xo, yOff, zo, Blocks.air);
                    }
                }
            }
        }
    }

    private void cutOut(int width, int height, boolean isEllipse, int ellipseA, double shapeAngle, int ellipseC) {
        int signX = this.random.nextBoolean() ? -1 : 1;
        int signZ = this.random.nextBoolean() ? -1 : 1;
        int xOff = cutOutOffset(width);
        int zOff = cutOutOffset(width);
        if (isEllipse) xOff = zOff = this.random.nextInt(Math.max(ellipseA - 5, 1));
        double angle = isEllipse ? shapeAngle + Math.PI / 2.0D : this.random.nextDouble() * 2.0D * Math.PI;

        for (int yOff = 0; yOff < height - 3; yOff++) {
            carve(radiusRound(yOff, height, width), yOff, angle, signX * xOff, signZ * zOff, ellipseA, ellipseC);
        }
        for (int yOff = -1; yOff > -height + this.random.nextInt(5); yOff--) {
            carve(radiusSteep(-yOff, height, width), yOff, angle, signX * xOff, signZ * zOff, ellipseA, ellipseC);
        }
    }

    private int cutOutOffset(int width) {
        int offset = this.random.nextInt(Math.max(width / 2 - 2, 1));
        if (this.random.nextBoolean()) {
            offset = width / 2 + 1 - this.random.nextInt(Math.max(width - width / 2 - 1, 1));
        }
        return offset;
    }

    private void carve(int radius, int yOff, double angle, int centerX, int centerZ, int ellipseA, int ellipseC) {
        int a = radius + 1 + ellipseA / 3;
        int c = Math.min(radius - 3, 3) + ellipseC / 2 - 1;
        for (int xo = -a; xo < a; xo++) {
            for (int zo = -a; zo < a; zo++) {
                if (distanceEllipse(xo, zo, centerX, centerZ, a, c, angle) >= 0.0D) continue;
                if (!isIceberg(get(xo, yOff, zo))) continue;
                if (yOff < 0) {
                    set(xo, yOff, zo, Blocks.water);
                } else {
                    set(xo, yOff, zo, Blocks.air);
                    if (get(xo, yOff + 1, zo) == Blocks.snow_layer) set(xo, yOff + 1, zo, Blocks.air);
                }
            }
        }
    }

    private Block get(int xo, int yOff, int zo) {
        return OceanBlockPlacer.getBlockLoaded(this.world, this.originX + xo, this.originY + yOff, this.originZ + zo);
    }

    private void set(int xo, int yOff, int zo, Block block) {
        OceanBlockPlacer.setBlockFast(this.world, this.originX + xo, this.originY + yOff, this.originZ + zo, block, 0);
    }

    private static boolean isIceberg(Block block) {
        return block == Blocks.packed_ice || block == Blocks.snow || block == ModBlocks.blueIce;
    }

    private static int taperedC(int yOff, int height, int ellipseC) {
        return yOff > 0 && height - yOff <= 3 ? ellipseC - (4 - (height - yOff)) : ellipseC;
    }

    private double distanceCircle(int xo, int zo, int radius) {
        float off = 10.0F * MathHelper.clamp_float(this.random.nextFloat(), 0.2F, 0.8F) / radius;
        return off + xo * xo + zo * zo - radius * radius;
    }

    private static double distanceEllipse(int xo, int zo, int centerX, int centerZ, int a, int c, double angle) {
        double dx = xo - centerX;
        double dz = zo - centerZ;
        double along = (dx * Math.cos(angle) - dz * Math.sin(angle)) / a;
        double across = (dx * Math.sin(angle) + dz * Math.cos(angle)) / c;
        return along * along + across * across - 1.0D;
    }

    private int radiusRound(int yOff, int height, int width) {
        float k = 3.5F - this.random.nextFloat();
        float scale = (1.0F - yOff * yOff / (height * k)) * width;
        if (height > 15 + this.random.nextInt(5)) {
            int adjusted = yOff < 3 + this.random.nextInt(6) ? yOff / 2 : yOff;
            scale = (1.0F - adjusted / (height * k * 0.4F)) * width;
        }
        return MathHelper.ceiling_float_int(scale / 2.0F);
    }

    private static int radiusEllipse(int yOff, int height, int width) {
        return MathHelper.ceiling_float_int((1.0F - (float) (yOff * yOff) / height) * width / 2.0F);
    }

    private int radiusSteep(int yOff, int height, int width) {
        float k = 1.0F + this.random.nextFloat() / 2.0F;
        return MathHelper.ceiling_float_int((1.0F - yOff / (height * k)) * width / 2.0F);
    }
}
