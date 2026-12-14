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
import com.marrybye.aquaacrobatics.common.world.OceanBlockPlacer;
import com.marrybye.aquaacrobatics.common.world.OceanMonumentPieces;
import com.marrybye.aquaacrobatics.common.world.WorldGenMonument;
import com.marrybye.aquaacrobatics.config.ConfigHandler;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Lightweight 26.4-faithful underwater spawner for Drowned, Fish, and Monument Guardians.
 *
 * <p>
 * In 1.7.10, {@code EnumCreatureType.monster} only spawns in {@code Material.air}, while
 * {@code EnumCreatureType.waterCreature} has a global cap of 5 mobs shared with squid and fish. Running periodic
 * bounded attempts per player every 40 ticks restores authentic 26.4 populations for Drowned (oceans/rivers), Fish
 * (schools by ocean climate), and Guardians (inside Ocean Monument bounding boxes) while respecting Peaceful
 * difficulty, config flags, light level, loaded chunks, and per-player caps.
 */
public final class OceanSpawnHandler {

    private static final int SPAWN_INTERVAL_TICKS = 100;
    private static final int FISH_SPAWN_INTERVAL_TICKS = 100;
    private static final int MAX_DROWNED_NEAR_PLAYER = 10;
    private static final int MAX_FISH_NEAR_PLAYER = 14;
    private static final int MAX_GUARDIANS_PER_MONUMENT = 12;

    @SuppressWarnings("unchecked")
    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        World world = event.world;
        if (world == null || world.isRemote || world.provider.dimensionId != 0) return;

        List<EntityPlayer> players = world.playerEntities;
        if (players.isEmpty()) return;

        long time = world.getTotalWorldTime();
        int seaLevel = OceanBlockPlacer.seaLevel(world);
        if ((time % FISH_SPAWN_INTERVAL_TICKS) == 0L
            && (ConfigHandler.oceanConfig == null || ConfigHandler.oceanConfig.spawnFish)) {
            trySpawnFish(world, players, seaLevel);
        }

        if (world.difficultySetting == EnumDifficulty.PEACEFUL) return;
        if ((time % SPAWN_INTERVAL_TICKS) != 0L) return;

        if (ConfigHandler.oceanConfig == null || ConfigHandler.oceanConfig.spawnGuardians) {
            trySpawnMonumentGuardians(world, players);
        }

        if (ConfigHandler.oceanConfig != null && !ConfigHandler.oceanConfig.spawnDrowned) return;

        Random rand = world.rand;
        for (EntityPlayer player : players) {
            int px = MathHelper.floor_double(player.posX);
            int pz = MathHelper.floor_double(player.posZ);
            // Pick a candidate underwater position 24..38 blocks from the player so drowned don't immediately despawn.
            double angle = rand.nextDouble() * Math.PI * 2.0D;
            double dist = 24.0D + rand.nextDouble() * 14.0D;
            int sx = px + MathHelper.floor_double(Math.cos(angle) * dist);
            int sz = pz + MathHelper.floor_double(Math.sin(angle) * dist);
            if (!world.blockExists(sx, 48, sz)) continue;

            BiomeGenBase biome = world.getBiomeGenForCoords(sx, sz);
            boolean isRiver = AquaBiomes.isRiver(biome);
            boolean isOcean = AquaBiomes.isOcean(biome);
            if (!isOcean && !isRiver) continue;

            AxisAlignedBB capBox = player.boundingBox.expand(80.0D, 32.0D, 80.0D);
            if (world.getEntitiesWithinAABB(EntityDrowned.class, capBox)
                .size() >= MAX_DROWNED_NEAR_PLAYER) {
                continue;
            }

            int maxY = isRiver ? (seaLevel - 2) : (seaLevel - 6);
            int minY = isRiver ? Math.max(8, seaLevel - 18) : Math.max(8, seaLevel - 37);
            if (maxY <= minY) continue;
            int sy = minY + rand.nextInt(maxY - minY);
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
                if (!world.blockExists(gx, sy, gz)) continue;
                if (world.getBlock(gx, sy, gz)
                    .getMaterial() != Material.water
                    || world.getBlock(gx, sy + 1, gz)
                        .getMaterial() != Material.water) {
                    continue;
                }
                EntityDrowned drowned = new EntityDrowned(world);
                drowned.setLocationAndAngles(gx + 0.5D, sy, gz + 0.5D, rand.nextFloat() * 360.0F, 0.0F);
                if (world.checkNoEntityCollision(drowned.boundingBox)
                    && world.getCollidingBoundingBoxes(drowned, drowned.boundingBox)
                        .isEmpty()) {
                    drowned.onSpawnWithEgg(null);
                    world.spawnEntityInWorld(drowned);
                }
            }
        }
    }

    /**
     * Spawns regular Guardians strictly inside Ocean Monument bounding boxes when players are nearby, restoring 26.4
     * monument respawning so monuments stay guarded after players leave and return.
     */
    private static void trySpawnMonumentGuardians(World world, List<EntityPlayer> players) {
        Random rand = world.rand;
        for (EntityPlayer player : players) {
            int px = MathHelper.floor_double(player.posX);
            int pz = MathHelper.floor_double(player.posZ);
            OceanMonumentPieces.BBox box = WorldGenMonument.findNearbyMonument(world, px, pz, 96);
            if (box == null) continue;

            AxisAlignedBB monumentAabb = AxisAlignedBB
                .getBoundingBox(box.minX - 4, box.minY - 4, box.minZ - 4, box.maxX + 5, box.maxY + 5, box.maxZ + 5);
            if (world.getEntitiesWithinAABB(EntityGuardian.class, monumentAabb)
                .size() >= MAX_GUARDIANS_PER_MONUMENT) {
                continue;
            }

            int spanX = Math.max(1, box.maxX - box.minX + 1);
            int spanY = Math.max(1, box.maxY - box.minY + 1);
            int spanZ = Math.max(1, box.maxZ - box.minZ + 1);
            for (int attempt = 0; attempt < 4; attempt++) {
                int gx = box.minX + rand.nextInt(spanX);
                int gy = box.minY + rand.nextInt(spanY);
                int gz = box.minZ + rand.nextInt(spanZ);
                if (!world.blockExists(gx, gy, gz)) continue;
                if (world.getBlock(gx, gy, gz)
                    .getMaterial() != Material.water) continue;
                if (world.getClosestPlayer(gx + 0.5D, gy + 0.5D, gz + 0.5D, 18.0D) != null) continue;

                EntityGuardian guard = new EntityGuardian(world);
                guard.setLocationAndAngles(gx + 0.5D, gy, gz + 0.5D, rand.nextFloat() * 360.0F, 0.0F);
                if (world.checkNoEntityCollision(guard.boundingBox)
                    && world.getCollidingBoundingBoxes(guard, guard.boundingBox)
                        .isEmpty()) {
                    world.spawnEntityInWorld(guard);
                    break;
                }
            }
        }
    }

    private static void trySpawnFish(World world, List<EntityPlayer> players, int seaLevel) {
        Random rand = world.rand;
        for (EntityPlayer player : players) {
            int px = MathHelper.floor_double(player.posX);
            int pz = MathHelper.floor_double(player.posZ);
            boolean checkedCap = false;
            // Try up to 3 samples per player so narrow rivers and deep ocean columns are found reliably.
            for (int attempt = 0; attempt < 3; attempt++) {
                double angle = rand.nextDouble() * Math.PI * 2.0D;
                // Spawn fish within 14..30 blocks (inside 1.7.10's 32-block no-despawn radius) to prevent spawn/despawn
                // churn.
                double dist = 14.0D + rand.nextDouble() * 16.0D;
                int sx = px + MathHelper.floor_double(Math.cos(angle) * dist);
                int sz = pz + MathHelper.floor_double(Math.sin(angle) * dist);
                if (!world.blockExists(sx, Math.max(8, seaLevel - 8), sz)) continue;

                BiomeGenBase biome = world.getBiomeGenForCoords(sx, sz);
                boolean isRiver = AquaBiomes.isRiver(biome);
                boolean isOcean = AquaBiomes.isOcean(biome);
                if (!isOcean && !isRiver) continue;

                if (!checkedCap) {
                    checkedCap = true;
                    AxisAlignedBB capBox = player.boundingBox.expand(80.0D, 32.0D, 80.0D);
                    if (world.getEntitiesWithinAABB(EntityAquaFish.class, capBox)
                        .size() >= MAX_FISH_NEAR_PLAYER) {
                        break;
                    }
                }

                int minY = isRiver ? Math.max(8, seaLevel - 11) : Math.max(8, seaLevel - 27);
                int maxY = isRiver ? (seaLevel - 1) : (seaLevel - 2);
                if (maxY <= minY) continue;
                int sy = minY + rand.nextInt(maxY - minY);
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
                    if (!world.blockExists(gx, sy, gz)) continue;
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
                    if (world.checkNoEntityCollision(fish.boundingBox)
                        && world.getCollidingBoundingBoxes(fish, fish.boundingBox)
                            .isEmpty()) {
                        world.spawnEntityInWorld(fish);
                    }
                }
                break;
            }
        }
    }
}
