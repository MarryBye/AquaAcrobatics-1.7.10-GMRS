package com.marrybye.oceansandcaves.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderSpider;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

public class RenderBiomeSpider extends RenderSpider {

    private static final float FULL_LIGHT = 240.0F;

    private final ResourceLocation texture;
    private final ResourceLocation eyes;

    public RenderBiomeSpider(String name) {
        this.texture = new ResourceLocation("oceansandcaves:textures/entity/spider/" + name + ".png");
        this.eyes = new ResourceLocation("oceansandcaves:textures/entity/spider/" + name + "_eyes.png");
    }

    @Override
    protected ResourceLocation getEntityTexture(EntitySpider spider) {
        return this.texture;
    }

    /** Unlike the red eyes of the vanilla spider these are opaque: added light would wash out on a pale body. */
    @Override
    protected int shouldRenderPass(EntitySpider spider, int pass, float partialTicks) {
        if (pass != 0 || spider.isInvisible()) return -1;
        bindTexture(this.eyes);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, FULL_LIGHT, FULL_LIGHT);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        return 1;
    }
}
