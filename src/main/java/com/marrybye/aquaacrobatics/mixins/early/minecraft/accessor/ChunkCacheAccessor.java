package com.marrybye.aquaacrobatics.mixins.early.minecraft.accessor;

import net.minecraft.world.ChunkCache;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ChunkCache.class)
public interface ChunkCacheAccessor {

    @Accessor("worldObj")
    World aqua$getWorldObj();
}
