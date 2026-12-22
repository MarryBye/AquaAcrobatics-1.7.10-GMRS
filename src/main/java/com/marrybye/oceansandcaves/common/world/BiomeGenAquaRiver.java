package com.marrybye.oceansandcaves.common.world;

import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.world.biome.BiomeGenBase;

/**
 * River biomes with the 26.4 water colours. {@link GenLayerAquaOceans} puts them in place of the vanilla rivers.
 */
public class BiomeGenAquaRiver extends BiomeGenBase {

    public BiomeGenAquaRiver(int id, String name, float temperature, boolean frozen) {
        super(id);
        spawnableCreatureList.clear();
        spawnableWaterCreatureList.clear();
        spawnableWaterCreatureList.add(new SpawnListEntry(EntitySquid.class, 10, 1, 4));
        setBiomeName(name);
        setTemperatureRainfall(temperature, 0.5F);
        setHeight(height_ShallowWaters);
        setColor(frozen ? 10526975 : 255);
        // BiomeMixin supplies the 1.13+ colour through BiomeWaterFogColors; keep the legacy multiplier white.
        this.waterColorMultiplier = 0xFFFFFF;
        if (frozen) setEnableSnow();
    }
}
