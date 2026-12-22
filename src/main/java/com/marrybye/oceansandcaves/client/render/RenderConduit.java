package com.marrybye.oceansandcaves.client.render;

import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.marrybye.oceansandcaves.client.model.ModelConduit;
import com.marrybye.oceansandcaves.common.block.TileEntityConduit;

/**
 * Direct port of Minecraft 26.4 {@code ConduitRenderer}: closed rotating shell when inactive; bobbing diagonal-axis
 * cage, dual counter-rotated animated wind rings (22-frame 64x704 strip), and camera-billboarded eye when active.
 */
public class RenderConduit extends TileEntitySpecialRenderer {

    private static final ResourceLocation SHELL = new ResourceLocation(
        "oceansandcaves:textures/entity/conduit/base.png");
    private static final ResourceLocation CAGE = new ResourceLocation(
        "oceansandcaves:textures/entity/conduit/cage.png");
    private static final ResourceLocation WIND = new ResourceLocation(
        "oceansandcaves:textures/entity/conduit/wind.png");
    private static final ResourceLocation VERTICAL_WIND = new ResourceLocation(
        "oceansandcaves:textures/entity/conduit/wind_vertical.png");
    private static final ResourceLocation OPEN_EYE = new ResourceLocation(
        "oceansandcaves:textures/entity/conduit/open_eye.png");
    private static final ResourceLocation CLOSED_EYE = new ResourceLocation(
        "oceansandcaves:textures/entity/conduit/closed_eye.png");

    private static final int WIND_FRAMES = 22;
    /** 26.4 {@code ConduitBlockEntity.getActiveRotation}. */
    private static final float RADIANS_PER_TICK = -0.0375F;
    private static final float DIAG_X = 0.40824828F;
    private static final float DIAG_Y = 0.81649655F;
    private static final float DIAG_Z = 0.40824828F;

    private final ModelConduit model = new ModelConduit();

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTicks) {
        TileEntityConduit conduit = (TileEntityConduit) tile;
        float animTime = conduit.ticks + partialTicks;

        GL11.glPushMatrix();
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);

        if (!conduit.active) {
            GL11.glPushMatrix();
            GL11.glTranslated(x + 0.5D, y + 0.5D, z + 0.5D);
            // 26.4 passes the radians of the active rotation as degrees here: the inactive shell stands still.
            GL11.glRotatef(conduit.activeTicks * RADIANS_PER_TICK, 0.0F, 1.0F, 0.0F);
            GL11.glScalef(1.0F, -1.0F, -1.0F);
            bindTexture(SHELL);
            model.renderShell(0.0625F);
            GL11.glPopMatrix();
        } else {
            float rotation = (conduit.activeTicks + partialTicks) * RADIANS_PER_TICK * (180.0F / (float) Math.PI);
            float hh = MathHelper.sin(animTime * 0.1F) * 0.5F + 0.5F;
            hh = hh * hh + hh;
            double bobY = y + 0.3D + hh * 0.2D;

            // 1. Rotating open cage (exact 26.4 axis (0.5, 1.0, 0.5).normalize()).
            GL11.glPushMatrix();
            GL11.glTranslated(x + 0.5D, bobY, z + 0.5D);
            GL11.glRotatef(rotation, DIAG_X, DIAG_Y, DIAG_Z);
            GL11.glScalef(1.0F, -1.0F, -1.0F);
            GL11.glDisable(GL11.GL_CULL_FACE);
            bindTexture(CAGE);
            model.renderCage(0.0625F);
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glPopMatrix();

            // 2. Outer + inner animated wind rings (22 frames of 64x32 stacked in 64x704 strip).
            int frame = (conduit.ticks / 3) % WIND_FRAMES;
            ResourceLocation windTex = conduit.animationPhase == 1 ? VERTICAL_WIND : WIND;
            bindTexture(windTex);

            GL11.glMatrixMode(GL11.GL_TEXTURE);
            GL11.glPushMatrix();
            GL11.glLoadIdentity();
            GL11.glScalef(1.0F, 1.0F / WIND_FRAMES, 1.0F);
            GL11.glTranslatef(0.0F, frame, 0.0F);
            GL11.glMatrixMode(GL11.GL_MODELVIEW);

            GL11.glDisable(GL11.GL_CULL_FACE);

            GL11.glPushMatrix();
            GL11.glTranslated(x + 0.5D, y + 0.5D, z + 0.5D);
            if (conduit.animationPhase == 1) {
                GL11.glRotatef(90.0F, 1.0F, 0.0F, 0.0F);
            } else if (conduit.animationPhase == 2) {
                GL11.glRotatef(90.0F, 0.0F, 0.0F, 1.0F);
            }
            GL11.glScalef(1.0F, -1.0F, -1.0F);
            model.renderWind(0.0625F);
            GL11.glPopMatrix();

            GL11.glPushMatrix();
            GL11.glTranslated(x + 0.5D, y + 0.5D, z + 0.5D);
            GL11.glScalef(0.875F, 0.875F, 0.875F);
            GL11.glRotatef(180.0F, 1.0F, 0.0F, 0.0F);
            GL11.glRotatef(180.0F, 0.0F, 0.0F, 1.0F);
            GL11.glScalef(1.0F, -1.0F, -1.0F);
            model.renderWind(0.0625F);
            GL11.glPopMatrix();

            GL11.glMatrixMode(GL11.GL_TEXTURE);
            GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_MODELVIEW);

            // 3. Camera-facing eye inside the cage.
            GL11.glPushMatrix();
            GL11.glTranslated(x + 0.5D, bobY, z + 0.5D);
            GL11.glRotatef(-RenderManager.instance.playerViewY, 0.0F, 1.0F, 0.0F);
            GL11.glRotatef(RenderManager.instance.playerViewX, 1.0F, 0.0F, 0.0F);
            float eyeScale = 0.5F * 1.3333334F;
            GL11.glScalef(eyeScale, -eyeScale, eyeScale);
            bindTexture(conduit.isHunting() ? OPEN_EYE : CLOSED_EYE);
            model.renderEye(0.0625F);
            GL11.glPopMatrix();

            GL11.glEnable(GL11.GL_CULL_FACE);
        }

        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopMatrix();
    }
}
