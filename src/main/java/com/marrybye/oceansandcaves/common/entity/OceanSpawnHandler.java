package com.marrybye.oceansandcaves.common.entity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.event.ForgeEventFactory;

import com.marrybye.oceansandcaves.common.block.ModBlocks;
import com.marrybye.oceansandcaves.common.world.AquaBiomes;
import com.marrybye.oceansandcaves.common.world.OceanBlockPlacer;
import com.marrybye.oceansandcaves.common.world.OceanMonumentPieces;
import com.marrybye.oceansandcaves.common.world.WorldGenMonument;
import com.marrybye.oceansandcaves.common.world.cave.CaveBiomes;
import com.marrybye.oceansandcaves.config.ConfigHandler;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Lightweight 26.4-faithful underwater spawner for Drowned, Fish, and Monument Guardians.
 *
 * <p>
 * In 1.7.10, {@code EnumCreatureType.monster} only spawns in {@code Material.air}, and fish have no creature type of
 * their
 * own. Bounded attempts around each player restore the 26.4 populations of drowned (oceans and rivers), fish (schools
 * by
 * ocean climate) and guardians (ocean monuments) while respecting Peaceful difficulty, config flags, light level,
 * loaded
 * chunks, per-player caps and the Forge spawn event.
 */
public final class OceanSpawnHandler {

    private static final int SPAWN_INTERVAL_TICKS = 100;
    private static final double MONSTER_CAP_RANGE = 128.0D;
    private static final int MAX_DROWNED_NEAR_PLAYER = 10;
    private static final int FISH_INTERVAL_TICKS = 20;
    /** Columns tried per player and pass, enough to hit a river that covers a few percent of the area. */
    private static final int FISH_ATTEMPTS = 48;
    private static final int MAX_AXOLOTLS_NEAR_PLAYER = 5;
    private static final int MAX_TURTLES_NEAR_PLAYER = 5;
    private static final int MAX_FROGS_NEAR_PLAYER = 7;
    /** One of this many passes looks for a place, so the shores do not refill at once. */
    private static final int SHORE_RARITY = 6;
    private static final int MAX_GUARDIANS_PER_MONUMENT = 12;
    /** Guardians that may live in open deep water outside a monument (deviation from 26.4, which is monument only). */
    private static final int MAX_WILD_GUARDIANS_NEAR_PLAYER = 6;
    private static final int WILD_GUARDIANS = 0;
    private static final int MONUMENT_GUARDIANS = 1;
    private static final int DROWNED = 2;

    /** Players that wait for a free place under the monster cap, one set for each kind of water monster. */
    private final List<Set<EntityPlayer>> waitingPlayers = Arrays
        .asList(newWaitingSet(), newWaitingSet(), newWaitingSet());

    private static Set<EntityPlayer> newWaitingSet() {
        return Collections.newSetFromMap(new WeakHashMap<>());
    }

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
        // Spread the spawners over distinct ticks of each 100-tick cycle.
        if (phase % FISH_INTERVAL_TICKS == 0 && ConfigHandler.OceanConfig.spawnFish) {
            trySpawnFish(world, players, seaLevel);
        }

        if (phase == 10 && ConfigHandler.CaveConfig.spawnAxolotls) trySpawnAxolotls(world, players);
        if (phase == 30 && ConfigHandler.OceanConfig.spawnTurtles) trySpawnShoreAnimals(world, players, true);
        if (phase == 70 && ConfigHandler.OceanConfig.spawnFrogs) trySpawnShoreAnimals(world, players, false);

        if (world.difficultySetting == EnumDifficulty.PEACEFUL) return;

        if (ConfigHandler.OceanConfig.spawnGuardians) {
            trySpawnWildGuardians(world, takeTurns(world, players, WILD_GUARDIANS, phase == 25), seaLevel);
            trySpawnMonumentGuardians(world, takeTurns(world, players, MONUMENT_GUARDIANS, phase == 50));
        }

        if (ConfigHandler.OceanConfig.spawnDrowned) {
            trySpawnDrowned(world, takeTurns(world, players, DROWNED, phase == 75), seaLevel);
        }
    }

    /**
     * Players whose turn to get a water monster has come. The vanilla spawner tries on every tick and keeps the monster
     * cap full, so a turn that meets a full cap is not lost: it waits for the first free place. Without this the caves
     * below an ocean take every place and the ocean itself stays empty.
     */
    private List<EntityPlayer> takeTurns(World world, List<EntityPlayer> players, int kind, boolean nextTurn) {
        Set<EntityPlayer> waiting = waitingPlayers.get(kind);
        if (nextTurn) {
            waiting.clear();
            waiting.addAll(players);
        }
        if (waiting.isEmpty()) return Collections.emptyList();
        List<EntityPlayer> ready = new ArrayList<>();
        for (EntityPlayer player : players) {
            if (waiting.contains(player) && !isMonsterCapReached(world, player)) {
                waiting.remove(player);
                ready.add(player);
            }
        }
        return ready;
    }

    /**
     * Lowest free cell of a water column. Ocean floors lie anywhere between y 5 and 60 depending on the world type, so
     * spawn heights are picked above the real floor.
     */
    private static int lowestWaterY(World world, int x, int z) {
        return Math.max(5, OceanBlockPlacer.findFloorLoaded(world, x, z) + 2);
    }

    private static void trySpawnDrowned(World world, List<EntityPlayer> players, int seaLevel) {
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
            if (!AquaBiomes.isOpenWater(biome)) continue;
            boolean isRiver = AquaBiomes.isRiver(biome);

            AxisAlignedBB capBox = player.boundingBox.expand(80.0D, 32.0D, 80.0D);
            if (world.getEntitiesWithinAABB(EntityDrowned.class, capBox)
                .size() >= MAX_DROWNED_NEAR_PLAYER) {
                continue;
            }

            // 26.4 Drowned: one mob per pack, only in water at least five blocks below sea level in oceans. Rivers
            // use a much higher spawn weight (100 vs 5) and have no minimum depth requirement.
            if (!isRiver && rand.nextInt(4) != 0) continue;

            int maxY = isRiver ? seaLevel - 1 : seaLevel - 6;
            int minY = lowestWaterY(world, sx, sz);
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

            EntityDrowned drowned = new EntityDrowned(world);
            drowned.setLocationAndAngles(sx + 0.5D, sy, sz + 0.5D, rand.nextFloat() * 360.0F, 0.0F);
            if (canPlace(world, drowned)) {
                drowned.onSpawnWithEgg(null);
                world.spawnEntityInWorld(drowned);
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
            int minY = lowestWaterY(world, sx, sz);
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
            if (canPlace(world, guardian)) {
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
                if (canPlace(world, guard)) {
                    world.spawnEntityInWorld(guard);
                    break;
                }
            }
        }
    }

    /** 26.4: these mobs share one cap with every other monster within 128 blocks of the player. */
    @SuppressWarnings("unchecked")
    private static boolean isMonsterCapReached(World world, EntityPlayer player) {
        int left = EnumCreatureType.monster.getMaxNumberOfCreature();
        for (Entity entity : (List<Entity>) world.loadedEntityList) {
            if (entity.isDead || !entity.isCreatureType(EnumCreatureType.monster, true)
                || entity instanceof EntityLiving && ((EntityLiving) entity).isNoDespawnRequired()) continue;
            double dx = player.posX - entity.posX;
            double dz = player.posZ - entity.posZ;
            if (dx * dx + dz * dz < MONSTER_CAP_RANGE * MONSTER_CAP_RANGE && --left <= 0) return true;
        }
        return false;
    }

    /** Collision check plus Forge's spawn event, so mods that restrict spawning also control ours. */
    private static boolean canPlace(World world, EntityLiving entity) {
        return world.checkNoEntityCollision(entity.boundingBox)
            && world.getCollidingBoundingBoxes(entity, entity.boundingBox)
                .isEmpty()
            && ForgeEventFactory
                .canEntitySpawn(entity, world, (float) entity.posX, (float) entity.posY, (float) entity.posZ)
                != Event.Result.DENY;
    }

    /**
     * Keeps fish around every player. 26.4 tries every chunk on every tick, so its water refills within seconds; here
     * a pass tries many columns and stops at the first school.
     */
    private static void trySpawnFish(World world, List<EntityPlayer> players, int seaLevel) {
        Random rand = world.rand;
        for (EntityPlayer player : players) {
            int cap = ConfigHandler.OceanConfig.maxFish;
            int count = countFishAround(world, player);
            if (count >= cap) continue;
            int px = MathHelper.floor_double(player.posX);
            int pz = MathHelper.floor_double(player.posZ);
            for (int attempt = 0; attempt < FISH_ATTEMPTS; attempt++) {
                double angle = rand.nextDouble() * Math.PI * 2.0D;
                // Closer than the 24 blocks of 26.4: fish are hard to see from there through 1.7.10 water.
                double dist = 14.0D + rand.nextDouble() * 26.0D;
                int sx = px + MathHelper.floor_double(Math.cos(angle) * dist);
                int sz = pz + MathHelper.floor_double(Math.sin(angle) * dist);
                if (!world.blockExists(sx, seaLevel, sz)) continue;

                BiomeGenBase biome = world.getBiomeGenForCoords(sx, sz);
                if (!AquaBiomes.isOcean(biome) && !AquaBiomes.isRiver(biome) && !AquaBiomes.isMangroveSwamp(biome)) {
                    continue;
                }
                // 26.4 also thins out river fish (#reduce_water_ambient_spawns): narrow water looks crowded sooner.
                if (AquaBiomes.isRiver(biome) && count >= cap / 2) continue;
                int sy = pickFishY(world, sx, sz, seaLevel, rand);
                if (sy < 0 || world.getClosestPlayer(sx + 0.5D, sy, sz + 0.5D, 14.0D) != null) continue;
                if (spawnSchool(world, biome, sx, sy, sz, rand)) break;
            }
        }
    }

    /**
     * Axolotls of the lush caves: 26.4 spawns groups of four to six in water above clay and allows five around a
     * player.
     */
    private static void trySpawnAxolotls(World world, List<EntityPlayer> players) {
        Random rand = world.rand;
        for (EntityPlayer player : players) {
            if (world.getEntitiesWithinAABB(EntityAxolotl.class, player.boundingBox.expand(96.0D, 64.0D, 96.0D))
                .size() >= MAX_AXOLOTLS_NEAR_PLAYER) continue;
            int px = MathHelper.floor_double(player.posX);
            int pz = MathHelper.floor_double(player.posZ);
            for (int attempt = 0; attempt < FISH_ATTEMPTS; attempt++) {
                double angle = rand.nextDouble() * Math.PI * 2.0D;
                double dist = 24.0D + rand.nextDouble() * 40.0D;
                int sx = px + MathHelper.floor_double(Math.cos(angle) * dist);
                int sz = pz + MathHelper.floor_double(Math.sin(angle) * dist);
                if (!world.blockExists(sx, 64, sz)) continue;
                int sy = findCavePool(world, sx, sz, rand);
                if (sy > 0 && world.getClosestPlayer(sx + 0.5D, sy, sz + 0.5D, 24.0D) == null
                    && spawnAxolotls(world, sx, sy, sz, rand)) break;
            }
        }
    }

    /**
     * Turtles on the sand of beaches and frogs in swamps. Both spawn in daylight or bright light only and in groups of
     * two to five, as in 26.4.
     */
    private static void trySpawnShoreAnimals(World world, List<EntityPlayer> players, boolean turtles) {
        Random rand = world.rand;
        Class<? extends EntityAmphibian> kind = turtles ? EntityTurtle.class : EntityFrog.class;
        for (EntityPlayer player : players) {
            if (rand.nextInt(SHORE_RARITY) != 0) continue;
            int wild = 0;
            for (Object animal : world.getEntitiesWithinAABB(kind, player.boundingBox.expand(96.0D, 64.0D, 96.0D))) {
                if (!((EntityLiving) animal).isNoDespawnRequired()) wild++;
            }
            int left = (turtles ? MAX_TURTLES_NEAR_PLAYER : MAX_FROGS_NEAR_PLAYER) - wild;
            if (left <= 0) continue;
            int px = MathHelper.floor_double(player.posX);
            int pz = MathHelper.floor_double(player.posZ);
            for (int attempt = 0; attempt < FISH_ATTEMPTS; attempt++) {
                double angle = rand.nextDouble() * Math.PI * 2.0D;
                double dist = 24.0D + rand.nextDouble() * 40.0D;
                int sx = px + MathHelper.floor_double(Math.cos(angle) * dist);
                int sz = pz + MathHelper.floor_double(Math.sin(angle) * dist);
                if (!world.blockExists(sx, 64, sz)) continue;
                int sy = world.getTopSolidOrLiquidBlock(sx, sz);
                if (!isShore(world, sx, sy, sz, turtles)
                    || world.getClosestPlayer(sx + 0.5D, sy, sz + 0.5D, 24.0D) != null) continue;
                if (spawnShoreAnimals(world, sx, sz, turtles, left, rand)) break;
            }
        }
    }

    private static boolean isShore(World world, int x, int y, int z, boolean turtles) {
        if (y <= 0 || world.getFullBlockLightValue(x, y, z) <= 8) return false;
        BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
        if (turtles) {
            return world.isAirBlock(x, y, z) && Math.abs(y - OceanBlockPlacer.seaLevel(world)) <= 4
                && EntityTurtle.isSand(world, x, y - 1, z)
                && (AquaBiomes.isBeach(biome) || AquaBiomes.isOcean(biome) && AquaBiomes.isOpenWater(biome));
        }
        // Swamps are full of grass and flowers, frogs sit between them.
        Material place = world.getBlock(x, y, z)
            .getMaterial();
        if (place.blocksMovement() || place.isLiquid()) return false;
        if (!AquaBiomes.isMangroveSwamp(biome) && !BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.SWAMP)) {
            return false;
        }
        Block ground = world.getBlock(x, y - 1, z);
        return ground == Blocks.grass || ground == biome.topBlock
            || ground == ModBlocks.mud
            || ground == ModBlocks.mangroveRoots
            || ground == ModBlocks.muddyMangroveRoots;
    }

    private static boolean spawnShoreAnimals(World world, int sx, int sz, boolean turtles, int left, Random rand) {
        int wanted = Math.min(left, 2 + rand.nextInt(4));
        boolean spawned = false;
        for (int i = 0; i < wanted; i++) {
            int x = sx + rand.nextInt(6) - rand.nextInt(6);
            int z = sz + rand.nextInt(6) - rand.nextInt(6);
            if (!world.blockExists(x, 64, z)) continue;
            int y = world.getTopSolidOrLiquidBlock(x, z);
            if (!isShore(world, x, y, z, turtles)) continue;
            spawned |= place(world, turtles ? new EntityTurtle(world) : new EntityFrog(world), x, y, z, rand);
        }
        if (spawned && !turtles && rand.nextInt(3) == 0) spawnTadpoles(world, sx, sz, rand);
        return spawned;
    }

    /** 26.4 has tadpoles only from frogspawn. A few in the water next to the frogs make the swamp livelier. */
    private static void spawnTadpoles(World world, int sx, int sz, Random rand) {
        int left = 2 + rand.nextInt(3);
        for (int attempt = 0; attempt < 24 && left > 0; attempt++) {
            int x = sx + rand.nextInt(17) - 8;
            int z = sz + rand.nextInt(17) - 8;
            int y = OceanBlockPlacer.seaLevel(world) - 1;
            if (!world.blockExists(x, y, z) || world.getBlock(x, y, z)
                .getMaterial() != Material.water) continue;
            if (place(world, new EntityTadpole(world), x, y, z, rand)) left--;
        }
    }

    private static boolean place(World world, EntityLiving mob, int x, int y, int z, Random rand) {
        mob.setLocationAndAngles(x + 0.5D, y, z + 0.5D, rand.nextFloat() * 360.0F, 0.0F);
        return canPlace(world, mob) && world.spawnEntityInWorld(mob);
    }

    private static boolean isAxolotlWater(World world, int x, int y, int z) {
        return world.blockExists(x, y, z) && world.getBlock(x, y, z) == Blocks.water
            && world.getBlock(x, y - 1, z) == Blocks.clay;
    }

    private static int findCavePool(World world, int x, int z, Random rand) {
        int found = 0;
        int picked = -1;
        for (int y = Math.min(world.getHeightValue(x, z), 200); y > 4; y--) {
            if (isAxolotlWater(world, x, y, z) && CaveBiomes.get(world, x, y, z) == CaveBiomes.Kind.LUSH
                && rand.nextInt(++found) == 0) picked = y;
        }
        return picked;
    }

    private static boolean spawnAxolotls(World world, int sx, int sy, int sz, Random rand) {
        int[] variants = { EntityAxolotl.randomCommonVariant(rand), EntityAxolotl.randomCommonVariant(rand) };
        int wanted = 4 + rand.nextInt(3);
        int spawned = 0;
        for (int i = 0; i < wanted; i++) {
            int x = sx + rand.nextInt(6) - rand.nextInt(6);
            int z = sz + rand.nextInt(6) - rand.nextInt(6);
            if (!isAxolotlWater(world, x, sy, z)) continue;
            EntityAxolotl axolotl = new EntityAxolotl(world);
            axolotl.setVariant(variants[rand.nextInt(2)]);
            // The first two of a group are grown up.
            if (spawned >= 2) axolotl.setGrowingAge(-24000);
            axolotl.setLocationAndAngles(x + 0.5D, sy + 0.1D, z + 0.5D, rand.nextFloat() * 360.0F, 0.0F);
            if (canPlace(world, axolotl) && world.spawnEntityInWorld(axolotl)) spawned++;
        }
        return spawned > 0;
    }

    private static int countFishAround(World world, EntityPlayer player) {
        double range = EntityAquaFish.DESPAWN_DISTANCE;
        int count = 0;
        for (Object fish : world
            .getEntitiesWithinAABB(EntityAquaFish.class, player.boundingBox.expand(range, range, range))) {
            // Named fish and fish from buckets never despawn and do not count, as in 26.4.
            if (((EntityAquaFish) fish).canDespawn()) count++;
        }
        return count;
    }

    /**
     * Random height with water above, between sea level - 13 and the surface (26.4
     * {@code WaterAnimal.checkSurfaceWaterAnimalSpawnRules}), or -1. Picking among the water cells of the column keeps
     * shallow rivers and mangrove pools from losing most attempts.
     */
    private static int pickFishY(World world, int x, int z, int seaLevel, Random rand) {
        int found = 0;
        int picked = -1;
        boolean waterAbove = false;
        for (int y = seaLevel; y >= Math.max(1, seaLevel - 13); y--) {
            boolean water = world.getBlock(x, y, z)
                .getMaterial() == Material.water;
            if (water && waterAbove && rand.nextInt(++found) == 0) picked = y;
            waterAbove = water;
        }
        return picked;
    }

    private static boolean spawnSchool(World world, BiomeGenBase biome, int sx, int sy, int sz, Random rand) {
        EntityAquaFish leader = null;
        EntityAquaFish template = new EntityAquaFish(world);
        template.pickSpeciesForBiome(biome, sx, sz);
        int species = template.getType();
        float schoolYaw = rand.nextFloat() * 360.0F;
        int schoolSize = schoolSizeFor(species, rand);
        for (int i = 0; i < schoolSize; i++) {
            int x = sx + rand.nextInt(5) - 2;
            int z = sz + rand.nextInt(5) - 2;
            if (!world.blockExists(x, sy, z) || world.getBlock(x, sy, z)
                .getMaterial() != Material.water
                || world.getBlock(x, sy + 1, z)
                    .getMaterial() != Material.water) {
                continue;
            }
            EntityAquaFish fish = leader == null ? template : new EntityAquaFish(world);
            fish.setType(species);
            if (species == EntityAquaFish.TYPE_TROPICAL) {
                fish.setColour(template.getColour());
                fish.setPattern(template.getPatternByte());
            }
            float yaw = schoolYaw + (rand.nextFloat() - 0.5F) * 20.0F;
            fish.setLocationAndAngles(x + 0.5D, sy + 0.2D, z + 0.5D, yaw, 0.0F);
            if (!canPlace(world, fish) || !world.spawnEntityInWorld(fish)) continue;
            if (leader == null) {
                leader = fish;
            } else {
                fish.startFollowing(leader);
            }
        }
        return leader != null;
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
