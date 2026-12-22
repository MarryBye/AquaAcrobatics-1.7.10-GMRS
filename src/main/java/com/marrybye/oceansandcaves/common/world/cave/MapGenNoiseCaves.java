package com.marrybye.oceansandcaves.common.world.cave;

import java.util.Arrays;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.MapGenBase;

import com.marrybye.oceansandcaves.common.world.AquaBiomes;
import com.marrybye.oceansandcaves.config.ConfigHandler;

/**
 * Digs the 26.4 noise caves into a finished chunk and then runs the cave generator it wraps, because modern versions
 * keep the old tunnels too. It works for every world type that asks for its caves through Forge's
 * {@code InitMapGenEvent}.
 */
public class MapGenNoiseCaves extends MapGenBase {

    private static final int CELL = 4;
    private static final int CELL_HEIGHT = 8;
    private static final int LAVA_LEVEL = 10;
    /** Rock that stays between a cave and water. */
    private static final int WATER_ROOF = 6;
    private static final int WATER_MARGIN = 4;
    /** Land above this height does not border on a river or an ocean. */
    private static final int HIGH_LAND = 72;
    private static final int NO_LIMIT = 256;
    /** Added openness of the caves in the middle of a sulfur field, in units of the cheese noise. */
    private static final double SULFUR_WIDTH = 0.1D;

    private final MapGenBase original;
    private long seed;
    private CaveDensity density;

    public MapGenNoiseCaves(MapGenBase original) {
        this.original = original;
    }

    @Override
    public void func_151539_a(IChunkProvider provider, World world, int chunkX, int chunkZ, Block[] blocks) {
        if (ConfigHandler.CaveConfig.generateNoiseCaves && world.provider.dimensionId == 0
            && !CaveBiomes.hasOwnCaves(world)) {
            if (this.density == null || this.seed != world.getSeed()) {
                this.seed = world.getSeed();
                this.density = new CaveDensity(this.seed);
            }
            carve(world, chunkX, chunkZ, blocks);
        }
        this.original.func_151539_a(provider, world, chunkX, chunkZ, blocks);
    }

    private void carve(World world, int chunkX, int chunkZ, Block[] blocks) {
        int columnHeight = blocks.length / 256;
        int[] surface = new int[256];
        int[] limit = new int[256];
        Arrays.fill(limit, NO_LIMIT);
        int highest = 0;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int y = columnHeight - 1;
                boolean wet = false;
                Block block;
                while (y > 0 && !isGround(block = blocks[(x << 4 | z) * columnHeight + y])) {
                    wet |= block != null && block.getMaterial() == Material.water;
                    y--;
                }
                surface[x << 4 | z] = y;
                highest = Math.max(highest, y);
                if (wet) keepRoof(limit, null, x, z, y - WATER_ROOF);
            }
        }
        addNeighbourWater(world, chunkX, chunkZ, limit, surface);

        int cells = highest / CELL_HEIGHT + 1;
        double[][] grid = sample(chunkX * 16, chunkZ * 16, cells + 1);
        BiomeGenBase[] biomes = world.getWorldChunkManager()
            .getBiomeGenAt(null, chunkX * 16, chunkZ * 16, 16, 16, true);
        int waterLevel = 63;
        double[] values = new double[8];
        boolean sulfur = CaveBiomes.sulfurField(world, chunkX * 16 + 8, chunkZ * 16 + 8) != null;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int column = x << 4 | z;
                int offset = column * columnHeight;
                boolean surfaceBroken = false;
                boolean open = false;
                BiomeGenBase biome = biomes[z << 4 | x];
                double wider = !sulfur ? 0.0D
                    : SULFUR_WIDTH * CaveDensity
                        .clamp(CaveBiomes.sulfurDepth(world, chunkX * 16 + x, chunkZ * 16 + z) / 24.0D, 0.0D, 1.0D);
                for (int y = surface[column]; y > 0; y--) {
                    Block block = blocks[offset + y];
                    boolean carved = (y >= waterLevel || y <= limit[column]) && canCarve(block)
                        && isCave(grid, cells + 1, values, x, y, z, surface[column], wider);
                    if (carved) {
                        surfaceBroken |= block == biome.topBlock;
                        open = true;
                        blocks[offset + y] = y <= LAVA_LEVEL ? Blocks.lava : null;
                        continue;
                    }
                    // Like the old carver: the floor of an open cave mouth gets the surface block of the biome.
                    if (open && surfaceBroken && block == Blocks.dirt && biome.topBlock == Blocks.grass) {
                        blocks[offset + y] = Blocks.grass;
                        surfaceBroken = false;
                    }
                    open = false;
                }
            }
        }
    }

    /** Noise values on the corners of 4x8x4 cells, the resolution of the 26.4 terrain. */
    private double[][] sample(int startX, int startZ, int levels) {
        int points = 16 / CELL + 1;
        double[][] grid = new double[8][points * points * levels];
        int index = 0;
        for (int gridX = 0; gridX < points; gridX++) {
            for (int gridZ = 0; gridZ < points; gridZ++) {
                for (int level = 0; level < levels; level++, index++) {
                    double x = startX + gridX * CELL;
                    double y = level * CELL_HEIGHT;
                    double z = startZ + gridZ * CELL;
                    grid[0][index] = this.density.cheese(x, y, z);
                    grid[1][index] = this.density.entrances(x, y, z);
                    grid[2][index] = this.density.tunnels(x, y, z);
                    grid[3][index] = this.density.pillars(x, y, z);
                    grid[4][index] = this.density.noodleMask(x, y, z);
                    grid[5][index] = this.density.noodleThickness(x, y, z);
                    grid[6][index] = this.density.noodleRidge(true, x, y, z);
                    grid[7][index] = this.density.noodleRidge(false, x, y, z);
                }
            }
        }
        return grid;
    }

    /** 26.4 {@code final_density}, with the depth below the real surface in place of {@code sloped_cheese}. */
    private static boolean isCave(double[][] grid, int levels, double[] values, int x, int y, int z, int surface,
        double wider) {
        int points = 16 / CELL + 1;
        int base = ((x / CELL) * points + z / CELL) * levels + y / CELL_HEIGHT;
        double dx = (x % CELL) / (double) CELL;
        double dy = (y % CELL_HEIGHT) / (double) CELL_HEIGHT;
        double dz = (z % CELL) / (double) CELL;
        for (int i = 0; i < values.length; i++) {
            double[] noise = grid[i];
            double front = lerp(
                dx,
                lerp(dy, noise[base], noise[base + 1]),
                lerp(dy, noise[base + points * levels], noise[base + points * levels + 1]));
            double back = lerp(
                dx,
                lerp(dy, noise[base + levels], noise[base + levels + 1]),
                lerp(dy, noise[base + points * levels + levels], noise[base + points * levels + levels + 1]));
            values[i] = lerp(dz, front, back);
        }
        double depth = (surface - y + 1) * CaveDensity.SLOPE;
        double density;
        if (depth < CaveDensity.DEEP) {
            density = Math.min(depth, 5.0D * values[1]);
        } else {
            double cheese = values[0] - wider + CaveDensity.clamp(1.5D - 0.64D * depth, 0.0D, 0.5D);
            density = Math.min(Math.min(cheese, values[1]), values[2]);
            // 26.4 cuts thin pillars off before it interpolates, which leaves straight poles on the grid corners.
            if (values[3] >= 0.03D) density = Math.max(density, values[3]);
        }
        // Everything closes towards the bedrock.
        density = lerp(CaveDensity.clamp((y - 4) / 8.0D, 0.0D, 1.0D), 0.1171875D, density);
        if (density < 0.0D) return true;
        return y > 4 && values[4] >= 0.0D
            && values[5] + 1.5D * Math.max(Math.abs(values[6]), Math.abs(values[7])) < 0.0D;
    }

    private static double lerp(double alpha, double from, double to) {
        return from + alpha * (to - from);
    }

    private static boolean isGround(Block block) {
        return block != null && block.getMaterial() != Material.air
            && block.getMaterial() != Material.water
            && block.getMaterial() != Material.ice
            && block.getMaterial() != Material.packedIce
            && block.getMaterial() != Material.snow
            && block.getMaterial() != Material.craftedSnow
            && block.getMaterial() != Material.leaves
            && block.getMaterial() != Material.wood
            && block.getMaterial() != Material.plants;
    }

    private static boolean canCarve(Block block) {
        if (block == null || block == Blocks.bedrock || block.hasTileEntity(0)) return false;
        Material material = block.getMaterial();
        return material == Material.rock || material == Material.ground
            || material == Material.grass
            || material == Material.sand
            || material == Material.clay;
    }

    /** A surface is given for water that is only guessed. Columns of high land do not care about such water. */
    private static void keepRoof(int[] limit, int[] surface, int x, int z, int height) {
        for (int nearX = Math.max(0, x - WATER_MARGIN); nearX <= Math.min(15, x + WATER_MARGIN); nearX++) {
            for (int nearZ = Math.max(0, z - WATER_MARGIN); nearZ <= Math.min(15, z + WATER_MARGIN); nearZ++) {
                int column = nearX << 4 | nearZ;
                if (surface != null && surface[column] > HIGH_LAND) continue;
                limit[column] = Math.min(limit[column], height);
            }
        }
    }

    /**
     * The neighbour chunks do not exist yet, so their water is guessed from their biomes and the usual depth of these.
     */
    private static void addNeighbourWater(World world, int chunkX, int chunkZ, int[] limit, int[] surface) {
        int size = 16 + 2 * WATER_MARGIN;
        BiomeGenBase[] biomes = world.getWorldChunkManager()
            .getBiomeGenAt(null, chunkX * 16 - WATER_MARGIN, chunkZ * 16 - WATER_MARGIN, size, size, false);
        for (int i = 0; i < size * size; i++) {
            int x = i % size - WATER_MARGIN;
            int z = i / size - WATER_MARGIN;
            if (x >= 0 && x < 16 && z >= 0 && z < 16) continue;
            BiomeGenBase biome = biomes[i];
            if (AquaBiomes.isOcean(biome)) {
                keepRoof(limit, surface, x, z, (AquaBiomes.isDeep(biome) ? 30 : 42) - WATER_ROOF);
            } else if (AquaBiomes.isRiver(biome) || AquaBiomes.isMangroveSwamp(biome)) {
                keepRoof(limit, surface, x, z, 54 - WATER_ROOF);
            }
        }
    }
}
