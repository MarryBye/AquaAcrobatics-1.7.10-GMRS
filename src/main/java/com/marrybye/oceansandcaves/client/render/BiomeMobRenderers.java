package com.marrybye.oceansandcaves.client.render;

import net.minecraft.client.model.ModelSkeleton;
import net.minecraft.client.model.ModelZombie;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderSnowball;
import net.minecraft.entity.Entity;

import com.marrybye.oceansandcaves.client.model.ModelBogged;
import com.marrybye.oceansandcaves.client.model.ModelFrostbite;
import com.marrybye.oceansandcaves.client.model.ModelParched;
import com.marrybye.oceansandcaves.client.model.ModelSkeletonClothes;
import com.marrybye.oceansandcaves.common.entity.mob.BiomeCreeper;
import com.marrybye.oceansandcaves.common.entity.mob.BiomeSkeleton;
import com.marrybye.oceansandcaves.common.entity.mob.BiomeSpider;
import com.marrybye.oceansandcaves.common.entity.mob.BiomeZombie;
import com.marrybye.oceansandcaves.common.entity.mob.EntityIceBall;
import com.marrybye.oceansandcaves.common.item.ModItems;

import cpw.mods.fml.client.registry.RenderingRegistry;

public final class BiomeMobRenderers {

    /** 26.4 {@code EntityTypes.HUSK} renders the husk a little larger than a zombie. */
    private static final float HUSK_SIZE = 1.0625F;

    private BiomeMobRenderers() {}

    private static void add(Class<? extends Entity> mob, Render render) {
        RenderingRegistry.registerEntityRenderingHandler(mob, render);
    }

    private static RenderBiomeBiped zombie(String name) {
        return new RenderBiomeBiped(new ModelZombie(), "zombie/" + name);
    }

    private static RenderBiomeBiped skeleton(String name) {
        return new RenderBiomeBiped(new ModelSkeleton(), "skeleton/" + name);
    }

    private static RenderBiomeBiped clothed(RenderBiomeBiped render, String name, float inflation) {
        return render.clothes(new ModelSkeletonClothes(inflation), "skeleton/" + name + "_overlay");
    }

    public static void register() {
        add(BiomeZombie.Husk.class, zombie("husk").size(HUSK_SIZE));
        add(BiomeZombie.Mired.class, zombie("mired"));
        add(
            BiomeZombie.Frostbite.class,
            new RenderBiomeBiped(new ModelFrostbite(0.0F), "zombie/frostbite")
                .clothes(new ModelFrostbite(0.25F), "zombie/frostbite_outer_layer")
                .bareChildren());
        add(BiomeZombie.Overgrown.class, zombie("overgrown").glow("zombie/overgrown_glow"));
        add(BiomeZombie.Scorched.class, zombie("scorched").glow("zombie/scorched_glow"));
        add(BiomeZombie.Corroded.class, zombie("corroded"));

        add(BiomeSkeleton.Parched.class, new RenderBiomeBiped(new ModelParched(), "skeleton/parched"));
        add(
            BiomeSkeleton.Bogged.class,
            clothed(new RenderBiomeBiped(new ModelBogged(), "skeleton/bogged"), "bogged", 0.2F));
        add(BiomeSkeleton.Stray.class, clothed(skeleton("stray"), "stray", 0.25F));
        add(
            BiomeSkeleton.Sprouted.class,
            clothed(skeleton("sprouted"), "sprouted", 0.25F).clothesGlow("skeleton/sprouted_overlay_glow"));
        add(BiomeSkeleton.Charred.class, skeleton("charred").glow("skeleton/charred_glow"));
        add(BiomeSkeleton.Caustic.class, clothed(skeleton("caustic").glow("skeleton/caustic_glow"), "caustic", 0.25F));

        add(BiomeSpider.Dune.class, new RenderBiomeSpider("dune"));
        add(BiomeSpider.Marsh.class, new RenderBiomeSpider("marsh"));
        add(BiomeSpider.Frost.class, new RenderBiomeSpider("frost"));
        add(BiomeSpider.Moss.class, new RenderBiomeSpider("moss"));
        add(BiomeSpider.Ember.class, new RenderBiomeSpider("ember"));
        add(BiomeSpider.Acid.class, new RenderBiomeSpider("acid"));

        add(BiomeCreeper.Sand.class, new RenderBiomeCreeper("sand", false));
        add(BiomeCreeper.Bog.class, new RenderBiomeCreeper("bog", false));
        add(BiomeCreeper.Frozen.class, new RenderBiomeCreeper("frozen", false));
        add(BiomeCreeper.Blooming.class, new RenderBiomeCreeper("blooming", true));
        add(BiomeCreeper.Magma.class, new RenderBiomeCreeper("magma", true));
        add(BiomeCreeper.Sulfur.class, new RenderBiomeCreeper("sulfur", false));

        add(EntityIceBall.class, new RenderSnowball(ModItems.iceBall));
    }
}
