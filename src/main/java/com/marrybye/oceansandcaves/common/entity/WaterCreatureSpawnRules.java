package com.marrybye.oceansandcaves.common.entity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.entity.player.EntityPlayer;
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
 * 26.4 natural spawn rules for squid and the 26.4 mob cap for every water creature.
 *
 * <p>
 * 1.7.10 compares the water creature cap of 5 with the world once and then spawns packs in every chunk around the
 * player, so one pass over an ocean leaves hundreds of squid. 26.4 checks the cap around the player again for every
 * chunk. The same cap applies to the water creatures of other mods, which 1.7.10 multiplies in the same way; where and
 * when they spawn stays up to them. Squid also spawn only in oceans and rivers, at most 13 blocks below sea level. Mob
 * spawner blocks and spawn eggs are not affected.
 */
public final class WaterCreatureSpawnRules {

    private static final double CAP_RANGE = 128.0D;

    private static boolean naturalPass;
    /** Players whose surroundings reached the cap during the current pass, so they are counted only once. */
    private static final List<EntityPlayer> FULL_OF_SQUID = new ArrayList<>();
    private static final List<EntityPlayer> FULL_OF_OTHERS = new ArrayList<>();

    /** Called around one pass of the vanilla natural spawner. */
    public static void setNaturalPass(boolean active) {
        naturalPass = active;
        FULL_OF_SQUID.clear();
        FULL_OF_OTHERS.clear();
    }

    @SubscribeEvent
    public void onCheckSpawn(LivingSpawnEvent.CheckSpawn event) {
        if (!naturalPass || !ConfigHandler.OceanConfig.modernSquidSpawning
            || event.getResult() != Event.Result.DEFAULT
            || !isWaterCreature(event.entityLiving)) {
            return;
        }
        boolean squid = event.entityLiving.getClass() == EntitySquid.class;
        if (squid && !isSquidWater(event.world, event.x, event.y, event.z)
            || isFull(event.world, event.x, event.z, squid)) {
            event.setResult(Event.Result.DENY);
        }
    }

    private static boolean isWaterCreature(Entity entity) {
        return entity.isCreatureType(EnumCreatureType.waterCreature, true);
    }

    /** 26.4 {@code WaterAnimal.checkSurfaceWaterAnimalSpawnRules} and the biomes that list squid. */
    private static boolean isSquidWater(World world, float posX, float posY, float posZ) {
        if (world.provider.dimensionId != 0) return true;
        int x = MathHelper.floor_float(posX);
        int y = MathHelper.floor_float(posY);
        int z = MathHelper.floor_float(posZ);
        BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
        if (!AquaBiomes.isOcean(biome) && !AquaBiomes.isRiver(biome)) return false;
        int seaLevel = OceanBlockPlacer.seaLevel(world);
        return y >= seaLevel - 13 && y <= seaLevel
            && world.getBlock(x, y - 1, z)
                .getMaterial() == Material.water
            && world.getBlock(x, y + 1, z)
                .getMaterial() == Material.water;
    }

    /** 26.4 {@code LocalMobCapCalculator}: a spawn needs one player in range who is still below the cap. */
    @SuppressWarnings("unchecked")
    private static boolean isFull(World world, float x, float z, boolean squid) {
        List<EntityPlayer> full = squid ? FULL_OF_SQUID : FULL_OF_OTHERS;
        int cap = squid ? ConfigHandler.OceanConfig.maxSquid : EnumCreatureType.waterCreature.getMaxNumberOfCreature();
        for (EntityPlayer player : (List<EntityPlayer>) world.playerEntities) {
            if (!inRange(player, x, z) || full.contains(player)) continue;
            int count = 0;
            for (Entity entity : (List<Entity>) world.loadedEntityList) {
                if (!entity.isDead && isWaterCreature(entity)
                    && squid == (entity.getClass() == EntitySquid.class)
                    && !(entity instanceof EntityLiving && ((EntityLiving) entity).isNoDespawnRequired())
                    && inRange(player, entity.posX, entity.posZ)) {
                    count++;
                }
            }
            if (count < cap) return false;
            full.add(player);
        }
        return true;
    }

    private static boolean inRange(EntityPlayer player, double x, double z) {
        double dx = player.posX - x;
        double dz = player.posZ - z;
        return dx * dx + dz * dz < CAP_RANGE * CAP_RANGE;
    }
}
