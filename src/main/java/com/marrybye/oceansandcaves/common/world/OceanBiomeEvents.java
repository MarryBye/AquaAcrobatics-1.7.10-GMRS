package com.marrybye.oceansandcaves.common.world;

import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.event.terraingen.ChunkProviderEvent;
import net.minecraftforge.event.terraingen.WorldTypeEvent;

import com.marrybye.oceansandcaves.config.ConfigHandler;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Puts the modern oceans and rivers in the place of the vanilla ones, at three points, so that it also works with world
 * types that build their biome map themselves. Only the five vanilla biomes are ever replaced.
 */
public class OceanBiomeEvents {

    /**
     * Every {@code WorldChunkManager}, including those of other world types, asks for its layers through this event.
     * The lowest priority puts the ocean layer on top of whatever other mods have built.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onInitBiomeGens(WorldTypeEvent.InitBiomeGens event) {
        if (!AquaBiomes.isInitialised() || !ConfigHandler.OceanConfig.generateOceans) return;
        event.newBiomeGens = GenLayerAquaOceans.apply(event.seed, event.newBiomeGens);
    }

    /**
     * World types that ignore the layer event still pass their biomes through here before the surface is built. The
     * generator stores the same array in the chunk afterwards.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onReplaceBiomeBlocks(ChunkProviderEvent.ReplaceBiomeBlocks event) {
        if (event.biomeArray == null || event.biomeArray.length != 256 || !isManaged(event.world)) return;
        for (int i = 0; i < 256; i++) {
            BiomeGenBase modern = AquaBiomes.modernVariant(
                event.biomeArray[i],
                event.world.getSeed(),
                event.chunkX * 16 + (i & 15),
                event.chunkZ * 16 + (i >> 4));
            if (modern != null) event.biomeArray[i] = modern;
        }
    }

    /** Last resort for generators that use neither event: corrects the finished chunk before it is decorated. */
    static void replaceVanillaBiomes(World world, int chunkX, int chunkZ) {
        if (!isManaged(world)) return;
        Chunk chunk = world.getChunkFromChunkCoords(chunkX, chunkZ);
        byte[] biomes = chunk.getBiomeArray();
        for (int i = 0; i < 256; i++) {
            int x = i & 15;
            int z = i >> 4;
            BiomeGenBase modern = AquaBiomes.modernVariant(
                BiomeGenBase.getBiome(biomes[i] & 255),
                world.getSeed(),
                chunkX * 16 + x,
                chunkZ * 16 + z);
            if (modern == null) continue;
            biomes[i] = (byte) modern.biomeID;
            chunk.isModified = true;
            if (modern.topBlock == Blocks.sand) replaceGravelFloor(world, chunk, x, z);
            int surface = OceanBlockPlacer.seaLevel(world) - 1;
            if (world.canBlockFreeze(chunkX * 16 + x, surface, chunkZ * 16 + z, false)) {
                OceanBlockPlacer.setBlockFast(world, chunkX * 16 + x, surface, chunkZ * 16 + z, Blocks.ice, 0);
            }
        }
        FrozenOceanSurface.ensureExtended(world, chunkX, chunkZ);
    }

    /** Warm oceans have a sand floor, see {@link BiomeGenAquaOcean#genTerrainBlocks}. */
    private static void replaceGravelFloor(World world, Chunk chunk, int x, int z) {
        int blockX = chunk.xPosition * 16 + x;
        int blockZ = chunk.zPosition * 16 + z;
        for (int y = OceanBlockPlacer.findFloorLoaded(world, blockX, blockZ); y > 0; y--) {
            if (chunk.getBlock(x, y, z) != Blocks.gravel) return;
            OceanBlockPlacer.setBlockFast(world, blockX, y, blockZ, Blocks.sand, 0);
        }
    }

    /** Superflat keeps the single biome of its preset. */
    private static boolean isManaged(World world) {
        return world != null && world.provider.dimensionId == 0
            && AquaBiomes.isInitialised()
            && ConfigHandler.OceanConfig.generateOceans
            && world.getWorldInfo()
                .getTerrainType() != WorldType.FLAT;
    }
}
