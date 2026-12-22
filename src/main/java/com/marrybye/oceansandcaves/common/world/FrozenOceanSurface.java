package com.marrybye.oceansandcaves.common.world;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.NoiseGeneratorPerlin;

/**
 * The ice peaks of the frozen oceans, after 26.4 {@code SurfaceExtensions.extendFrozenOcean}: three noises raise whole
 * fields of packed ice up to 74 blocks above the water and just as far below it. Depends only on the world seed and
 * the coordinates.
 */
public final class FrozenOceanSurface {

    /** 26.4 {@code Biome.FROZEN_TEMPERATURE_NOISE} and {@code BIOME_INFO_NOISE}; both have fixed seeds there too. */
    private static final NoiseGeneratorPerlin FROZEN_TEMPERATURE = new NoiseGeneratorPerlin(new Random(3456L), 3);
    private static final NoiseGeneratorPerlin BIOME_INFO = new NoiseGeneratorPerlin(new Random(2345L), 1);

    private static FrozenOceanSurface instance;

    private final long seed;
    private final NormalNoise pillar;
    private final NormalNoise pillarRoof;
    private final NormalNoise surface;

    private interface Column {

        Block get(int y);

        void set(int y, Block block);
    }

    private FrozenOceanSurface(long seed) {
        this.seed = seed;
        this.pillar = new NormalNoise(new Random(seed ^ 0x6963655F70696C6CL), -6, 4, 0.9395D);
        this.pillarRoof = new NormalNoise(new Random(seed ^ 0x6963655F726F6F66L), -3, 1, 0.9554D);
        this.surface = new NormalNoise(new Random(seed ^ 0x6963655F73757266L), -6, 3, 0.9382D);
    }

    private static synchronized FrozenOceanSurface get(World world) {
        long seed = world.getSeed();
        if (instance == null || instance.seed != seed) instance = new FrozenOceanSurface(seed);
        return instance;
    }

    /** 26.4 {@code TemperatureModifier.FROZEN}: patches of a frozen ocean that are warm enough to stay open water. */
    public static boolean isOpenWater(int x, int z) {
        // func_151601_a weighs its octaves 1, 2 and 4, which is the normalised modern noise times 7, as used there.
        double frozen = FROZEN_TEMPERATURE.func_151601_a(x * 0.05D, z * 0.05D);
        return frozen + BIOME_INFO.func_151601_a(x * 0.2D, z * 0.2D) < 0.3D
            && BIOME_INFO.func_151601_a(x * 0.09D, z * 0.09D) < 0.8D;
    }

    /** Terrain stage: extends one column of the block array of a chunk that is being generated. */
    static void extendTerrain(World world, final Block[] blocks, final byte[] metadata, int x, int z, boolean deep) {
        final int height = blocks.length / 256;
        final int column = ((x & 15) * 16 + (z & 15)) * height;
        FrozenOceanSurface surface = get(world);
        double top = surface.peak(x, z, deep);
        if (top <= 2.0D) return;
        surface.extend(new Column() {

            @Override
            public Block get(int y) {
                return blocks[column + y];
            }

            @Override
            public void set(int y, Block block) {
                blocks[column + y] = block;
                metadata[column + y] = 0;
            }
        }, x, z, top, OceanBlockPlacer.seaLevel(world), height - 1);
    }

    /**
     * Population stage: raises the peaks in a chunk whose generator placed the frozen ocean biome but did not build
     * the surface through {@link BiomeGenAquaOcean#genTerrainBlocks}.
     */
    static void ensureExtended(final World world, int chunkX, int chunkZ) {
        final Chunk chunk = world.getChunkFromChunkCoords(chunkX, chunkZ);
        byte[] biomes = chunk.getBiomeArray();
        FrozenOceanSurface surface = null;
        double[] peaks = null;
        int seaLevel = OceanBlockPlacer.seaLevel(world);
        int expected = 0;
        int present = 0;
        for (int i = 0; i < 256; i++) {
            BiomeGenBase biome = BiomeGenBase.getBiome(biomes[i] & 255);
            if (biome == null || biome != AquaBiomes.frozenOcean && biome != AquaBiomes.deepFrozenOcean) continue;
            if (surface == null) {
                surface = get(world);
                peaks = new double[256];
            }
            peaks[i] = surface
                .peak(chunkX * 16 + (i & 15), chunkZ * 16 + (i >> 4), biome == AquaBiomes.deepFrozenOcean);
            if (peaks[i] <= 2.0D) continue;
            Block block = chunk.getBlock(i & 15, seaLevel - 3, i >> 4);
            if (block == Blocks.packed_ice) {
                present++;
                expected++;
            } else if (isWater(block)) {
                expected++;
            }
        }
        // The terrain stage turns 85% of these cells into ice, an iceberg from a neighbour chunk only a few of them.
        if (present * 2 >= expected) return;
        for (int i = 0; i < 256; i++) {
            if (peaks[i] <= 2.0D) continue;
            final int x = chunkX * 16 + (i & 15);
            final int z = chunkZ * 16 + (i >> 4);
            surface.extend(new Column() {

                @Override
                public Block get(int y) {
                    return chunk.getBlock(x & 15, y, z & 15);
                }

                @Override
                public void set(int y, Block block) {
                    OceanBlockPlacer.setBlockFast(world, x, y, z, block, 0);
                }
            }, x, z, peaks[i], seaLevel, 254);
        }
    }

    /** Height of the ice above sea level; nothing is built where it is 2 or less. */
    private double peak(int x, int z, boolean deep) {
        double iceberg = Math
            .min(Math.abs(this.surface.get(x, z) * 8.25D), this.pillar.get(x * 1.28D, z * 1.28D) * 15.0D);
        if (iceberg <= 1.8D) return 0.0D;
        double roof = Math.abs(this.pillarRoof.get(x * 1.17D, z * 1.17D) * 1.5D);
        double top = Math.min(iceberg * iceberg * 1.2D, Math.ceil(roof * 40.0D) + 14.0D);
        // The deep frozen ocean has a temperature of 0.5, so its icebergs are always slightly melted.
        return deep || isOpenWater(x, z) ? top - 2.0D : top;
    }

    private void extend(Column column, int x, int z, double peak, int seaLevel, int maxY) {
        int bottom = (int) (seaLevel - peak - 7.0D);
        int top = (int) (peak + seaLevel);
        Random random = new Random(x * 3129871L ^ z * 116129781L ^ this.seed);
        random.nextInt();
        int maxSnowDepth = 2 + random.nextInt(4);
        int minSnowHeight = seaLevel + 18 + random.nextInt(10);
        int snowDepth = 0;
        for (int y = Math.min(maxY, top + 1); y > Math.max(0, bottom); y--) {
            Block block = column.get(y);
            boolean air = block == null || block == Blocks.air || block == Blocks.snow_layer;
            // The surface may already be frozen when the column is extended during population.
            boolean water = !air && isWater(block);
            // Caves below the sea floor stay as they are.
            if (!air && !water && y < seaLevel) return;
            if (air && y < top && random.nextDouble() > 0.01D || water && y < seaLevel && random.nextDouble() > 0.15D) {
                if (snowDepth <= maxSnowDepth && y > minSnowHeight) {
                    column.set(y, Blocks.snow);
                    snowDepth++;
                } else {
                    column.set(y, Blocks.packed_ice);
                }
            }
        }
    }

    private static boolean isWater(Block block) {
        return block == Blocks.water || block == Blocks.flowing_water || block == Blocks.ice;
    }

    /** 26.4 {@code NormalNoise} at y = 0: two stacks of Perlin octaves, the second one slightly stretched. */
    private static final class NormalNoise {

        private static final double INPUT_FACTOR = 1.0181268882175227D;
        private static final double PERLIN_DEVIATION = 0.2702247831245211D;
        private static final double TARGET_DEVIATION = 1.0D / 3.0D;

        private final PerlinNoise[] first;
        private final PerlinNoise[] second;
        private final double[] frequencies;
        private final double[] amplitudes;

        NormalNoise(Random random, int baseOctave, int octaves, double baseAmplitude) {
            this.first = new PerlinNoise[octaves];
            this.second = new PerlinNoise[octaves];
            this.frequencies = new double[octaves];
            this.amplitudes = new double[octaves];
            double frequency = Math.pow(2.0D, baseOctave);
            double amplitude = baseAmplitude * (Math.pow(2.0D, octaves - 1) / (Math.pow(2.0D, octaves) - 1.0D));
            double sum = 0.0D;
            double variance = 0.0D;
            for (int i = 0; i < octaves; i++) {
                this.first[i] = new PerlinNoise(random);
                this.second[i] = new PerlinNoise(random);
                this.frequencies[i] = frequency;
                this.amplitudes[i] = amplitude;
                sum += amplitude;
                variance += PERLIN_DEVIATION * amplitude * PERLIN_DEVIATION * amplitude;
                frequency *= 2.0D;
                amplitude *= 0.5D;
            }
            double normalization = sum * TARGET_DEVIATION / Math.sqrt(variance * 2.0D);
            for (int i = 0; i < octaves; i++) this.amplitudes[i] *= normalization;
        }

        double get(double x, double z) {
            double value = 0.0D;
            for (int i = 0; i < this.first.length; i++) {
                double frequency = this.frequencies[i];
                value += this.amplitudes[i] * (this.first[i].get(x * frequency, z * frequency)
                    + this.second[i].get(x * INPUT_FACTOR * frequency, z * INPUT_FACTOR * frequency));
            }
            return value;
        }
    }

    /** 26.4 {@code PerlinNoise} at y = 0. */
    private static final class PerlinNoise {

        private static final int[][] GRADIENT = { { 1, 1, 0 }, { -1, 1, 0 }, { 1, -1, 0 }, { -1, -1, 0 }, { 1, 0, 1 },
            { -1, 0, 1 }, { 1, 0, -1 }, { -1, 0, -1 }, { 0, 1, 1 }, { 0, -1, 1 }, { 0, 1, -1 }, { 0, -1, -1 },
            { 1, 1, 0 }, { 0, -1, 1 }, { -1, 1, 0 }, { 0, -1, -1 } };

        private final int[] permutations = new int[256];
        private final double offsetX;
        private final double offsetY;
        private final double offsetZ;

        PerlinNoise(Random random) {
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

        double get(double x, double z) {
            x += this.offsetX;
            z += this.offsetZ;
            int floorX = MathHelper.floor_double(x);
            int floorY = MathHelper.floor_double(this.offsetY);
            int floorZ = MathHelper.floor_double(z);
            double dx = x - floorX;
            double dy = this.offsetY - floorY;
            double dz = z - floorZ;
            double sx = smooth(dx);
            double sy = smooth(dy);
            double result = 0.0D;
            for (int corner = 0; corner < 8; corner++) {
                int cx = corner & 1;
                int cy = corner >> 1 & 1;
                int cz = corner >> 2;
                int hash = permute(permute(permute(floorX + cx) + floorY + cy) + floorZ + cz);
                int[] gradient = GRADIENT[hash & 15];
                double dot = gradient[0] * (dx - cx) + gradient[1] * (dy - cy) + gradient[2] * (dz - cz);
                double weight = (cx == 0 ? 1.0D - sx : sx) * (cy == 0 ? 1.0D - sy : sy);
                double sz = smooth(dz);
                result += dot * weight * (cz == 0 ? 1.0D - sz : sz);
            }
            return result;
        }

        private int permute(int index) {
            return this.permutations[index & 255];
        }

        private static double smooth(double value) {
            return value * value * value * (value * (value * 6.0D - 15.0D) + 10.0D);
        }
    }
}
