package com.marrybye.oceansandcaves.client.handler;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.lwjgl.opengl.GL11;

import com.marrybye.oceansandcaves.client.model.ModelGuardian;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Client-side Elder Guardian Mining Fatigue curse effect (26.4 {@code ElderGuardianParticle}): for 30 ticks a
 * translucent Elder Guardian ghost fades in and out while rotating in front of the camera, and the curse sound plays
 * once when the packet arrives.
 */
public class ElderGuardianEffectHandler {

    private static final ResourceLocation ELDER_TEXTURE = new ResourceLocation(
        "oceansandcaves:textures/entity/guardian/guardian_elder.png");
    private static final int LIFETIME = 30;
    private static final float SCALE = 0.0625F;

    private static ElderGuardianEffectHandler instance;

    private final ModelGuardian model = new ModelGuardian();
    private int age = -1;

    public ElderGuardianEffectHandler() {
        instance = this;
    }

    public static void trigger(boolean playCurseSound) {
        if (instance != null) {
            instance.age = 0;
        }
        if (playCurseSound) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.thePlayer != null && mc.theWorld != null) {
                mc.theWorld.playSound(
                    mc.thePlayer.posX,
                    mc.thePlayer.posY,
                    mc.thePlayer.posZ,
                    "oceansandcaves:entity.elder_guardian.curse",
                    1.0F,
                    1.0F,
                    false);
            }
        }
    }

    public static void tickClient() {
        if (instance == null || instance.age < 0) return;
        instance.age++;
        if (instance.age >= LIFETIME) {
            instance.age = -1;
        }
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        if (this.age < 0) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) return;
        float ageInTicks = (float) this.age + event.partialTicks;
        float ageScale = ageInTicks / (float) LIFETIME;
        if (ageScale < 0.0F || ageScale > 1.0F) return;
        float alpha = 0.05F + 0.5F * (float) Math.sin(ageScale * (float) Math.PI);
        if (alpha <= 0.001F) return;

        float brightnessX = OpenGlHelper.lastBrightnessX;
        float brightnessY = OpenGlHelper.lastBrightnessY;
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_CURRENT_BIT
                | GL11.GL_LIGHTING_BIT
                | GL11.GL_TEXTURE_BIT
                | GL11.GL_TRANSFORM_BIT);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();

        // Camera-space transform matching 26.4 ElderGuardianParticleGroup: the ghost sits in front of the camera,
        // tilts from 60 to -90 degrees over its 30-tick lifetime and fades with 0.05 + 0.5 * sin(pi * age).
        GL11.glRotatef(60.0F - 150.0F * ageScale, 1.0F, 0.0F, 0.0F);
        GL11.glTranslatef(0.0F, 0.238F, -1.489F);
        GL11.glScalef(1.0F, -1.0F, -1.0F);

        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDepthMask(false);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, alpha);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
        mc.getTextureManager()
            .bindTexture(ELDER_TEXTURE);
        this.model.renderGhost(ageInTicks, SCALE);

        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopMatrix();
        GL11.glPopAttrib();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, brightnessX, brightnessY);
    }
}
