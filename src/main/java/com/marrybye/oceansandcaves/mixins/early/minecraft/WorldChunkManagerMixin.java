package com.marrybye.oceansandcaves.mixins.early.minecraft;

import java.util.List;
import java.util.Random;

import net.minecraft.world.ChunkPosition;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.gen.layer.IntCache;

import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

/**
 * One biome calculation at a time. In single player the client and the server calculate biomes on their own threads but
 * share the arrays of {@link IntCache}, and {@code resetIntCache} of one thread hands out arrays the other still uses.
 * That gives wrong biomes and, when an ID without a biome comes out, a crash while the world is being joined.
 */
@Mixin(WorldChunkManager.class)
public class WorldChunkManagerMixin {

    @WrapMethod(method = "getRainfall")
    private float[] aqua$lockRainfall(float[] result, int x, int z, int width, int length,
        Operation<float[]> original) {
        synchronized (IntCache.class) {
            return original.call(result, x, z, width, length);
        }
    }

    @WrapMethod(method = "getBiomesForGeneration")
    private BiomeGenBase[] aqua$lockGeneration(BiomeGenBase[] result, int x, int z, int width, int length,
        Operation<BiomeGenBase[]> original) {
        synchronized (IntCache.class) {
            return original.call(result, x, z, width, length);
        }
    }

    @WrapMethod(
        method = "getBiomeGenAt([Lnet/minecraft/world/biome/BiomeGenBase;IIIIZ)[Lnet/minecraft/world/biome/BiomeGenBase;")
    private BiomeGenBase[] aqua$lockBiomes(BiomeGenBase[] result, int x, int z, int width, int length, boolean cached,
        Operation<BiomeGenBase[]> original) {
        synchronized (IntCache.class) {
            return original.call(result, x, z, width, length, cached);
        }
    }

    @WrapMethod(method = "areBiomesViable")
    private boolean aqua$lockViable(int x, int z, int radius, List<?> allowed, Operation<Boolean> original) {
        synchronized (IntCache.class) {
            return original.call(x, z, radius, allowed);
        }
    }

    @WrapMethod(method = "findBiomePosition")
    private ChunkPosition aqua$lockSearch(int x, int z, int radius, List<?> allowed, Random random,
        Operation<ChunkPosition> original) {
        synchronized (IntCache.class) {
            return original.call(x, z, radius, allowed, random);
        }
    }
}
