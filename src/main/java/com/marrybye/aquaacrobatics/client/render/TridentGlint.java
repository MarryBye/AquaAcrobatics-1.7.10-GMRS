package com.marrybye.aquaacrobatics.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.marrybye.aquaacrobatics.client.model.ModelTrident;

/** Renders the vanilla enchanted item glint overlay over the 3D trident model. */
public final class TridentGlint {

    private static final ResourceLocation GLINT = new ResourceLocation("textures/misc/enchanted_item_glint.png");

    private TridentGlint() {}

    public static void render(ModelTrident model, ItemStack stack) {
        if (model == null || stack == null || !stack.isItemEnchanted()) return;
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_CURRENT_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_TEXTURE_BIT);
        GL11.glPushMatrix();
        GL11.glDepthFunc(GL11.GL_EQUAL);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDepthMask(false);
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(GLINT);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_COLOR, GL11.GL_ONE);
        GL11.glColor4f(0.5F, 0.25F, 0.8F, 1.0F);

        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glPushMatrix();
        for (int pass = 0; pass < 2; pass++) {
            GL11.glLoadIdentity();
            GL11.glScalef(0.5F, 0.5F, 1.0F);
            float t = (float) (Minecraft.getSystemTime() % (3000L + pass * 1873L)) / (3000.0F + pass * 1873.0F);
            GL11.glTranslatef(t * 2.0F, t * 2.0F, 0.0F);
            GL11.glRotatef(30.0F, 0.0F, 0.0F, 1.0F);
            model.render(null, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0625F);
        }
        GL11.glPopMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }
}
