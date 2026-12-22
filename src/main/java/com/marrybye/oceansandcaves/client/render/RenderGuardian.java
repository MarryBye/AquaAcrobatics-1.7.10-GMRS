package com.marrybye.oceansandcaves.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;

import org.lwjgl.opengl.GL11;

import com.marrybye.oceansandcaves.client.model.ModelGuardian;
import com.marrybye.oceansandcaves.common.entity.EntityGuardian;

/**
 * Direct port of Minecraft 26.4 {@code GuardianRenderer}, including the full spinning color-shifting laser beam
 * ({@code guardian_beam.png}).
 */
public class RenderGuardian extends RenderLiving {

    private static final ResourceLocation NORMAL = new ResourceLocation(
        "oceansandcaves:textures/entity/guardian/guardian.png");
    private static final ResourceLocation ELDER = new ResourceLocation(
        "oceansandcaves:textures/entity/guardian/guardian_elder.png");
    private static final ResourceLocation BEAM = new ResourceLocation(
        "oceansandcaves:textures/entity/guardian/guardian_beam.png");

    public RenderGuardian() {
        super(new ModelGuardian(), 0.5F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return ((EntityGuardian) entity).isElder() ? ELDER : NORMAL;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase entity, float partialTicks) {
        if (((EntityGuardian) entity).isElder()) {
            GL11.glScalef(2.35F, 2.35F, 2.35F);
        }
    }

    @Override
    public void doRender(EntityLiving entity, double x, double y, double z, float entityYaw, float partialTicks) {
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
        if (entity instanceof EntityGuardian guardian) {
            EntityLivingBase target = guardian.getActiveAttackTarget();
            if (target != null) {
                renderBeam(guardian, target, x, y, z, partialTicks);
            }
        }
    }

    private static Vec3 getInterpolatedPos(EntityLivingBase entity, double yOffset, float partialTicks) {
        double px = entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * partialTicks;
        double py = entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * partialTicks + yOffset;
        double pz = entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ) * partialTicks;
        return Vec3.createVectorHelper(px, py, pz);
    }

    private void renderBeam(EntityGuardian guardian, EntityLivingBase target, double x, double y, double z,
        float partialTicks) {
        float attackScale = guardian.getAttackAnimationScale(partialTicks);
        float timeInTicks = guardian.getClientSideAttackTime() + partialTicks;
        float texVOff = timeInTicks * 0.5F % 1.0F;
        float eyeHeight = guardian.getEyeHeight();

        Vec3 targetPos = getInterpolatedPos(target, target.height * 0.5D, partialTicks);
        Vec3 startPos = getInterpolatedPos(guardian, eyeHeight, partialTicks);
        Vec3 beamVec = startPos.subtract(targetPos); // target - start in 1.7.10 Vec3.subtract!
        // Note: in 1.7.10 Vec3.subtract(other) returns (other - this)!
        double length = beamVec.lengthVector() + 1.0D;
        beamVec = beamVec.normalize();

        float xRot = (float) Math.acos(beamVec.yCoord);
        float yRot = (float) (Math.PI / 2.0D) - (float) Math.atan2(beamVec.zCoord, beamVec.xCoord);

        float savedBrightnessX = OpenGlHelper.lastBrightnessX;
        float savedBrightnessY = OpenGlHelper.lastBrightnessY;
        boolean blendWasEnabled = GL11.glIsEnabled(GL11.GL_BLEND);

        GL11.glPushMatrix();
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glTranslated(x, y + eyeHeight, z);
        GL11.glRotatef(yRot * (180.0F / (float) Math.PI), 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(xRot * (180.0F / (float) Math.PI), 1.0F, 0.0F, 0.0F);

        bindTexture(BEAM);
        GL11.glTexParameterf(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        GL11.glTexParameterf(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDepthMask(true);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);

        float rot = timeInTicks * 0.05F * -1.5F;
        float colorScale = attackScale * attackScale;
        int red = 64 + (int) (colorScale * 191.0F);
        int green = 32 + (int) (colorScale * 191.0F);
        int blue = 128 - (int) (colorScale * 64.0F);

        double wnx = MathHelper.cos(rot + (float) (Math.PI * 3.0D / 4.0D)) * 0.282D;
        double wnz = MathHelper.sin(rot + (float) (Math.PI * 3.0D / 4.0D)) * 0.282D;
        double enx = MathHelper.cos(rot + (float) (Math.PI / 4.0D)) * 0.282D;
        double enz = MathHelper.sin(rot + (float) (Math.PI / 4.0D)) * 0.282D;
        double wsx = MathHelper.cos(rot + (float) (Math.PI * 5.0D / 4.0D)) * 0.282D;
        double wsz = MathHelper.sin(rot + (float) (Math.PI * 5.0D / 4.0D)) * 0.282D;
        double esx = MathHelper.cos(rot + (float) (Math.PI * 7.0D / 4.0D)) * 0.282D;
        double esz = MathHelper.sin(rot + (float) (Math.PI * 7.0D / 4.0D)) * 0.282D;

        double wx = MathHelper.cos(rot + (float) Math.PI) * 0.2D;
        double wz = MathHelper.sin(rot + (float) Math.PI) * 0.2D;
        double ex = MathHelper.cos(rot) * 0.2D;
        double ez = MathHelper.sin(rot) * 0.2D;
        double nx = MathHelper.cos(rot + (float) (Math.PI / 2.0D)) * 0.2D;
        double nz = MathHelper.sin(rot + (float) (Math.PI / 2.0D)) * 0.2D;
        double sx = MathHelper.cos(rot + (float) (Math.PI * 3.0D / 2.0D)) * 0.2D;
        double sz = MathHelper.sin(rot + (float) (Math.PI * 3.0D / 2.0D)) * 0.2D;

        double minV = -1.0D + texVOff;
        double maxV = minV + length * 2.5D;

        Tessellator tess = Tessellator.instance;
        tess.startDrawingQuads();
        tess.setColorRGBA(red, green, blue, 255);
        tess.setNormal(0.0F, 1.0F, 0.0F);

        tess.addVertexWithUV(wx, length, wz, 0.4999D, maxV);
        tess.addVertexWithUV(wx, 0.0D, wz, 0.4999D, minV);
        tess.addVertexWithUV(ex, 0.0D, ez, 0.0D, minV);
        tess.addVertexWithUV(ex, length, ez, 0.0D, maxV);

        tess.addVertexWithUV(nx, length, nz, 0.4999D, maxV);
        tess.addVertexWithUV(nx, 0.0D, nz, 0.4999D, minV);
        tess.addVertexWithUV(sx, 0.0D, sz, 0.0D, minV);
        tess.addVertexWithUV(sx, length, sz, 0.0D, maxV);

        double vBase = (MathHelper.floor_float(timeInTicks) & 1) == 0 ? 0.5D : 0.0D;
        tess.addVertexWithUV(wnx, length, wnz, 0.5D, vBase + 0.5D);
        tess.addVertexWithUV(enx, length, enz, 1.0D, vBase + 0.5D);
        tess.addVertexWithUV(esx, length, esz, 1.0D, vBase);
        tess.addVertexWithUV(wsx, length, wsz, 0.5D, vBase);
        tess.draw();

        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopAttrib();
        GL11.glPopMatrix();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, savedBrightnessX, savedBrightnessY);
        if (blendWasEnabled) {
            GL11.glEnable(GL11.GL_BLEND);
        } else {
            GL11.glDisable(GL11.GL_BLEND);
        }
    }
}
