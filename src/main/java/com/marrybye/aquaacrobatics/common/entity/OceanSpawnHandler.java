package com.marrybye.aquaacrobatics.common.entity;

import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;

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
    private static final int MAX_FISH_NEAR_PLAYER = 24;
    private static final int MAX_GUARDIANS_PER_MONUMENT = 12;
    /** Guardians that may live in open deep water outside a monument (deviation from 26.4, which is monument only). */
    private static final int MAX_WILD_GUARDIANS_NEAR_PLAYER = 6;

    /**
     * Effective block light for spawn checks, recomputing sky light attenuation from the current block opacities
     * when {@code brighterWater} changes water opacity to 1 per block, so old chunk skylight caches cannot make the
     * decision disagree with the configured water brightness.
     */
    public static int getSpawnLight(World world, int x, int y, int z) {
        if (world == null || y < 0 || y > 255 || !world.blockExists(x, y, z)) return 15;
        Chunk chunk = world.getChunkFromChunkCoords(x >> 4, z >> 4);
        int blockLight = chunk.getSavedLightValue(EnumSkyBlock.Block, x & 15, y, z & 15);
        int skyLight;
        if (!ConfigHandler.BlocksConfig.brighterWater) {
            skyLight = chunk.getSavedLightValue(EnumSkyBlock.Sky, x & 15, y, z & 15);
        } else {
            int light = 15;
            for (int cy = y + 1; cy < 256 && light > 0; cy++) {
                Block block = world.getBlock(x, cy, z);
                if (block.getMaterial() == Material.air) continue;
                int opacity = block.getLightOpacity(world, x, cy, z);
                if (opacity >= 15) {
                    light = 0;
                    break;
                }
                light = Math.max(0, light - opacity);
            }
            skyLight = light;
        }
        skyLight = Math.max(0, skyLight - world.skylightSubtracted);
        return Math.max(skyLight, blockLight);
    }

    @SuppressWarnings("unchecked")
    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        World world = event.world;
        if (world == null || world.isRemote || world.provider.dimensionId != 0) return;
        if (!world.getGameRules()
            .getGameRuleBooleanValue("doMobSpawning")) return;

        List<EntityPlayer> players = world.playerEntities;
        if (players.isEmpty()) return;

        long time = world.getTotalWorldTime();
        int phase = (int) (time % SPAWN_INTERVAL_TICKS);
        int seaLevel = OceanBlockPlacer.seaLevel(world);
        // Spread the four spawners over four distinct ticks of each 100-tick cycle.
        if (phase == 0 && ConfigHandler.OceanConfig.spawnFish) {
            trySpawnFish(world, players, seaLevel);
        }

        if (world.difficultySetting == EnumDifficulty.PEACEFUL) return;

        if (ConfigHandler.OceanConfig.spawnGuardians) {
            if (phase == 25) {
                trySpawnWildGuardians(world, players, seaLevel);
            } else if (phase == 50) {
                trySpawnMonumentGuardians(world, players);
            }
        }

        if (!ConfigHandler.OceanConfig.spawnDrowned || phase != 75) return;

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

            // 26.4 Drowned: one mob per pack, only in water at least five blocks below sea level in oceans. Rivers
            // use a much higher spawn weight (100 vs 5) and have no minimum depth requirement.
            if (!isRiver && rand.nextInt(4) != 0) continue;

            int maxY = isRiver ? seaLevel - 1 : seaLevel - 6;
            int minY = isRiver ? Math.max(8, seaLevel - 18) : Math.max(8, seaLevel - 37);
            if (maxY <= minY) continue;
            int sy = minY + rand.nextInt(maxY - minY);
            if (world.getBlock(sx, sy, sz)
                .getMaterial() != Material.water) continue;
            if (world.getBlock(sx, sy - 1, sz)
                .getMaterial() != Material.water) continue;
            if (world.getBlock(sx, sy + 1, sz)
                .getMaterial() != Material.water) continue;
            if (getSpawnLight(world, sx, sy, sz) > 7) continue;
            if (world.getClosestPlayer(sx + 0.5D, sy, sz + 0.5D, 24.0D) != null) continue;

            int groupSize = 1;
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
     * Spawns guardians in the lower water column of deep oceans. 26.4 spawns guardians only from ocean monuments; this
     * is a deliberate deviation so deep water keeps some guardians where no monument generated.
     */
    private static void trySpawnWildGuardians(World world, List<EntityPlayer> players, int seaLevel) {
        Random rand = world.rand;
        for (EntityPlayer player : players) {
            int px = MathHelper.floor_double(player.posX);
            int pz = MathHelper.floor_double(player.posZ);
            double angle = rand.nextDouble() * Math.PI * 2.0D;
            double dist = 24.0D + rand.nextDouble() * 16.0D;
            int sx = px + MathHelper.floor_double(Math.cos(angle) * dist);
            int sz = pz + MathHelper.floor_double(Math.sin(angle) * dist);
            int minY = Math.max(8, seaLevel - 40);
            int maxY = seaLevel - 16;
            if (maxY <= minY || !world.blockExists(sx, maxY, sz)) continue;

            if (!AquaBiomes.isDeep(world.getBiomeGenForCoords(sx, sz))) continue;

            AxisAlignedBB capBox = player.boundingBox.expand(64.0D, 40.0D, 64.0D);
            if (world.getEntitiesWithinAABB(EntityGuardian.class, capBox)
                .size() >= MAX_WILD_GUARDIANS_NEAR_PLAYER) {
                continue;
            }

            int sy = minY + rand.nextInt(maxY - minY);
            if (world.getBlock(sx, sy, sz)
                .getMaterial() != Material.water
                || world.getBlock(sx, sy + 1, sz)
                    .getMaterial() != Material.water
                || world.getBlock(sx, sy - 1, sz)
                    .getMaterial() != Material.water) {
                continue;
            }
            if (world.getClosestPlayer(sx + 0.5D, sy + 0.5D, sz + 0.5D, 20.0D) != null) continue;

            EntityGuardian guardian = new EntityGuardian(world);
            guardian.setLocationAndAngles(sx + 0.5D, sy, sz + 0.5D, rand.nextFloat() * 360.0F, 0.0F);
            if (world.checkNoEntityCollision(guardian.boundingBox)
                && world.getCollidingBoundingBoxes(guardian, guardian.boundingBox)
                    .isEmpty()) {
                world.spawnEntityInWorld(guardian);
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

            // The pack lives around and inside the monument: 26.4 structure spawn overrides cover the whole structure
            // bounding box, and a small margin keeps guardians circling the outer walls too.
            int pad = 8;
            AxisAlignedBB monumentAabb = AxisAlignedBB.getBoundingBox(
                box.minX - pad,
                box.minY - 4,
                box.minZ - pad,
                box.maxX + pad + 1,
                box.maxY + 5,
                box.maxZ + pad + 1);
            if (world.getEntitiesWithinAABB(EntityGuardian.class, monumentAabb)
                .size() >= MAX_GUARDIANS_PER_MONUMENT) {
                continue;
            }

            int spanX = Math.max(1, box.maxX - box.minX + 1 + pad * 2);
            int spanY = Math.max(1, box.maxY - box.minY + 1);
            int spanZ = Math.max(1, box.maxZ - box.minZ + 1 + pad * 2);
            for (int attempt = 0; attempt < 4; attempt++) {
                int gx = box.minX - pad + rand.nextInt(spanX);
                int gy = box.minY + rand.nextInt(spanY);
                int gz = box.minZ - pad + rand.nextInt(spanZ);
                if (!world.blockExists(gx, gy, gz)) continue;
                if (world.getBlock(gx, gy, gz)
                    .getMaterial() != Material.water
                    || world.getBlock(gx, gy + 1, gz)
                        .getMaterial() != Material.water) {
                    continue;
                }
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
                boolean isMangrove = AquaBiomes.isMangroveSwamp(biome);
                if (!isOcean && !isRiver && !isMangrove) continue;

                if (!checkedCap) {
                    checkedCap = true;
                    AxisAlignedBB capBox = player.boundingBox.expand(80.0D, 32.0D, 80.0D);
                    if (world.getEntitiesWithinAABB(EntityAquaFish.class, capBox)
                        .size() >= MAX_FISH_NEAR_PLAYER) {
                        break;
                    }
                }

                // 26.4 WaterAnimal.checkSurfaceWaterAnimalSpawnRules: surface water animals spawn between sea level
                // - 13 and sea level, with water above and below the spawn position. Mangrove Swamp pools are
                // shallow (at most 3 blocks deep around y=62), so search the whole local water column there.
                int minY = Math.max(8, seaLevel - (isMangrove ? 5 : 13));
                int maxY = isMangrove ? seaLevel : seaLevel - 2;
                if (maxY <= minY) continue;
                int sy = minY + rand.nextInt(maxY - minY);
                if (world.getBlock(sx, sy, sz)
                    .getMaterial() != Material.water) continue;
                if (world.getBlock(sx, sy + 1, sz)
                    .getMaterial() != Material.water) continue;
                if (world.getClosestPlayer(sx + 0.5D, sy, sz + 0.5D, 14.0D) != null) continue;

                EntityAquaFish template = new EntityAquaFish(world);
                template.pickSpeciesForBiome(biome, sx, sz);
                int species = template.getType();
                int colour = template.getColour();
                int pattern = template.getPatternByte();
                int schoolSize = schoolSizeFor(species, rand);
                EntityAquaFish spawnedLeader = null;
                float schoolYaw = rand.nextFloat() * 360.0F;
                for (int g = 0; g < schoolSize; g++) {
                    int gx = sx + rand.nextInt(5) - 2;
                    int gz = sz + rand.nextInt(5) - 2;
                    if (!world.blockExists(gx, sy, gz)) continue;
                    if (world.getBlock(gx, sy, gz)
                        .getMaterial() != Material.water
                        || world.getBlock(gx, sy + 1, gz)
                            .getMaterial() != Material.water) {
                        continue;
                    }
                    EntityAquaFish fish = spawnedLeader == null ? template : new EntityAquaFish(world);
                    fish.setType(species);
                    if (species == EntityAquaFish.TYPE_TROPICAL) {
                        fish.setColour(colour);
                        fish.setPattern(pattern);
                    }
                    fish.setLocationAndAngles(
                        gx + 0.5D,
                        sy + 0.2D,
                        gz + 0.5D,
                        schoolYaw + (rand.nextFloat() - 0.5F) * 20.0F,
                        0.0F);
                    if (world.checkNoEntityCollision(fish.boundingBox)
                        && world.getCollidingBoundingBoxes(fish, fish.boundingBox)
                            .isEmpty()) {
                        if (spawnedLeader == null) {
                            spawnedLeader = fish;
                        } else {
                            fish.startFollowing(spawnedLeader);
                        }
                        world.spawnEntityInWorld(fish);
                    }
                }
                break;
            }
        }
    }

    /** 26.4 spawn groups: cod 3-6, salmon 1-5, tropical fish 8, pufferfish 1-3. */
    private static int schoolSizeFor(int species, Random rand) {
        switch (species) {
            case EntityAquaFish.TYPE_SALMON:
                return 1 + rand.nextInt(5);
            case EntityAquaFish.TYPE_TROPICAL:
                return 8;
            case EntityAquaFish.TYPE_PUFFERFISH:
                return 1 + rand.nextInt(3);
            case EntityAquaFish.TYPE_COD:
            default:
                return 3 + rand.nextInt(4);
        }
    }
}
