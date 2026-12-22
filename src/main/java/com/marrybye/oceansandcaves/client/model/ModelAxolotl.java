package com.marrybye.oceansandcaves.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;

import com.marrybye.oceansandcaves.common.entity.EntityAxolotl;

/** 26.4 {@code AdultAxolotlModel}. */
public class ModelAxolotl extends ModelBase {

    private static final float PI = (float) Math.PI;
    private static final float FUDGE = 0.001F;

    private final ModelRenderer body;
    private final ModelRenderer head;
    private final ModelRenderer tail;
    private final ModelRenderer leftHindLeg;
    private final ModelRenderer rightHindLeg;
    private final ModelRenderer leftFrontLeg;
    private final ModelRenderer rightFrontLeg;
    private final ModelRenderer topGills;
    private final ModelRenderer leftGills;
    private final ModelRenderer rightGills;
    private final ModelRenderer[] parts;
    private float partialTicks;

    public ModelAxolotl() {
        this.textureWidth = 64;
        this.textureHeight = 64;
        this.body = part(0, 11, 0.0F, 19.5F, 5.0F);
        this.body.addBox(-4.0F, -2.0F, -9.0F, 8, 4, 10);
        this.body.setTextureOffset(2, 17)
            .addBox(0.0F, -3.0F, -8.0F, 0, 5, 9);
        this.head = part(0, 1, 0.0F, 0.0F, -9.0F);
        this.head.addBox(-4.0F, -3.0F, -5.0F, 8, 5, 5, FUDGE);
        this.topGills = part(3, 37, 0.0F, -3.0F, -1.0F);
        this.topGills.addBox(-4.0F, -3.0F, 0.0F, 8, 3, 0, FUDGE);
        this.leftGills = part(0, 40, -4.0F, 0.0F, -1.0F);
        this.leftGills.addBox(-3.0F, -5.0F, 0.0F, 3, 7, 0, FUDGE);
        this.rightGills = part(11, 40, 4.0F, 0.0F, -1.0F);
        this.rightGills.addBox(0.0F, -5.0F, 0.0F, 3, 7, 0, FUDGE);
        this.rightHindLeg = part(2, 13, -3.5F, 1.0F, -1.0F);
        this.rightHindLeg.addBox(-2.0F, 0.0F, 0.0F, 3, 5, 0, FUDGE);
        this.leftHindLeg = part(2, 13, 3.5F, 1.0F, -1.0F);
        this.leftHindLeg.addBox(-1.0F, 0.0F, 0.0F, 3, 5, 0, FUDGE);
        this.rightFrontLeg = part(2, 13, -3.5F, 1.0F, -8.0F);
        this.rightFrontLeg.addBox(-2.0F, 0.0F, 0.0F, 3, 5, 0, FUDGE);
        this.leftFrontLeg = part(2, 13, 3.5F, 1.0F, -8.0F);
        this.leftFrontLeg.addBox(-1.0F, 0.0F, 0.0F, 3, 5, 0, FUDGE);
        this.tail = part(2, 19, 0.0F, 0.0F, 1.0F);
        this.tail.addBox(0.0F, -3.0F, 0.0F, 0, 5, 12);
        this.head.addChild(this.topGills);
        this.head.addChild(this.leftGills);
        this.head.addChild(this.rightGills);
        this.body.addChild(this.head);
        this.body.addChild(this.rightHindLeg);
        this.body.addChild(this.leftHindLeg);
        this.body.addChild(this.rightFrontLeg);
        this.body.addChild(this.leftFrontLeg);
        this.body.addChild(this.tail);
        this.parts = new ModelRenderer[] { this.body, this.head, this.tail, this.leftHindLeg, this.rightHindLeg,
            this.leftFrontLeg, this.rightFrontLeg, this.topGills, this.leftGills, this.rightGills };
    }

    private ModelRenderer part(int u, int v, float x, float y, float z) {
        ModelRenderer part = new ModelRenderer(this, u, v);
        part.setRotationPoint(x, y, z);
        return part;
    }

    @Override
    public void setLivingAnimations(EntityLivingBase entity, float limbSwing, float limbSwingAmount,
        float partialTicks) {
        this.partialTicks = partialTicks;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch,
        float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, age, headYaw, headPitch, scale, entity);
        if (!this.isChild) {
            this.body.render(scale);
            return;
        }
        // 1.21.1 AgeableListModel: babies have half the size.
        GL11.glPushMatrix();
        GL11.glScalef(0.5F, 0.5F, 0.5F);
        GL11.glTranslatef(0.0F, 24.0F * scale, 0.0F);
        this.body.render(scale);
        GL11.glPopMatrix();
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch,
        float scale, Entity entity) {
        for (ModelRenderer part : this.parts) {
            part.rotateAngleX = 0.0F;
            part.rotateAngleY = 0.0F;
            part.rotateAngleZ = 0.0F;
        }
        this.body.rotationPointY = 19.5F;
        this.body.rotateAngleY = headYaw * PI / 180.0F;
        EntityAxolotl axolotl = (EntityAxolotl) entity;
        float dead = axolotl.getAnimation(0, this.partialTicks);
        float water = axolotl.getAnimation(1, this.partialTicks);
        float ground = axolotl.getAnimation(2, this.partialTicks);
        float moving = axolotl.getAnimation(3, this.partialTicks);
        swim(age, headPitch, Math.min(moving, water));
        hover(age, Math.min(1.0F - moving, water));
        crawl(age, Math.min(moving, ground));
        lie(age, Math.min(1.0F - moving, ground));
        playDead(dead);
        mirrorLegs(1.0F - Math.min(ground, moving));
    }

    private void lie(float age, float factor) {
        float time = age * 0.09F;
        float sine = MathHelper.sin(time);
        float cosine = MathHelper.cos(time);
        float movement = sine * sine - 2.0F * sine;
        float movement2 = cosine * cosine - 3.0F * sine;
        this.head.rotateAngleX += -0.09F * movement * factor;
        this.head.rotateAngleZ += -0.2F * factor;
        this.tail.rotateAngleY += (-0.1F + 0.1F * movement) * factor;
        spreadGills((0.6F + 0.05F * movement2) * factor);
        this.leftHindLeg.rotateAngleX += 1.1F * factor;
        this.leftHindLeg.rotateAngleY += factor;
        this.leftFrontLeg.rotateAngleX += 0.8F * factor;
        this.leftFrontLeg.rotateAngleY += 2.3F * factor;
        this.leftFrontLeg.rotateAngleZ -= 0.5F * factor;
    }

    private void spreadGills(float angle) {
        this.topGills.rotateAngleX += angle;
        this.leftGills.rotateAngleY -= angle;
        this.rightGills.rotateAngleY += angle;
    }

    private void crawl(float age, float factor) {
        float time = age * 0.11F;
        float cosine = MathHelper.cos(time);
        float hindSway = (cosine * cosine - 2.0F * cosine) / 5.0F;
        float frontSway = 0.7F * cosine;
        float bend = 0.09F * cosine * factor;
        this.head.rotateAngleY += bend;
        this.tail.rotateAngleY += bend;
        spreadGills((0.6F - 0.08F * (cosine * cosine + 2.0F * MathHelper.sin(time))) * factor);
        float hind = 0.9424779F * factor;
        float front = 1.0995574F * factor;
        this.leftHindLeg.rotateAngleX += hind;
        this.leftHindLeg.rotateAngleY += (1.5F - hindSway) * factor;
        this.leftHindLeg.rotateAngleZ += -0.1F * factor;
        this.leftFrontLeg.rotateAngleX += front;
        this.leftFrontLeg.rotateAngleY += (PI / 2.0F - frontSway) * factor;
        this.rightHindLeg.rotateAngleX += hind;
        this.rightHindLeg.rotateAngleY += (-1.0F - hindSway) * factor;
        this.rightFrontLeg.rotateAngleX += front;
        this.rightFrontLeg.rotateAngleY += (-PI / 2.0F - frontSway) * factor;
    }

    private void hover(float age, float factor) {
        float time = age * 0.075F;
        float cosine = MathHelper.cos(time);
        float pitch = (-0.15F + 0.075F * cosine) * factor;
        this.body.rotateAngleX += pitch;
        this.body.rotationPointY -= MathHelper.sin(time) * 0.15F * factor;
        this.head.rotateAngleX -= pitch;
        this.topGills.rotateAngleX += 0.2F * cosine * factor;
        float gills = (-0.3F * cosine - 0.19F) * factor;
        this.leftGills.rotateAngleY += gills;
        this.rightGills.rotateAngleY -= gills;
        this.leftHindLeg.rotateAngleX += (PI * 3.0F / 4.0F - cosine * 0.11F) * factor;
        this.leftHindLeg.rotateAngleY += 0.47123894F * factor;
        this.leftHindLeg.rotateAngleZ += 1.7278761F * factor;
        this.leftFrontLeg.rotateAngleX += (PI / 4.0F - cosine * 0.2F) * factor;
        this.leftFrontLeg.rotateAngleY += 2.042035F * factor;
        this.tail.rotateAngleY += 0.5F * cosine * factor;
    }

    private void swim(float age, float pitch, float factor) {
        float time = age * 0.33F;
        float sine = MathHelper.sin(time);
        float cosine = MathHelper.cos(time);
        float sway = 0.13F * sine;
        this.body.rotateAngleX += (pitch * PI / 180.0F + sway) * factor;
        this.head.rotateAngleX -= sway * 1.8F * factor;
        this.body.rotationPointY -= 0.45F * cosine * factor;
        this.topGills.rotateAngleX += (-0.5F * sine - 0.8F) * factor;
        float gills = (0.3F * sine + 0.9F) * factor;
        this.leftGills.rotateAngleY += gills;
        this.rightGills.rotateAngleY -= gills;
        this.tail.rotateAngleY += 0.3F * MathHelper.cos(time * 0.9F) * factor;
        this.leftHindLeg.rotateAngleX += 1.8849558F * factor;
        this.leftHindLeg.rotateAngleY += -0.4F * sine * factor;
        this.leftHindLeg.rotateAngleZ += PI / 2.0F * factor;
        this.leftFrontLeg.rotateAngleX += 1.8849558F * factor;
        this.leftFrontLeg.rotateAngleY += (-0.2F * cosine - 0.1F) * factor;
        this.leftFrontLeg.rotateAngleZ += PI / 2.0F * factor;
    }

    private void playDead(float factor) {
        this.leftHindLeg.rotateAngleX += 1.4137167F * factor;
        this.leftHindLeg.rotateAngleY += 1.0995574F * factor;
        this.leftHindLeg.rotateAngleZ += PI / 4.0F * factor;
        this.leftFrontLeg.rotateAngleX += PI / 4.0F * factor;
        this.leftFrontLeg.rotateAngleY += 2.042035F * factor;
        this.body.rotateAngleX += -0.15F * factor;
        this.body.rotateAngleZ += 0.35F * factor;
    }

    private void mirrorLegs(float factor) {
        mirror(this.leftHindLeg, this.rightHindLeg, factor);
        mirror(this.leftFrontLeg, this.rightFrontLeg, factor);
    }

    private static void mirror(ModelRenderer left, ModelRenderer right, float factor) {
        right.rotateAngleX += left.rotateAngleX * factor;
        right.rotateAngleY -= left.rotateAngleY * factor;
        right.rotateAngleZ -= left.rotateAngleZ * factor;
    }
}
