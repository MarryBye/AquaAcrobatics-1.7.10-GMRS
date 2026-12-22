package com.marrybye.oceansandcaves.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

/** Draws the glowing parts of a mob a second time, at full light and without shading. */
final class GlowLayer {

    private static final float FULL_LIGHT = 240.0F;

    private GlowLayer() {}

    static void render(ResourceLocation texture, ModelBase model, EntityLivingBase entity, float limbSwing,
        float limbAmount, float age, float headYaw, float headPitch, float scale) {
        if (entity.isInvisible()) return;
        float lightX = OpenGlHelper.lastBrightnessX;
        float lightY = OpenGlHelper.lastBrightnessY;
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(texture);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, FULL_LIGHT, FULL_LIGHT);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        model.render(entity, limbSwing, limbAmount, age, headYaw, headPitch, scale);
        GL11.glEnable(GL11.GL_LIGHTING);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
    }
}
