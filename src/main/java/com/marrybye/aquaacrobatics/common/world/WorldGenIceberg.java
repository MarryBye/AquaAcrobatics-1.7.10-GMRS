package com.marrybye.aquaacrobatics.common.world;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

import com.marrybye.aquaacrobatics.common.block.ModBlocks;

/**
 * Generates 26.4 style frozen ocean icebergs from packed ice, snow blocks and a blue ice core. All block writes are
 * clipped to the current chunk so generating an iceberg never loads or writes neighbouring chunks.
 */
public final class WorldGenIceberg {

    private WorldGenIceberg() {}

    public static void generate(World world, Random random, int chunkX, int chunkZ) {
        if (random.nextFloat() >= 0.08F) return;
        int seaLevel = OceanBlockPlacer.seaLevel(world);
        int baseX = chunkX * 16 + 2 + random.nextInt(12);
        int baseZ = chunkZ * 16 + 2 + random.nextInt(12);

        boolean snowOnTop = random.nextDouble() > 0.7D;
        double shapeAngle = random.nextDouble() * 2.0D * Math.PI;
        int shapeEllipseA = 11 - random.nextInt(5);
        int shapeEllipseC = 3 + random.nextInt(3);
        boolean isEllipse = random.nextDouble() > 0.7D;
        int overWaterHeight = isEllipse ? random.nextInt(6) + 6 : random.nextInt(15) + 3;
        if (!isEllipse && random.nextDouble() > 0.9D) {
            overWaterHeight += random.nextInt(19) + 7;
        }
        int underWaterHeight = Math.min(overWaterHeight + random.nextInt(11), 18);
        int width = Math.min(overWaterHeight + random.nextInt(7) - random.nextInt(5), 11);
        int a = isEllipse ? shapeEllipseA : 11;
        int minX = chunkX * 16;
        int maxX = minX + 15;
        int minZ = chunkZ * 16;
        int maxZ = minZ + 15;
        boolean changed = false;

        for (int xo = -a; xo < a; xo++) {
            int wx = baseX + xo;
            if (wx < minX || wx > maxX) continue;
            for (int zo = -a; zo < a; zo++) {
                int wz = baseZ + zo;
                if (wz < minZ || wz > maxZ) continue;
                for (int yOff = 0; yOff < overWaterHeight; yOff++) {
                    int radius = isEllipse ? heightDependentRadiusEllipse(yOff, overWaterHeight, width)
                        : heightDependentRadiusRound(random, yOff, overWaterHeight, width);
                    if (Math.abs(xo) < radius) {
                        double signedDist = isEllipse
                            ? signedDistanceEllipse(
                                xo,
                                zo,
                                shapeEllipseA,
                                getEllipseC(yOff, overWaterHeight, shapeEllipseC),
                                shapeAngle)
                            : signedDistanceCircle(xo, zo, radius, random);
                        if (signedDist < 0.0D) {
                            double compareVal = isEllipse ? -0.5D : -6 - random.nextInt(3);
                            if (signedDist > compareVal && random.nextDouble() > 0.9D) continue;
                            changed |= placeIcebergBlock(
                                world,
                                baseX + xo,
                                seaLevel + yOff,
                                baseZ + zo,
                                seaLevel,
                                overWaterHeight - yOff,
                                overWaterHeight,
                                isEllipse,
                                snowOnTop,
                                random);
                        }
                    }
                }
                for (int yOff = -1; yOff > -underWaterHeight; yOff--) {
                    int radius = heightDependentRadiusSteep(random, -yOff, underWaterHeight, width);
                    if (Math.abs(xo) < radius) {
                        int newA = isEllipse
                            ? (int) Math.ceil(a * (1.0F - (float) (yOff * yOff) / (underWaterHeight * 8.0F)))
                            : a;
                        double signedDist = isEllipse
                            ? signedDistanceEllipse(
                                xo,
                                zo,
                                newA,
                                getEllipseC(yOff, underWaterHeight, shapeEllipseC),
                                shapeAngle)
                            : signedDistanceCircle(xo, zo, radius, random);
                        if (signedDist < 0.0D) {
                            double compareVal = isEllipse ? -0.5D : -6 - random.nextInt(3);
                            if (signedDist > compareVal && random.nextDouble() > 0.9D) continue;
                            changed |= placeIcebergBlock(
                                world,
                                baseX + xo,
                                seaLevel + yOff,
                                baseZ + zo,
                                seaLevel,
                                underWaterHeight + yOff,
                                underWaterHeight,
                                isEllipse,
                                snowOnTop,
                                random);
                        }
                    }
                }
            }
        }
        if (changed) {
            OceanBlockPlacer.relightChunk(world, chunkX, chunkZ);
        }
    }

    private static boolean placeIcebergBlock(World world, int x, int y, int z, int seaLevel, int heightDiff, int height,
        boolean isEllipse, boolean snowOnTop, Random random) {
        if (y < 1 || y > 254) return false;
        Block state = OceanBlockPlacer.getBlockLoaded(world, x, y, z);
        if (state == null) return false;
        if (state == Blocks.air || state == Blocks.water
            || state == Blocks.flowing_water
            || state == Blocks.ice
            || state == Blocks.snow
            || state == Blocks.snow_layer) {
            boolean randomness = !isEllipse || random.nextDouble() > 0.05D;
            int divisor = isEllipse ? 3 : 2;
            if (snowOnTop && state != Blocks.water
                && state != Blocks.flowing_water
                && heightDiff <= random.nextInt(Math.max(1, height / divisor)) + height * 0.6D
                && randomness) {
                return OceanBlockPlacer.setBlockFast(world, x, y, z, Blocks.snow, 0);
            } else if (ModBlocks.blueIce != null && state == Blocks.water
                && y < seaLevel - 2
                && heightDiff <= height / 4
                && random.nextDouble() < 0.08D) {
                    return OceanBlockPlacer.setBlockFast(world, x, y, z, ModBlocks.blueIce, 0);
                } else {
                    return OceanBlockPlacer.setBlockFast(world, x, y, z, Blocks.packed_ice, 0);
                }
        }
        return false;
    }

    private static int getEllipseC(int yOff, int height, int shapeEllipseC) {
        int c = shapeEllipseC;
        if (yOff > 0 && height - yOff <= 3) {
            c = shapeEllipseC - (4 - (height - yOff));
        }
        return c;
    }

    private static double signedDistanceCircle(int xo, int zo, int radius, Random random) {
        float off = 10.0F * Math.max(0.2F, Math.min(0.8F, random.nextFloat())) / Math.max(1, radius);
        return off + xo * xo + zo * zo - radius * radius;
    }

    private static double signedDistanceEllipse(int xo, int zo, int a, int c, double angle) {
        double xr = xo * Math.cos(angle) - zo * Math.sin(angle);
        double zr = xo * Math.sin(angle) + zo * Math.cos(angle);
        double aScale = (double) a;
        double cScale = (double) c;
        return (xr / aScale) * (xr / aScale) + (zr / cScale) * (zr / cScale) - 1.0D;
    }

    private static int heightDependentRadiusRound(Random random, int yOff, int height, int width) {
        float k = 3.5F - random.nextFloat();
        float scale = (float) ((1.0F - (double) (yOff * yOff) / (Math.max(1, height) * k)) * width);
        if (height > 15 + random.nextInt(5)) {
            int tempYOff = yOff < 3 + random.nextInt(6) ? yOff / 2 : yOff;
            scale = (float) ((1.0F - tempYOff / (Math.max(1, height) * k * 0.4F)) * width);
        }
        return (int) Math.ceil(scale / 2.0F);
    }

    private static int heightDependentRadiusEllipse(int yOff, int height, int width) {
        float scale = (float) ((1.0F - (double) (yOff * yOff) / Math.max(1, height)) * width);
        return (int) Math.ceil(scale / 2.0F);
    }

    private static int heightDependentRadiusSteep(Random random, int yOff, int height, int width) {
        float k = 1.0F + random.nextFloat() / 2.0F;
        float scale = (float) ((1.0F - yOff / (Math.max(1, height) * k)) * width);
        return (int) Math.ceil(scale / 2.0F);
    }
}
