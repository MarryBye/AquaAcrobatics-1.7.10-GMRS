package com.marrybye.oceansandcaves.mixins.early.minecraft;

import net.minecraft.world.SpawnerAnimals;
import net.minecraft.world.WorldServer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.marrybye.oceansandcaves.common.entity.WaterCreatureSpawnRules;

/** Tells natural spawns from mob spawner blocks: Forge sends the same spawn event for both. */
@Mixin(SpawnerAnimals.class)
public class SpawnerAnimalsMixin {

    @Inject(method = "findChunksForSpawning", at = @At("HEAD"))
    private void aqua$beginNaturalPass(WorldServer world, boolean hostile, boolean peaceful, boolean animals,
        CallbackInfoReturnable<Integer> cir) {
        WaterCreatureSpawnRules.setNaturalPass(true);
    }

    @Inject(method = "findChunksForSpawning", at = @At("RETURN"))
    private void aqua$endNaturalPass(WorldServer world, boolean hostile, boolean peaceful, boolean animals,
        CallbackInfoReturnable<Integer> cir) {
        WaterCreatureSpawnRules.setNaturalPass(false);
    }
}
