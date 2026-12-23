package com.marrybye.oceansandcaves.client.render;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import com.marrybye.oceansandcaves.common.entity.EntityLooks;
import com.marrybye.oceansandcaves.config.ConfigHandler;

/** Client side of {@link EntityLooks}: swaps the vanilla texture of an animal for the one of its look. */
public final class EntityTextures {

    private static final int ALL = EntityLooks.NAMES.length;
    /**
     * By entity id, because the packet arrives on the network thread before the animal itself joins the world. Ids are
     * never used twice while a server runs.
     */
    private static final Map<Integer, Integer> BY_ID = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, ResourceLocation[]> TEXTURES = new HashMap<>();

    static {
        add("textures/entity/cow/cow.png", EntityLooks.CLIMATES, "cow/cow_", "");
        add("textures/entity/pig/pig.png", EntityLooks.CLIMATES, "pig/pig_", "");
        add("textures/entity/chicken.png", EntityLooks.CLIMATES, "chicken/chicken_", "");
        add("textures/entity/sheep/sheep.png", EntityLooks.CLIMATES, "sheep/sheep_", "");
        add("textures/entity/wolf/wolf.png", EntityLooks.CLIMATES, "wolf/wolf_", "");
        add("textures/entity/wolf/wolf_tame.png", EntityLooks.CLIMATES, "wolf/wolf_", "_tame");
        add("textures/entity/wolf/wolf_angry.png", EntityLooks.CLIMATES, "wolf/wolf_", "_angry");
        add("textures/entity/squid.png", EntityLooks.SURFACE, "squid/squid_", "");
        add("textures/entity/bat.png", ALL, "bat/bat_", "");
        add(RenderTurtle.TEXTURE, EntityLooks.SURFACE, "turtle/turtle_", "");
        add(RenderTurtle.BABY_TEXTURE, EntityLooks.SURFACE, "turtle/turtle_baby_", "");
        add(RenderFrog.TEXTURE, ALL, "frog/frog_", "");
        add(RenderTadpole.TEXTURE, ALL, "tadpole/tadpole_", "");
    }

    private EntityTextures() {}

    private static void add(String vanilla, int looks, String prefix, String suffix) {
        ResourceLocation[] own = new ResourceLocation[looks];
        for (int i = 1; i < own.length; i++) {
            own[i] = new ResourceLocation(
                "oceansandcaves:textures/entity/" + prefix + EntityLooks.NAMES[i] + suffix + ".png");
        }
        TEXTURES.put(new ResourceLocation(vanilla), own);
    }

    public static void receive(int entityId, int look) {
        if (look > 0 && look < EntityLooks.NAMES.length) BY_ID.put(entityId, look);
    }

    public static void clear() {
        BY_ID.clear();
    }

    static int look(Entity entity) {
        return entity == null ? 0 : BY_ID.getOrDefault(entity.getEntityId(), 0);
    }

    /** Animals with an own texture from another mod keep it: only the vanilla ones are in the table. */
    public static ResourceLocation replace(Entity entity, ResourceLocation vanilla) {
        if (!ConfigHandler.MiscellaneousConfig.climateAnimals || entity == null) return vanilla;
        int look = look(entity);
        if (look == 0) return vanilla;
        ResourceLocation[] own = TEXTURES.get(vanilla);
        return own == null || look >= own.length ? vanilla : own[look];
    }
}
