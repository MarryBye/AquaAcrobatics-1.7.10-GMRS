package com.marrybye.aquaacrobatics.common.entity;

import java.util.List;
import java.util.Random;

import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

import com.marrybye.aquaacrobatics.common.world.AquaBiomes;
import com.marrybye.aquaacrobatics.config.ConfigHandler;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Lightweight 26.4-faithful underwater monster spawner for Drowned.
 *
 * <p>
 * In 1.7.10, {@code EnumCreatureType.monster} only spawns in {@code Material.air}, while
 * {@code EnumCreatureType.waterCreature} has a global cap of 5 mobs shared with squid and fish — starving underwater
 * monsters. Running one cheap attempt per player every 80 ticks in oceans and rivers restores authentic 26.4 Drowned
 * population (respecting Peaceful difficulty, config flags, light level, depth, and per-player caps) with zero TPS
 * impact.
 */
public final class OceanSpawnHandler {

    private static final int SPAWN_INTERVAL_TICKS = 40;
    private static final int FISH_SPAWN_INTERVAL_TICKS = 40;
    private static final int MAX_DROWNED_NEAR_PLAYER = 16;
    private static final int MAX_FISH_NEAR_PLAYER = 24;

    @SuppressWarnings("unchecked")
    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        World world = event.world;
        if (world == null || world.isRemote || world.provider.dimensionId != 0) return;

        List<EntityPlayer> players = world.playerEntities;
        if (players.isEmpty()) return;

        long time = world.getTotalWorldTime();
        if ((time % FISH_SPAWN_INTERVAL_TICKS) == 0L
            && (ConfigHandler.oceanConfig == null || ConfigHandler.oceanConfig.spawnFish)) {
            trySpawnFish(world, players);
        }

        if (world.difficultySetting == EnumDifficulty.PEACEFUL) return;
        if (ConfigHandler.oceanConfig != null && !ConfigHandler.oceanConfig.spawnDrowned) return;
        if ((time % SPAWN_INTERVAL_TICKS) != 0L) return;

        Random rand = world.rand;
        for (EntityPlayer player : players) {
            int px = MathHelper.floor_double(player.posX);
            int pz = MathHelper.floor_double(player.posZ);
            // Pick a candidate underwater position 24..56 blocks from the player.
            double angle = rand.nextDouble() * Math.PI * 2.0D;
            double dist = 24.0D + rand.nextDouble() * 32.0D;
            int sx = px + MathHelper.floor_double(Math.cos(angle) * dist);
            int sz = pz + MathHelper.floor_double(Math.sin(angle) * dist);
            if (!world.blockExists(sx, 48, sz)) continue;

            BiomeGenBase biome = world.getBiomeGenForCoords(sx, sz);
            boolean isRiver = AquaBiomes.isRiver(biome);
            boolean isOcean = AquaBiomes.isOcean(biome);
            if (!isOcean && !isRiver) continue;

            AxisAlignedBB capBox = player.boundingBox.expand(64.0D, 32.0D, 64.0D);
            if (world.getEntitiesWithinAABB(EntityDrowned.class, capBox)
                .size() >= MAX_DROWNED_NEAR_PLAYER) {
                continue;
            }

            int maxY = isRiver ? 61 : 57;
            int minY = isRiver ? 45 : 26;
            int sy = minY + rand.nextInt(Math.max(1, maxY - minY));
            if (world.getBlock(sx, sy, sz)
                .getMaterial() != Material.water) continue;
            if (world.getBlock(sx, sy - 1, sz)
                .getMaterial() != Material.water) continue;
            if (world.getBlock(sx, sy + 1, sz)
                .getMaterial() != Material.water) continue;
            if (world.getBlockLightValue(sx, sy, sz) > 7) continue;
            if (world.getClosestPlayer(sx + 0.5D, sy, sz + 0.5D, 24.0D) != null) continue;

            int groupSize = 1 + rand.nextInt(3);
            for (int g = 0; g < groupSize; g++) {
                int gx = sx + rand.nextInt(5) - 2;
                int gz = sz + rand.nextInt(5) - 2;
                if (world.getBlock(gx, sy, gz)
                    .getMaterial() != Material.water) continue;
                EntityDrowned drowned = new EntityDrowned(world);
                drowned.setLocationAndAngles(gx + 0.5D, sy, gz + 0.5D, rand.nextFloat() * 360.0F, 0.0F);
                if (world.checkNoEntityCollision(drowned.boundingBox)) {
                    drowned.onSpawnWithEgg(null);
                    world.spawnEntityInWorld(drowned);
                }
            }
        }
    }

    private static void trySpawnFish(World world, List<EntityPlayer> players) {
        Random rand = world.rand;
        for (EntityPlayer player : players) {
            AxisAlignedBB capBox = player.boundingBox.expand(64.0D, 32.0D, 64.0D);
            if (world.getEntitiesWithinAABB(EntityAquaFish.class, capBox)
                .size() >= MAX_FISH_NEAR_PLAYER) {
                continue;
            }

            int px = MathHelper.floor_double(player.posX);
            int pz = MathHelper.floor_double(player.posZ);
            // Try up to 3 samples per player so narrow rivers and deep ocean columns are found reliably.
            for (int attempt = 0; attempt < 3; attempt++) {
                double angle = rand.nextDouble() * Math.PI * 2.0D;
                double dist = 16.0D + rand.nextDouble() * 32.0D;
                int sx = px + MathHelper.floor_double(Math.cos(angle) * dist);
                int sz = pz + MathHelper.floor_double(Math.sin(angle) * dist);
                if (!world.blockExists(sx, 55, sz)) continue;

                BiomeGenBase biome = world.getBiomeGenForCoords(sx, sz);
                boolean isRiver = AquaBiomes.isRiver(biome);
                boolean isOcean = AquaBiomes.isOcean(biome);
                if (!isOcean && !isRiver) continue;

                int sy = isRiver ? (52 + rand.nextInt(10)) : (36 + rand.nextInt(25));
                if (world.getBlock(sx, sy, sz)
                    .getMaterial() != Material.water) continue;
                if (world.getBlock(sx, sy + 1, sz)
                    .getMaterial() != Material.water) continue;
                if (world.getClosestPlayer(sx + 0.5D, sy, sz + 0.5D, 14.0D) != null) continue;

                int schoolSize = isRiver ? (3 + rand.nextInt(2)) : (3 + rand.nextInt(3));
                int species = -1;
                for (int g = 0; g < schoolSize; g++) {
                    int gx = sx + rand.nextInt(5) - 2;
                    int gz = sz + rand.nextInt(5) - 2;
                    if (world.getBlock(gx, sy, gz)
                        .getMaterial() != Material.water) continue;
                    EntityAquaFish fish = new EntityAquaFish(world);
                    fish.setLocationAndAngles(gx + 0.5D, sy + 0.2D, gz + 0.5D, rand.nextFloat() * 360.0F, 0.0F);
                    if (species < 0) {
                        fish.pickSpeciesForBiome(biome, gx, gz);
                        species = fish.getType();
                    } else {
                        fish.setType(species);
                    }
                    if (world.checkNoEntityCollision(fish.boundingBox)) {
                        world.spawnEntityInWorld(fish);
                    }
                }
                break;
            }
        }
    }
}
