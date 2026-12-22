package com.marrybye.oceansandcaves.client.render;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.entity.EntityLivingBase;

import org.lwjgl.opengl.GL11;

/**
 * The red colour of a hurt mob for a layer over its body. 1.7.10 only paints pixels at the depth of the main model, so
 * everything below clothes stays without colour. Call it right after the layer, with the same model and pose.
 */
final class HurtLayer {

    private HurtLayer() {}

    static void render(ModelBase model, EntityLivingBase entity, float limbSwing, float limbAmount, float age,
        float headYaw, float headPitch, float scale) {
        if (entity.hurtTime <= 0 && entity.deathTime <= 0) return;
        setLightmap(false);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthFunc(GL11.GL_EQUAL);
        GL11.glColor4f(entity.getBrightness(1.0F), 0.0F, 0.0F, 0.4F);
        model.render(entity, limbSwing, limbAmount, age, headYaw, headPitch, scale);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        setLightmap(true);
    }

    private static void setLightmap(boolean on) {
        OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        if (on) GL11.glEnable(GL11.GL_TEXTURE_2D);
        else GL11.glDisable(GL11.GL_TEXTURE_2D);
        OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
    }
}
