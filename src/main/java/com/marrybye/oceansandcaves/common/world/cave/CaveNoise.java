package com.marrybye.oceansandcaves.common.world.cave;

import java.util.Random;

import net.minecraft.util.MathHelper;

/** 26.4 {@code NormalNoise}: two stacks of Perlin octaves, the second one slightly stretched. */
final class CaveNoise {

    private static final double INPUT_FACTOR = 1.0181268882175227D;
    private static final double PERLIN_DEVIATION = 0.2702247831245211D;
    private static final double TARGET_DEVIATION = 1.0D / 3.0D;

    private final Perlin[] first;
    private final Perlin[] second;
    private final double[] frequencies;
    private final double[] amplitudes;

    /** @param modifiers amplitude of every octave, starting at {@code baseOctave}; 0 leaves an octave out */
    CaveNoise(long seed, String name, int baseOctave, double baseAmplitude, double... modifiers) {
        Random random = new Random(seed ^ name.hashCode() * 341873128712L);
        int octaves = modifiers.length;
        this.first = new Perlin[octaves];
        this.second = new Perlin[octaves];
        this.frequencies = new double[octaves];
        this.amplitudes = new double[octaves];
        double frequency = Math.pow(2.0D, baseOctave);
        double amplitude = baseAmplitude * (Math.pow(2.0D, octaves - 1) / (Math.pow(2.0D, octaves) - 1.0D));
        double sum = 0.0D;
        double variance = 0.0D;
        for (int i = 0; i < octaves; i++) {
            double value = amplitude * modifiers[i];
            if (value != 0.0D) {
                this.first[i] = new Perlin(random);
                this.second[i] = new Perlin(random);
            }
            this.frequencies[i] = frequency;
            this.amplitudes[i] = value;
            sum += value;
            variance += PERLIN_DEVIATION * value * PERLIN_DEVIATION * value;
            frequency *= 2.0D;
            amplitude *= 0.5D;
        }
        double normalization = sum * TARGET_DEVIATION / Math.sqrt(variance * 2.0D);
        for (int i = 0; i < octaves; i++) this.amplitudes[i] *= normalization;
    }

    double get(double x, double y, double z) {
        double value = 0.0D;
        for (int i = 0; i < this.first.length; i++) {
            if (this.first[i] == null) continue;
            double frequency = this.frequencies[i];
            double stretched = frequency * INPUT_FACTOR;
            value += this.amplitudes[i] * (this.first[i].get(x * frequency, y * frequency, z * frequency)
                + this.second[i].get(x * stretched, y * stretched, z * stretched));
        }
        return value;
    }

    /** 26.4 {@code PerlinNoise}. */
    private static final class Perlin {

        private static final int[] GRADIENT_X = { 1, -1, 1, -1, 1, -1, 1, -1, 0, 0, 0, 0, 1, 0, -1, 0 };
        private static final int[] GRADIENT_Y = { 1, 1, -1, -1, 0, 0, 0, 0, 1, -1, 1, -1, 1, -1, 1, -1 };
        private static final int[] GRADIENT_Z = { 0, 0, 0, 0, 1, 1, -1, -1, 1, 1, -1, -1, 0, 1, 0, -1 };

        private final int[] permutations = new int[256];
        private final double offsetX;
        private final double offsetY;
        private final double offsetZ;

        Perlin(Random random) {
            this.offsetX = random.nextDouble() * 256.0D;
            this.offsetY = random.nextDouble() * 256.0D;
            this.offsetZ = random.nextDouble() * 256.0D;
            for (int i = 0; i < 256; i++) this.permutations[i] = i;
            for (int i = 0; i < 256; i++) {
                int other = i + random.nextInt(256 - i);
                int swap = this.permutations[i];
                this.permutations[i] = this.permutations[other];
                this.permutations[other] = swap;
            }
        }

        double get(double x, double y, double z) {
            x += this.offsetX;
            y += this.offsetY;
            z += this.offsetZ;
            int floorX = MathHelper.floor_double(x);
            int floorY = MathHelper.floor_double(y);
            int floorZ = MathHelper.floor_double(z);
            double dx = x - floorX;
            double dy = y - floorY;
            double dz = z - floorZ;
            int x0 = permute(floorX);
            int x1 = permute(floorX + 1);
            int xy00 = permute(x0 + floorY);
            int xy01 = permute(x0 + floorY + 1);
            int xy10 = permute(x1 + floorY);
            int xy11 = permute(x1 + floorY + 1);
            double sx = smooth(dx);
            double sy = smooth(dy);
            double front = lerp(
                sy,
                lerp(sx, dot(xy00 + floorZ, dx, dy, dz), dot(xy10 + floorZ, dx - 1.0D, dy, dz)),
                lerp(sx, dot(xy01 + floorZ, dx, dy - 1.0D, dz), dot(xy11 + floorZ, dx - 1.0D, dy - 1.0D, dz)));
            double back = lerp(
                sy,
                lerp(sx, dot(xy00 + floorZ + 1, dx, dy, dz - 1.0D), dot(xy10 + floorZ + 1, dx - 1.0D, dy, dz - 1.0D)),
                lerp(
                    sx,
                    dot(xy01 + floorZ + 1, dx, dy - 1.0D, dz - 1.0D),
                    dot(xy11 + floorZ + 1, dx - 1.0D, dy - 1.0D, dz - 1.0D)));
            return lerp(smooth(dz), front, back);
        }

        private double dot(int index, double x, double y, double z) {
            int gradient = permute(index) & 15;
            return GRADIENT_X[gradient] * x + GRADIENT_Y[gradient] * y + GRADIENT_Z[gradient] * z;
        }

        private int permute(int index) {
            return this.permutations[index & 255];
        }

        private static double lerp(double alpha, double from, double to) {
            return from + alpha * (to - from);
        }

        private static double smooth(double value) {
            return value * value * value * (value * (value * 6.0D - 15.0D) + 10.0D);
        }
    }
}
