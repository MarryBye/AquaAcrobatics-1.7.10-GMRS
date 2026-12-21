package com.marrybye.aquaacrobatics.common.world;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

public class BiomeGenAquaOcean extends BiomeGenBase {

    private final boolean deep;
    private final boolean frozen;

    public BiomeGenAquaOcean(int id, String name, float temperature, boolean deep, boolean frozen) {
        super(id);
        this.deep = deep;
        this.frozen = frozen;
        spawnableWaterCreatureList.clear();
        spawnableWaterCreatureList.add(new SpawnListEntry(EntitySquid.class, 10, 1, 4));
        spawnableCreatureList.clear();
        setBiomeName(name);
        setColor(frozen ? 9474208 : deep ? 48 : 112);
        setTemperatureRainfall(temperature, 0.5F);
        setHeight(deep ? new Height(-1.8F, 0.1F) : new Height(-1.0F, 0.1F));
        if (temperature >= 0.7F) {
            this.topBlock = Blocks.sand;
            this.fillerBlock = Blocks.sand;
        }
        this.theBiomeDecorator.treesPerChunk = -999;
        this.theBiomeDecorator.flowersPerChunk = 0;
        this.theBiomeDecorator.grassPerChunk = 0;
        // Keep the 1.7.10 white multiplier here. BiomeMixin supplies the 1.13+ colour when the new water option is
        // enabled, and the legacy tint in BlockLiquid reproduces the old blue texture otherwise.
        this.waterColorMultiplier = 0xFFFFFF;
        if (frozen) setEnableSnow();
    }

    @Override
    public TempCategory getTempCategory() {
        return TempCategory.OCEAN;
    }

    @Override
    public void genTerrainBlocks(World world, Random random, Block[] blocks, byte[] metadata, int x, int z,
        double noise) {
        this.genBiomeTerrain(world, random, blocks, metadata, x, z, noise);
        if (this.temperature < 0.7F) return;
        // 26.4 warm oceans use a sand and sandstone surface down to the sea floor instead of the vanilla gravel
        // ocean-floor band, which otherwise leaves warm ocean beds covered in gravel.
        int lx = x & 15;
        int lz = z & 15;
        int height = blocks.length / 256;
        for (int y = 0; y < height; y++) {
            int index = (lz * 16 + lx) * height + y;
            if (blocks[index] == Blocks.gravel) {
                blocks[index] = Blocks.sand;
            }
        }
    }

    public boolean isDeep() {
        return deep;
    }

    public boolean isFrozen() {
        return frozen;
    }

    public void addWaterCreature(Class<? extends net.minecraft.entity.EntityLiving> type, int weight, int min,
        int max) {
        spawnableWaterCreatureList.add(new SpawnListEntry(type, weight, min, max));
    }
}
