package com.marrybye.oceansandcaves.client.render;

import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

/** A texture of a biome mob in its two looks, {@code name.png} and {@code name_2.png}. */
final class BiomeTexture {

    private final ResourceLocation first;
    private final ResourceLocation second;

    BiomeTexture(String name) {
        this.first = new ResourceLocation("oceansandcaves:textures/entity/" + name + ".png");
        this.second = new ResourceLocation("oceansandcaves:textures/entity/" + name + "_2.png");
    }

    ResourceLocation of(Entity entity) {
        return EntityTextures.look(entity) == 0 ? this.first : this.second;
    }
}
