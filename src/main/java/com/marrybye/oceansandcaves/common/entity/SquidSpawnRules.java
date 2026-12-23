package com.marrybye.oceansandcaves.common.entity;

import net.minecraft.block.material.Material;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;

import com.marrybye.oceansandcaves.common.world.AquaBiomes;
import com.marrybye.oceansandcaves.common.world.OceanBlockPlacer;
import com.marrybye.oceansandcaves.config.ConfigHandler;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * 26.4 natural spawn places of squid: only oceans and rivers, at most 13 blocks below sea level. Mob spawner blocks and
 * spawn eggs are not affected. How many squid may gather is up to the mob cap, which EasyTweaks repairs for all mobs.
 */
public final class SquidSpawnRules {

    private static boolean naturalPass;

    /** Called around one pass of the vanilla natural spawner. */
    public static void setNaturalPass(boolean active) {
        naturalPass = active;
    }

    @SubscribeEvent
    public void onCheckSpawn(LivingSpawnEvent.CheckSpawn event) {
        if (naturalPass && ConfigHandler.OceanConfig.modernSquidSpawning
            && event.getResult() == Event.Result.DEFAULT
            && event.entityLiving.getClass() == EntitySquid.class
            && !isSquidWater(event.world, event.x, event.y, event.z)) {
            event.setResult(Event.Result.DENY);
        }
    }

    /** 26.4 {@code WaterAnimal.checkSurfaceWaterAnimalSpawnRules} and the biomes that list squid. */
    private static boolean isSquidWater(World world, float posX, float posY, float posZ) {
        if (world.provider.dimensionId != 0) return true;
        int x = MathHelper.floor_float(posX);
        int y = MathHelper.floor_float(posY);
        int z = MathHelper.floor_float(posZ);
        BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
        if (!AquaBiomes.isOpenWater(biome)) return false;
        int seaLevel = OceanBlockPlacer.seaLevel(world);
        return y >= seaLevel - 13 && y <= seaLevel
            && world.getBlock(x, y - 1, z)
                .getMaterial() == Material.water
            && world.getBlock(x, y + 1, z)
                .getMaterial() == Material.water;
    }
}
