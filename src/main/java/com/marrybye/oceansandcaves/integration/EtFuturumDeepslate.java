package com.marrybye.oceansandcaves.integration;

import java.lang.reflect.Method;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

import org.apache.commons.lang3.ArrayUtils;

import com.marrybye.oceansandcaves.OceansAndCaves;

import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Et Futurum Requiem turns the low stone of a chunk into deepslate once, when that chunk is populated. Lava lakes and
 * veins that a neighbour adds later keep their stone. This finishes the work with the settings of that mod.
 */
public final class EtFuturumDeepslate {

    private static final String CONFIG = "ganymedes01.etfuturum.configuration.configs.ConfigWorld";
    /** The layer ends in a ragged border of four blocks, which belongs to Et Futurum Requiem alone. */
    private static final int RAGGED_BORDER = 4;

    private static boolean prepared;
    private static Block deepslate;
    private static int top;
    private static int[] dimensions;
    private static boolean dimensionsAllowed;
    private static Method getOre;
    private static Method getObject;
    private static Method getMeta;

    private EtFuturumDeepslate() {}

    private static void prepare() {
        prepared = true;
        Block block = GameRegistry.findBlock("etfuturum", "deepslate");
        if (block == null) return;
        try {
            Class<?> config = Class.forName(CONFIG);
            if (config.getField("deepslateGenerationMode")
                .getInt(null) != 0) return;
            top = config.getField("deepslateMaxY")
                .getInt(null) - RAGGED_BORDER;
            dimensions = (int[]) config.getField("deepslateLayerDimensionBlacklist")
                .get(null);
            dimensionsAllowed = config.getField("deepslateLayerDimensionBlacklistAsWhitelist")
                .getBoolean(null);
            getOre = Class.forName("ganymedes01.etfuturum.api.DeepslateOreRegistry")
                .getMethod("getOre", Block.class, int.class);
            Class<?> mapping = Class.forName("ganymedes01.etfuturum.api.mappings.RegistryMapping");
            getObject = mapping.getMethod("getObject");
            getMeta = mapping.getMethod("getMeta");
            deepslate = block;
        } catch (ReflectiveOperationException | RuntimeException e) {
            OceansAndCaves.LOGGER.warn("Deepslate of Et Futurum Requiem is not available", e);
        }
    }

    /** Lava lakes reach over the whole square of four chunks, so each of them is looked at as a whole. */
    public static void finish(World world, Chunk chunk) {
        if (!prepared) prepare();
        // A chunk that is not populated yet gets its deepslate from the mod itself.
        if (deepslate == null || !chunk.isTerrainPopulated
            || ArrayUtils.contains(dimensions, world.provider.dimensionId) != dimensionsAllowed) return;
        ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();
        for (int y = 0; y < top; y++) {
            ExtendedBlockStorage section = sections[y >> 4];
            if (section == null) continue;
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    Block block = section.getBlockByExtId(x, y & 15, z);
                    if (block == deepslate || block == Blocks.air) continue;
                    if (block == Blocks.stone) replace(world, chunk, section, x, y, z, deepslate, 0);
                    else replaceOre(world, chunk, section, x, y, z, block);
                }
            }
        }
    }

    private static void replaceOre(World world, Chunk chunk, ExtendedBlockStorage section, int x, int y, int z,
        Block block) {
        try {
            Object mapping = getOre.invoke(null, block, section.getExtBlockMetadata(x, y & 15, z));
            if (mapping == null) return;
            replace(
                world,
                chunk,
                section,
                x,
                y,
                z,
                (Block) getObject.invoke(mapping),
                (Integer) getMeta.invoke(mapping));
        } catch (ReflectiveOperationException e) {
            deepslate = null;
            OceansAndCaves.LOGGER.warn("Could not read the deepslate ores of Et Futurum Requiem", e);
        }
    }

    private static void replace(World world, Chunk chunk, ExtendedBlockStorage section, int x, int y, int z,
        Block block, int meta) {
        section.func_150818_a(x, y & 15, z, block);
        section.setExtBlockMetadata(x, y & 15, z, meta);
        chunk.isModified = true;
        world.markBlockForUpdate((chunk.xPosition << 4) + x, y, (chunk.zPosition << 4) + z);
    }
}
