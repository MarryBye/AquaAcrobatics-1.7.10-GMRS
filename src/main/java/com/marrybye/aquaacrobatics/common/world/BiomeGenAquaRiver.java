package com.marrybye.aquaacrobatics.common.world;

import java.util.Random;

import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

/**
 * Aqua-owned 26.4 river biomes. RWG and vanilla worlds use these instead of the 1.7.10 vanilla or RWG water biomes,
 * so river water colours, temperatures, fish and drowned spawning use the same modern palette as Aqua's ocean biomes.
 */
public class BiomeGenAquaRiver extends BiomeGenBase {

    private final boolean frozen;

    public BiomeGenAquaRiver(int id, String name, float temperature, boolean frozen) {
        super(id);
        this.frozen = frozen;
        spawnableCreatureList.clear();
        spawnableWaterCreatureList.clear();
        spawnableWaterCreatureList.add(new SpawnListEntry(EntitySquid.class, 10, 1, 4));
        setBiomeName(name);
        setTemperatureRainfall(temperature, 0.5F);
        // BiomeMixin supplies the 1.13+ colour through BiomeWaterFogColors; keep the legacy multiplier white.
        this.waterColorMultiplier = 0xFFFFFF;
        if (frozen) setEnableSnow();
    }

    public boolean isFrozen() {
        return frozen;
    }

    public void addWaterCreature(Class<? extends net.minecraft.entity.EntityLiving> type, int weight, int min,
        int max) {
        spawnableWaterCreatureList.add(new SpawnListEntry(type, weight, min, max));
    }

    @Override
    public void decorate(World world, Random random, int x, int z) {
        // River vegetation and structures belong to AquaWorldGenerator / RWG, not the base biome decorator.
    }
}
