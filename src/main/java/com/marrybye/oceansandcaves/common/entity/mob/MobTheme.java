package com.marrybye.oceansandcaves.common.entity.mob;

import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;

import com.marrybye.oceansandcaves.common.world.AquaBiomes;
import com.marrybye.oceansandcaves.common.world.cave.CaveBiomes;

/** The places that have their own zombies, skeletons, spiders, creepers, endermen and slimes. */
public enum MobTheme {

    DESERT,
    SWAMP,
    FROST,
    LUSH,
    HOT,
    SULFUR,
    JUNGLE,
    MESA,
    DRIPSTONE;

    /** Caves this close to the open ground belong to the land above them, not to a kind of caves. */
    private static final int SHALLOW = 16;
    /** Banks of rivers and beaches have the monsters of the land behind them. */
    private static final int BANK = 20;

    /** The theme of a spawn place, or null where the vanilla mobs belong: forests, plains, ordinary caves. */
    public static MobTheme at(World world, int x, int y, int z) {
        if (world.provider.dimensionId != 0) return null;
        int ground = world.getTopSolidOrLiquidBlock(x, z);
        if (y < ground - 1) {
            switch (CaveBiomes.get(world, x, y, z)) {
                case ICE:
                    return FROST;
                case LUSH:
                    return LUSH;
                case HOT:
                    return HOT;
                case SULFUR:
                    return SULFUR;
                case DRIPSTONE:
                    return DRIPSTONE;
                default:
                    if (y < ground - SHALLOW) return CaveBiomes.isColdAt(world, x, z) ? FROST : null;
            }
        }
        BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
        MobTheme theme = of(biome);
        if (theme != null || !AquaBiomes.isRiver(biome) && !AquaBiomes.isBeach(biome)) return theme;
        for (int dx = -BANK; dx <= BANK; dx += BANK) {
            for (int dz = -BANK; dz <= BANK; dz += BANK) {
                theme = of(world.getBiomeGenForCoords(x + dx, z + dz));
                if (theme != null) return theme;
            }
        }
        return null;
    }

    private static MobTheme of(BiomeGenBase biome) {
        if (CaveBiomes.isCold(biome)) return FROST;
        if (isDesert(biome)) return DESERT;
        if (BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.SWAMP)) return SWAMP;
        if (BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.JUNGLE)) return JUNGLE;
        return BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.MESA) ? MESA : null;
    }

    private static boolean isDesert(BiomeGenBase biome) {
        return biome.topBlock == Blocks.sand && biome.temperature > 1.0F
            && !biome.canSpawnLightningBolt()
            && !BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.MESA)
            && !BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.BEACH)
            && !BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.OCEAN);
    }
}
