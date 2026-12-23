package com.marrybye.oceansandcaves.common.world;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

import com.marrybye.oceansandcaves.common.block.BlockSponge;
import com.marrybye.oceansandcaves.common.block.ModBlocks;
import com.marrybye.oceansandcaves.integration.EtFuturumDeepslate;

import cpw.mods.fml.common.IWorldGenerator;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Swaps vanilla sponges that other generators placed for the dry sponge of this mod. Runs after every other generator
 * over the 16x16 columns that population of the chunk decorates.
 */
public final class VanillaSpongeReplacer implements IWorldGenerator {

    public static void init() {
        GameRegistry.registerWorldGenerator(new VanillaSpongeReplacer(), Integer.MAX_VALUE);
    }

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkProvider chunkGenerator,
        IChunkProvider chunkProvider) {
        int startX = chunkX * 16 + 8;
        int startZ = chunkZ * 16 + 8;
        byte spongeId = (byte) Block.getIdFromBlock(Blocks.sponge);
        for (int part = 0; part < 4; part++) {
            int cx = chunkX + (part & 1);
            int cz = chunkZ + (part >> 1);
            if (!OceanBlockPlacer.isChunkLoaded(world, cx << 4, cz << 4)) continue;
            Chunk chunk = world.getChunkFromChunkCoords(cx, cz);
            int minX = Math.max(startX, cx << 4) & 15;
            int minZ = Math.max(startZ, cz << 4) & 15;
            EtFuturumDeepslate.finish(world, chunk);
            // Et Futurum Requiem keeps the vanilla sponge as the dry one.
            if (!(ModBlocks.sponge instanceof BlockSponge)) continue;
            for (ExtendedBlockStorage storage : chunk.getBlockStorageArray()) {
                if (storage == null || storage.isEmpty()) continue;
                byte[] ids = storage.getBlockLSBArray();
                for (int i = 0; i < 4096; i++) {
                    // The low byte of the id rules out nearly every block without a registry lookup.
                    if (ids[i] != spongeId) continue;
                    int x = i & 15;
                    int z = i >> 4 & 15;
                    if (x < minX || x >= minX + 8 || z < minZ || z >= minZ + 8) continue;
                    int y = i >> 8;
                    if (storage.getBlockByExtId(x, y, z) != Blocks.sponge) continue;
                    // Written directly: a sponge that was generated next to water must not drain it.
                    storage.func_150818_a(x, y, z, ModBlocks.sponge);
                    storage.setExtBlockMetadata(x, y, z, BlockSponge.DRY);
                    chunk.isModified = true;
                    world.markBlockForUpdate((cx << 4) + x, storage.getYLocation() + y, (cz << 4) + z);
                }
            }
        }
    }
}
