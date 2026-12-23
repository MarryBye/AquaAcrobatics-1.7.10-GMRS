package com.marrybye.oceansandcaves.mixins.early.minecraft;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase.SpawnListEntry;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.marrybye.oceansandcaves.common.entity.mob.BiomeMobSpawns;

/** Zombies, skeletons, spiders, creepers and endermen of the biomes and caves. */
@Mixin(WorldServer.class)
public abstract class WorldServerMixin {

    @Inject(method = "spawnRandomCreature", at = @At("RETURN"), cancellable = true)
    private void aqua$biomeMobs(EnumCreatureType type, int x, int y, int z,
        CallbackInfoReturnable<SpawnListEntry> cir) {
        if (type != EnumCreatureType.monster) return;
        SpawnListEntry drawn = cir.getReturnValue();
        SpawnListEntry own = BiomeMobSpawns.replace((World) (Object) this, drawn, x, y, z);
        if (own != drawn) cir.setReturnValue(own);
    }
}
