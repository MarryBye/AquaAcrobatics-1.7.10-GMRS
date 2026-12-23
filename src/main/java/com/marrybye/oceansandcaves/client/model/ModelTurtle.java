package com.marrybye.oceansandcaves.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;

import com.marrybye.oceansandcaves.common.entity.EntityTurtle;

/** 26.4 {@code AdultTurtleModel} and {@code BabyTurtleModel}. */
public class ModelTurtle extends ModelBase {

    private static final float PI = (float) Math.PI;

    private final ModelRenderer head;
    private final ModelRenderer body;
    private final ModelRenderer eggBelly;
    private final ModelRenderer rightHindLeg;
    private final ModelRenderer leftHindLeg;
    private final ModelRenderer rightFrontLeg;
    private final ModelRenderer leftFrontLeg;

    public ModelTurtle(boolean baby) {
        this.textureWidth = baby ? 16 : 128;
        this.textureHeight = baby ? 16 : 64;
        if (baby) {
            this.body = part(0, 0, 0.0F, 22.9F, 1.0F);
            this.body.addBox(-2.0F, -1.0F, -2.0F, 4, 2, 4);
            this.head = part(0, 6, 0.0F, 22.9F, -1.0F);
            this.head.addBox(-1.5F, -2.0F, -3.0F, 3, 3, 3);
            this.eggBelly = null;
            this.rightHindLeg = part(-1, 0, -2.0F, 23.9F, 2.5F);
            this.rightHindLeg.addBox(-2.0F, 0.0F, -0.5F, 2, 0, 1);
            this.leftHindLeg = part(-1, 1, 2.0F, 23.9F, 2.5F);
            this.leftHindLeg.addBox(0.0F, 0.0F, -0.5F, 2, 0, 1);
            this.rightFrontLeg = part(8, 6, -2.0F, 23.9F, -0.5F);
            this.rightFrontLeg.addBox(-2.0F, 0.0F, -0.5F, 2, 0, 1);
            this.leftFrontLeg = part(8, 7, 2.0F, 23.9F, -0.5F);
            this.leftFrontLeg.addBox(0.0F, 0.0F, -0.5F, 2, 0, 1);
            return;
        }
        this.head = part(3, 0, 0.0F, 19.0F, -10.0F);
        this.head.addBox(-3.0F, -1.0F, -3.0F, 6, 5, 6);
        this.body = part(7, 37, 0.0F, 11.0F, -10.0F);
        this.body.addBox(-9.5F, 3.0F, -10.0F, 19, 20, 6);
        this.body.setTextureOffset(31, 1)
            .addBox(-5.5F, 3.0F, -13.0F, 11, 18, 3);
        this.body.rotateAngleX = PI / 2.0F;
        this.eggBelly = part(70, 33, 0.0F, 11.0F, -10.0F);
        this.eggBelly.addBox(-4.5F, 3.0F, -14.0F, 9, 18, 1);
        this.eggBelly.rotateAngleX = PI / 2.0F;
        this.rightHindLeg = part(1, 23, -3.5F, 22.0F, 11.0F);
        this.rightHindLeg.addBox(-2.0F, 0.0F, 0.0F, 4, 1, 10);
        this.leftHindLeg = part(1, 12, 3.5F, 22.0F, 11.0F);
        this.leftHindLeg.addBox(-2.0F, 0.0F, 0.0F, 4, 1, 10);
        this.rightFrontLeg = part(27, 30, -5.0F, 21.0F, -4.0F);
        this.rightFrontLeg.addBox(-13.0F, 0.0F, -2.0F, 13, 1, 5);
        this.leftFrontLeg = part(27, 24, 5.0F, 21.0F, -4.0F);
        this.leftFrontLeg.addBox(0.0F, 0.0F, -2.0F, 13, 1, 5);
    }

    private ModelRenderer part(int u, int v, float x, float y, float z) {
        ModelRenderer part = new ModelRenderer(this, u, v);
        part.setRotationPoint(x, y, z);
        return part;
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch,
        float scale, Entity entity) {
        EntityTurtle turtle = (EntityTurtle) entity;
        this.head.rotateAngleX = headPitch * PI / 180.0F;
        this.head.rotateAngleY = headYaw * PI / 180.0F;
        float walk = MathHelper.cos(limbSwing * 0.6662F) * 1.4F * limbSwingAmount;
        this.rightHindLeg.rotateAngleX = walk;
        this.leftHindLeg.rotateAngleX = -walk;
        this.rightFrontLeg.rotateAngleX = -walk;
        this.leftFrontLeg.rotateAngleX = walk;
        this.rightHindLeg.rotateAngleY = 0.0F;
        this.leftHindLeg.rotateAngleY = 0.0F;
        this.rightFrontLeg.rotateAngleY = 0.0F;
        this.leftFrontLeg.rotateAngleY = 0.0F;
        this.rightFrontLeg.rotateAngleZ = 0.0F;
        this.leftFrontLeg.rotateAngleZ = 0.0F;
        if (!turtle.isInWater()) {
            boolean laying = turtle.isLaying();
            // 1.7.10 has no walking animation for somebody who stands and digs.
            float position = laying ? age * 0.1F : limbSwing;
            float amount = laying ? 0.1F : limbSwingAmount;
            float front = MathHelper.cos(position * 5.0F * (laying ? 4.0F : 1.0F)) * 8.0F
                * amount
                * (laying ? 2.0F : 1.0F);
            float hind = MathHelper.cos(position * 5.0F) * 3.0F * amount;
            this.rightFrontLeg.rotateAngleY = -front;
            this.leftFrontLeg.rotateAngleY = front;
            this.rightHindLeg.rotateAngleY = -hind;
            this.leftHindLeg.rotateAngleY = hind;
            return;
        }
        float swing = MathHelper.cos(limbSwing * 0.6662F * 0.6F) * 0.5F * limbSwingAmount;
        this.rightHindLeg.rotateAngleX = swing;
        this.leftHindLeg.rotateAngleX = -swing;
        this.rightFrontLeg.rotateAngleZ = -swing;
        this.leftFrontLeg.rotateAngleZ = swing;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch,
        float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, age, headYaw, headPitch, scale, entity);
        boolean withEggs = this.eggBelly != null && ((EntityTurtle) entity).hasEgg();
        GL11.glPushMatrix();
        if (withEggs) {
            GL11.glTranslatef(0.0F, -scale, 0.0F);
            this.eggBelly.render(scale);
        }
        this.head.render(scale);
        this.body.render(scale);
        this.rightHindLeg.render(scale);
        this.leftHindLeg.render(scale);
        this.rightFrontLeg.render(scale);
        this.leftFrontLeg.render(scale);
        GL11.glPopMatrix();
    }
}
