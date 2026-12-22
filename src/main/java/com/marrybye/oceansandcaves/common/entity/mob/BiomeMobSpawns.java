package com.marrybye.oceansandcaves.common.entity.mob;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase.SpawnListEntry;

import com.marrybye.oceansandcaves.OceansAndCaves;
import com.marrybye.oceansandcaves.config.ConfigHandler.CaveConfig;

import cpw.mods.fml.common.Loader;

/**
 * Swaps the entry that the spawner drew for its relative of the place. The spawn lists stay as they are, so the number
 * of monsters does not change and mobs of other mods keep their share.
 */
public final class BiomeMobSpawns {

    private static final String EFR_ENTITIES = "ganymedes01.etfuturum.entities.";
    /** The order in {@link #MOBS}. */
    private static final int ZOMBIE = 0;
    private static final int SKELETON = 1;
    private static final int SPIDER = 2;
    private static final int CREEPER = 3;
    private static final Map<MobTheme, Class<?>[]> MOBS = new EnumMap<>(MobTheme.class);

    static {
        add(
            MobTheme.DESERT,
            BiomeZombie.Husk.class,
            BiomeSkeleton.Parched.class,
            BiomeSpider.Dune.class,
            BiomeCreeper.Sand.class);
        add(
            MobTheme.SWAMP,
            BiomeZombie.Mired.class,
            BiomeSkeleton.Bogged.class,
            BiomeSpider.Marsh.class,
            BiomeCreeper.Bog.class);
        add(
            MobTheme.FROST,
            BiomeZombie.Frostbite.class,
            BiomeSkeleton.Stray.class,
            BiomeSpider.Frost.class,
            BiomeCreeper.Frozen.class);
        add(
            MobTheme.LUSH,
            BiomeZombie.Overgrown.class,
            BiomeSkeleton.Sprouted.class,
            BiomeSpider.Moss.class,
            BiomeCreeper.Blooming.class);
        add(
            MobTheme.HOT,
            BiomeZombie.Scorched.class,
            BiomeSkeleton.Charred.class,
            BiomeSpider.Ember.class,
            BiomeCreeper.Magma.class);
        add(
            MobTheme.SULFUR,
            BiomeZombie.Corroded.class,
            BiomeSkeleton.Caustic.class,
            BiomeSpider.Acid.class,
            BiomeCreeper.Sulfur.class);
    }

    private BiomeMobSpawns() {}

    private static void add(MobTheme theme, Class<?>... mobs) {
        MOBS.put(theme, mobs);
    }

    private static int kind(Class<?> mob) {
        if (mob == EntityZombie.class) return ZOMBIE;
        if (mob == EntitySkeleton.class) return SKELETON;
        if (mob == EntitySpider.class) return SPIDER;
        return mob == EntityCreeper.class ? CREEPER : -1;
    }

    @SuppressWarnings("unchecked")
    public static SpawnListEntry replace(World world, SpawnListEntry entry, int x, int y, int z) {
        if (entry == null || !CaveConfig.spawnBiomeMobs) return entry;
        Class<?> own = efrTwin(entry.entityClass);
        if (own == null) {
            int kind = kind(entry.entityClass);
            if (kind < 0) return entry;
            MobTheme theme = MobTheme.at(world, x, y, z);
            if (theme == null) return entry;
            own = MOBS.get(theme)[kind];
        }
        return new SpawnListEntry(
            (Class<? extends EntityLiving>) own,
            entry.itemWeight,
            entry.minGroupCount,
            entry.maxGroupCount);
    }

    /** The skeleton of the place where the spider lives. */
    static EntitySkeleton riderOf(BiomeSpider spider) {
        for (Class<?>[] mobs : MOBS.values()) {
            if (mobs[SPIDER] != spider.getClass()) continue;
            try {
                return (EntitySkeleton) mobs[SKELETON].getConstructor(World.class)
                    .newInstance(spider.worldObj);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        return new EntitySkeleton(spider.worldObj);
    }

    /** Et Futurum Requiem brings husks and strays too; one kind of each is enough. */
    private static Class<?> efrTwin(Class<?> mob) {
        if (!mob.getName()
            .startsWith(EFR_ENTITIES)) return null;
        return switch (mob.getSimpleName()) {
            case "EntityHusk" -> BiomeZombie.Husk.class;
            case "EntityStray" -> BiomeSkeleton.Stray.class;
            default -> null;
        };
    }

    /**
     * By default Et Futurum Requiem swaps vanilla zombies and skeletons of deserts and snow while they spawn. Its old
     * way, which goes through the spawn lists, was already decided during init, so switching to it now only stops the
     * swap.
     */
    public static void init() {
        if (!CaveConfig.spawnBiomeMobs || !Loader.isModLoaded("etfuturum")) return;
        try {
            Class<?> config = Class.forName("ganymedes01.etfuturum.configuration.configs.ConfigWorld");
            config.getField("oldHuskSpawning")
                .setBoolean(null, true);
            config.getField("oldStraySpawning")
                .setBoolean(null, true);
        } catch (ReflectiveOperationException | RuntimeException e) {
            OceansAndCaves.LOGGER.warn("Husks and strays of Et Futurum Requiem stay beside our own", e);
        }
    }
}
