package com.marrybye.oceansandcaves.biome;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.util.ResourceLocation;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.biome.BiomeGenBase;

import com.marrybye.oceansandcaves.OceansAndCaves;
import com.marrybye.oceansandcaves.config.ConfigHandler;

public abstract class BiomeWaterFogColors {

    public static final int DEFAULT_WATER_FOG_COLOR = 329011;
    public static final int DEFAULT_WATER_COLOR = 4159204;
    /** Old water_still colour divided by the grey channel value of the new texture. */
    public static final int LEGACY_WATER_COLOR = 0x3B77FF;

    private static final int DEFAULT_WATER_COLOR_112 = 16777215;
    private static final int PERCEIVED_WATER_COLOR_112 = 0x2b3bf4;
    /** Colours keyed by the lower-case biome name with underscores; 1.7.10 biomes have no registry name. */
    private static final Map<String, Integer> WATER_BY_NAME = new ConcurrentHashMap<>();
    private static final Map<String, Integer> FOG_BY_NAME = new ConcurrentHashMap<>();
    /** Resolved per biome, because chunk meshing asks for 25 biomes per water block. Empty means "no entry". */
    private static final Map<BiomeGenBase, Optional<Integer>> WATER_CACHE = new ConcurrentHashMap<>();
    private static final Map<BiomeGenBase, Optional<Integer>> FOG_CACHE = new ConcurrentHashMap<>();
    // spotless:off
    private static final String[] DEFAULT_COLORS = {
        "minecraft:ocean,0x3F76E4,0x050533",
        "minecraft:deep_ocean,0x3F76E4,0x050533",
        "minecraft:warm_ocean,0x43D5EE,0x041F33",
        "minecraft:deep_warm_ocean,0x43D5EE,0x041F33",
        "minecraft:lukewarm_ocean,0x45ADF2,0x041633",
        "minecraft:deep_lukewarm_ocean,0x45ADF2,0x041633",
        "minecraft:cold_ocean,0x3D57D6,0x050533",
        "minecraft:deep_cold_ocean,0x3D57D6,0x050533",
        "minecraft:frozen_ocean,0x3938C9,0x050533",
        "minecraft:frozenocean,0x3938C9,0x050533",
        "minecraft:deep_frozen_ocean,0x3938C9,0x050533",
        "minecraft:swampland_m,6388580,2302743",
        "minecraft:swampland,6388580,2302743",
        "minecraft:river,0x3F76E4,0x050533",
        "minecraft:frozen_river,3750089,",
        "minecraft:frozenriver,3750089,",
        "minecraft:cold_beach,4020182,",
        "minecraft:cold_taiga,4020182,",
        "minecraft:cold_taiga_hills,4020182,",
        "minecraft:cold_taiga_m,4020182,",
        "minecraft:mangrove_swamp,0x3A7A6A,0x4D7A60",
        "biomesoplenty:bayou,0x62AF84,0x0C211C",
        "biomesoplenty:dead_swamp,0x354762,0x040511",
        "biomesoplenty:mangrove,0x448FBD,0x061326",
        "biomesoplenty:mystic_grove,0x9C3FE4,0x2E0533",
        "biomesoplenty:ominous_woods,0x312346,0x0A030C",
        "biomesoplenty:tropical_rainforest,0x1FA14A,0x02271A",
        "biomesoplenty:quagmire,0x433721,0x0C0C03",
        "biomesoplenty:wetland,0x272179,0x0C031B",
        "thebetweenlands:swamplands,1589792,1589792",
        "thebetweenlands:swamplands_clearing,1589792,1589792",
        "thebetweenlands:coarse_islands,1784132,1784132",
        "thebetweenlands:deep_waters,1784132,1784132",
        "thebetweenlands:marsh_0,4742680,4742680",
        "thebetweenlands:marsh_1,4742680,4742680",
        "thebetweenlands:patchy_islands,1589792,1589792",
        "thebetweenlands:raised_isles,1784132,1784132",
        "thebetweenlands:sludge_plains,3813131,3813131",
        "thebetweenlands:sludge_plains_clearing,3813131,3813131",
        "thaumcraft:magical_forest,3035999,",
        "thaumcraft:eerie,3035999,"
    };
    //spotless:on
    private static int emulateLegacyColor(int modColor) {
        int modR = (modColor & 0xff0000) >> 16;
        int modG = (modColor & 0x00ff00) >> 8;
        int modB = (modColor & 0x0000ff);
        int legacyR = (PERCEIVED_WATER_COLOR_112 & 0xff0000) >> 16;
        int legacyG = (PERCEIVED_WATER_COLOR_112 & 0x00ff00) >> 8;
        int legacyB = (PERCEIVED_WATER_COLOR_112 & 0x0000ff);
        int displayedR = (modR * legacyR) / 255;
        int displayedG = (modG * legacyG) / 255;
        int displayedB = (modB * legacyB) / 255;
        return (displayedR << 16) | (displayedG << 8) | displayedB;
    }

    private static void processStringColor(String colorEntry) {
        String[] fields = colorEntry.split(",", -1);
        if (fields.length != 3) {
            OceansAndCaves.LOGGER
                .error("Ignoring biome colour \"{}\": expected \"name,water colour,water fog colour\"", colorEntry);
            return;
        }
        String name = new ResourceLocation(fields[0].trim()).getResourcePath();
        WATER_BY_NAME.put(name, parseColor(fields[1], DEFAULT_WATER_COLOR));
        FOG_BY_NAME.put(name, parseColor(fields[2], DEFAULT_WATER_FOG_COLOR));
    }

    private static int parseColor(String value, int fallback) {
        try {
            return value.trim()
                .isEmpty() ? fallback : Integer.decode(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static void recomputeColors() {
        WATER_BY_NAME.clear();
        FOG_BY_NAME.clear();
        for (String colorEntry : DEFAULT_COLORS) {
            processStringColor(colorEntry);
        }
        for (String colorEntry : ConfigHandler.MiscellaneousConfig.customBiomeWaterColors) {
            if (colorEntry != null) processStringColor(colorEntry);
        }
        WATER_CACHE.clear();
        FOG_CACHE.clear();
    }

    private static Optional<Integer> lookup(Map<BiomeGenBase, Optional<Integer>> cache, Map<String, Integer> byName,
        BiomeGenBase biome) {
        Optional<Integer> color = cache.get(biome);
        if (color == null) {
            String name = biome.biomeName == null ? "ocean"
                : biome.biomeName.toLowerCase(Locale.ROOT)
                    .replace(' ', '_');
            color = Optional.ofNullable(byName.get(name));
            cache.put(biome, color);
        }
        return color;
    }

    /**
     * Averages the water colour over a 5x5 biome neighbourhood instead of the vanilla 3x3 one. Only used by the modern
     * water palette.
     */
    public static int getBlendedWaterColor(IBlockAccess access, int x, int y, int z) {
        if (access == null) return DEFAULT_WATER_COLOR;
        long red = 0L;
        long green = 0L;
        long blue = 0L;
        int count = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BiomeGenBase biome = access.getBiomeGenForCoords(x + dx, z + dz);
                if (biome == null) continue;
                int color = biome.getWaterColorMultiplier();
                red += (color >> 16) & 255;
                green += (color >> 8) & 255;
                blue += color & 255;
                count++;
            }
        }
        if (count == 0) return DEFAULT_WATER_COLOR;
        int r = (int) (red / count) & 255;
        int g = (int) (green / count) & 255;
        int b = (int) (blue / count) & 255;
        return (r << 16) | (g << 8) | b;
    }

    /** Water without a place in the world: tanks, items and other mods' fluid displays. */
    public static int getItemWaterColor() {
        return ConfigHandler.BlocksConfig.newWaterColors ? DEFAULT_WATER_COLOR : LEGACY_WATER_COLOR;
    }

    public static int getWaterFogColorForBiome(BiomeGenBase biome) {
        return lookup(FOG_CACHE, FOG_BY_NAME, biome).orElse(DEFAULT_WATER_FOG_COLOR);
    }

    /** Biomes without an entry keep the tint their own mod gave them. */
    public static int getWaterColorForBiome(BiomeGenBase biome, int oldColor) {
        Optional<Integer> color = lookup(WATER_CACHE, WATER_BY_NAME, biome);
        if (color.isPresent()) return color.get();
        return oldColor == DEFAULT_WATER_COLOR_112 ? DEFAULT_WATER_COLOR : emulateLegacyColor(oldColor);
    }
}
