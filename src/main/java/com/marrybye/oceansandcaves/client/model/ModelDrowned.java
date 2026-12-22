package com.marrybye.oceansandcaves.client.model;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;

import com.marrybye.oceansandcaves.common.entity.EntityDrowned;

/**
 * Exact port of Minecraft 26.4 {@code DrownedModel} (64x64 layout, zombie arms, underwater swimming stroke, and 1-hand
 * trident throw pose via {@code ModelBipedMixin}).
 */
public class ModelDrowned extends ModelBiped {

    public ModelDrowned() {
        this(0.0F);
    }

    /** Creates the model with every box inflated like 26.4 {@code CubeDeformation} (0.25F for the outer layer). */
    public ModelDrowned(float inflation) {
        super(inflation, 0.0F, 64, 64);

        bipedHead = new ModelRenderer(this, 0, 0);
        bipedHead.addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8, inflation);
        bipedHead.setRotationPoint(0.0F, 0.0F, 0.0F);

        bipedHeadwear = new ModelRenderer(this, 32, 0);
        bipedHeadwear.addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8, inflation + 0.5F);
        bipedHeadwear.setRotationPoint(0.0F, 0.0F, 0.0F);

        bipedBody = new ModelRenderer(this, 16, 16);
        bipedBody.addBox(-4.0F, 0.0F, -2.0F, 8, 12, 4, inflation);
        bipedBody.setRotationPoint(0.0F, 0.0F, 0.0F);

        bipedRightArm = new ModelRenderer(this, 40, 16);
        bipedRightArm.addBox(-3.0F, -2.0F, -2.0F, 4, 12, 4, inflation);
        bipedRightArm.setRotationPoint(-5.0F, 2.0F, 0.0F);

        bipedLeftArm = new ModelRenderer(this, 32, 48);
        bipedLeftArm.addBox(-1.0F, -2.0F, -2.0F, 4, 12, 4, inflation);
        bipedLeftArm.setRotationPoint(5.0F, 2.0F, 0.0F);

        bipedRightLeg = new ModelRenderer(this, 0, 16);
        bipedRightLeg.addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, inflation);
        bipedRightLeg.setRotationPoint(-1.9F, 12.0F, 0.0F);

        bipedLeftLeg = new ModelRenderer(this, 16, 48);
        bipedLeftLeg.addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, inflation);
        bipedLeftLeg.setRotationPoint(1.9F, 12.0F, 0.0F);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale) {
        if (entity instanceof EntityDrowned drowned) {
            this.heldItemRight = drowned.getHeldItem() != null ? 1 : 0;
        }
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        if (this.isChild) {
            // 1.21.1 AgeableListModel: a body of half the size with a larger head, like all babies of 1.7.10.
            GL11.glPushMatrix();
            GL11.glScalef(0.75F, 0.75F, 0.75F);
            GL11.glTranslatef(0.0F, 16.0F * scale, 0.0F);
            bipedHead.render(scale);
            GL11.glPopMatrix();
            GL11.glPushMatrix();
            GL11.glScalef(0.5F, 0.5F, 0.5F);
            GL11.glTranslatef(0.0F, 24.0F * scale, 0.0F);
            renderBody(scale);
            GL11.glPopMatrix();
            return;
        }
        bipedHead.render(scale);
        renderBody(scale);
    }

    private void renderBody(float scale) {
        bipedBody.render(scale);
        bipedRightArm.render(scale);
        bipedLeftArm.render(scale);
        bipedRightLeg.render(scale);
        bipedLeftLeg.render(scale);
        bipedHeadwear.render(scale);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale, Entity entity) {
        super.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        if (!(entity instanceof EntityDrowned drowned)) return;

        boolean chargingTrident = drowned.isChargingTrident();
        float partialTicks = ageInTicks - (float) drowned.ticksExisted;
        float swim = drowned.getSwimAmount(partialTicks);

        // Exact 26.4 AnimationUtils.animateZombieArms: idle arms angled at -PI/2.25, aggressive at -PI/1.5.
        if (!chargingTrident) {
            float armDrop = -(float) Math.PI / (drowned.isAggressive() ? 1.5F : 2.25F);
            float swing1 = MathHelper.sin(this.onGround * (float) Math.PI);
            float swing2 = MathHelper.sin((1.0F - (1.0F - this.onGround) * (1.0F - this.onGround)) * (float) Math.PI);
            float xRot = armDrop + swing1 * 1.2F - swing2 * 0.4F;
            float yRot = 0.1F - swing1 * 0.6F;
            this.bipedRightArm.rotateAngleX = xRot;
            this.bipedRightArm.rotateAngleY = -yRot;
            this.bipedRightArm.rotateAngleZ = 0.0F;
            this.bipedLeftArm.rotateAngleX = xRot;
            this.bipedLeftArm.rotateAngleY = yRot;
            this.bipedLeftArm.rotateAngleZ = 0.0F;
            this.bipedRightArm.rotateAngleZ += MathHelper.cos(ageInTicks * 0.09F) * 0.05F + 0.05F;
            this.bipedLeftArm.rotateAngleZ -= MathHelper.cos(ageInTicks * 0.09F) * 0.05F + 0.05F;
            this.bipedRightArm.rotateAngleX += MathHelper.sin(ageInTicks * 0.067F) * 0.05F;
            this.bipedLeftArm.rotateAngleX -= MathHelper.sin(ageInTicks * 0.067F) * 0.05F;
        }

        // Exact 26.4 DrownedModel.setupSwimAnimation:
        if (swim > 0.0F) {
            float armWave = swim * 0.35F * MathHelper.sin(0.1F * ageInTicks);
            if (!chargingTrident) {
                this.bipedRightArm.rotateAngleX = rotLerpRad(
                    swim,
                    this.bipedRightArm.rotateAngleX,
                    (float) (-Math.PI * 4.0D / 5.0D)) + armWave;
                this.bipedRightArm.rotateAngleZ = rotLerpRad(swim, this.bipedRightArm.rotateAngleZ, -0.15F);
            }
            this.bipedLeftArm.rotateAngleX = rotLerpRad(
                swim,
                this.bipedLeftArm.rotateAngleX,
                (float) (-Math.PI * 4.0D / 5.0D)) - armWave;
            this.bipedLeftArm.rotateAngleZ = rotLerpRad(swim, this.bipedLeftArm.rotateAngleZ, 0.15F);

            float legKick = swim * 0.55F * MathHelper.sin(0.1F * ageInTicks);
            this.bipedLeftLeg.rotateAngleX -= legKick;
            this.bipedRightLeg.rotateAngleX += legKick;
            this.bipedHead.rotateAngleX = rotLerpRad(swim, this.bipedHead.rotateAngleX, 0.0F);
            this.bipedHeadwear.rotateAngleX = rotLerpRad(swim, this.bipedHeadwear.rotateAngleX, 0.0F);
        }
    }

    private static float rotLerpRad(float t, float from, float to) {
        float diff = (to - from) % ((float) Math.PI * 2.0F);
        if (diff < -(float) Math.PI) diff += (float) Math.PI * 2.0F;
        if (diff >= (float) Math.PI) diff -= (float) Math.PI * 2.0F;
        return from + t * diff;
    }
}
