package com.marrybye.oceansandcaves.common.entity;

import net.minecraft.entity.Entity;

import com.marrybye.oceansandcaves.OceansAndCaves;
import com.marrybye.oceansandcaves.common.entity.mob.BiomeCreeper;
import com.marrybye.oceansandcaves.common.entity.mob.BiomeSkeleton;
import com.marrybye.oceansandcaves.common.entity.mob.BiomeSpider;
import com.marrybye.oceansandcaves.common.entity.mob.BiomeZombie;
import com.marrybye.oceansandcaves.common.entity.mob.EntityIceBall;

import cpw.mods.fml.common.registry.EntityRegistry;

public final class ModEntities {

    private ModEntities() {}

    public static void init() {
        int id = 0;
        EntityRegistry.registerModEntity(EntityAquaFish.class, "aqua_fish", id++, OceansAndCaves.instance, 64, 3, true);
        EntityRegistry.registerModEntity(EntityDrowned.class, "drowned", id++, OceansAndCaves.instance, 80, 3, true);
        EntityRegistry.registerModEntity(EntityGuardian.class, "guardian", id++, OceansAndCaves.instance, 80, 3, true);
        EntityRegistry.registerModEntity(
            EntityThrownTrident.class,
            "thrown_trident",
            id++,
            OceansAndCaves.instance,
            64,
            20,
            false);
        EntityRegistry.registerModEntity(
            EntityFallingStalactite.class,
            "falling_stalactite",
            id++,
            OceansAndCaves.instance,
            160,
            20,
            true);
        EntityRegistry.registerModEntity(EntityAxolotl.class, "axolotl", id++, OceansAndCaves.instance, 160, 3, true);
        EntityRegistry
            .registerModEntity(EntitySulfurCube.class, "sulfur_cube", id++, OceansAndCaves.instance, 160, 3, true);
        id = mob(id, "husk", BiomeZombie.Husk.class);
        id = mob(id, "mired", BiomeZombie.Mired.class);
        id = mob(id, "frostbite", BiomeZombie.Frostbite.class);
        id = mob(id, "overgrown", BiomeZombie.Overgrown.class);
        id = mob(id, "scorched", BiomeZombie.Scorched.class);
        id = mob(id, "corroded", BiomeZombie.Corroded.class);
        id = mob(id, "parched", BiomeSkeleton.Parched.class);
        id = mob(id, "bogged", BiomeSkeleton.Bogged.class);
        id = mob(id, "stray", BiomeSkeleton.Stray.class);
        id = mob(id, "sprouted", BiomeSkeleton.Sprouted.class);
        id = mob(id, "charred", BiomeSkeleton.Charred.class);
        id = mob(id, "caustic", BiomeSkeleton.Caustic.class);
        id = mob(id, "dune_spider", BiomeSpider.Dune.class);
        id = mob(id, "marsh_spider", BiomeSpider.Marsh.class);
        id = mob(id, "frost_spider", BiomeSpider.Frost.class);
        id = mob(id, "moss_spider", BiomeSpider.Moss.class);
        id = mob(id, "ember_spider", BiomeSpider.Ember.class);
        id = mob(id, "acid_spider", BiomeSpider.Acid.class);
        id = mob(id, "sand_creeper", BiomeCreeper.Sand.class);
        id = mob(id, "bog_creeper", BiomeCreeper.Bog.class);
        id = mob(id, "frozen_creeper", BiomeCreeper.Frozen.class);
        id = mob(id, "blooming_creeper", BiomeCreeper.Blooming.class);
        id = mob(id, "magma_creeper", BiomeCreeper.Magma.class);
        id = mob(id, "sulfur_creeper", BiomeCreeper.Sulfur.class);
        EntityRegistry.registerModEntity(EntityIceBall.class, "ice_ball", id, OceansAndCaves.instance, 64, 10, true);
    }

    /** The range and the rate of the vanilla monsters. */
    private static int mob(int id, String name, Class<? extends Entity> type) {
        EntityRegistry.registerModEntity(type, name, id, OceansAndCaves.instance, 80, 3, true);
        return id + 1;
    }
}
