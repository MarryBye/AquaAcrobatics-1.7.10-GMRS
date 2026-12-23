package com.marrybye.oceansandcaves.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderEnderman;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

public class RenderBiomeEnderman extends RenderEnderman {

    private static final float FULL_LIGHT = 240.0F;

    private final BiomeTexture texture;
    private final BiomeTexture eyes;

    public RenderBiomeEnderman(String name) {
        this.texture = new BiomeTexture("enderman/" + name);
        this.eyes = new BiomeTexture("enderman/" + name + "_eyes");
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityEnderman enderman) {
        return this.texture.of(enderman);
    }

    /** Opaque like the eyes of the biome spiders: added light would wash out on a pale body. */
    @Override
    protected int shouldRenderPass(EntityEnderman enderman, int pass, float partialTicks) {
        if (pass != 0 || enderman.isInvisible()) return -1;
        bindTexture(this.eyes.of(enderman));
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, FULL_LIGHT, FULL_LIGHT);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        return 1;
    }
}
