package com.marrybye.oceansandcaves.client.model;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;

import com.marrybye.oceansandcaves.common.entity.EntityFrog;

/** 26.4 {@code FrogModel}. */
public class ModelFrog extends ModelBase {

    private static final float TICKS = 20.0F;
    private static final float WALK_SPEED = 1.5F;
    private static final float SWIM_SPEED = 1.0F;
    private static final float SWING_WEIGHT = 2.5F;
    /** Slower than this it only floats. */
    private static final float MOVING = 0.05F;

    private final Map<String, AnimatedPart> parts = new HashMap<>();
    private final AnimatedPart root;
    private final AnimatedPart croakingBody;
    private float partialTicks;

    public ModelFrog() {
        this.textureWidth = 48;
        this.textureHeight = 48;
        this.root = new AnimatedPart(this, 0, 0, 0.0F, 24.0F, 0.0F);
        AnimatedPart body = part("body", this.root, 3, 1, 0.0F, -2.0F, 4.0F);
        body.addBox(-3.5F, -2.0F, -8.0F, 7, 3, 9);
        body.setTextureOffset(23, 22)
            .addBox(-3.5F, -1.0F, -8.0F, 7, 0, 9);
        AnimatedPart head = part("head", body, 23, 13, 0.0F, -2.0F, -1.0F);
        head.addBox(-3.5F, -1.0F, -7.0F, 7, 0, 9);
        head.setTextureOffset(0, 13)
            .addBox(-3.5F, -2.0F, -7.0F, 7, 3, 9);
        ModelRenderer rightEye = child(head, 0, 0, -2.0F, -3.0F, -4.5F);
        rightEye.addBox(-1.5F, -1.0F, -1.5F, 3, 2, 3);
        ModelRenderer leftEye = child(head, 0, 5, 2.0F, -3.0F, -4.5F);
        leftEye.addBox(-1.5F, -1.0F, -1.5F, 3, 2, 3);
        this.croakingBody = part("croaking_body", body, 26, 5, 0.0F, -1.0F, -5.0F);
        this.croakingBody.addBox(-3.5F, -0.1F, -2.9F, 7, 2, 3, -0.1F);
        part("tongue", body, 17, 13, 0.0F, -1.01F, 1.0F).addBox(-2.0F, 0.0F, -7.1F, 4, 0, 7);

        AnimatedPart leftArm = part("left_arm", body, 0, 32, 4.0F, -1.0F, -6.5F);
        leftArm.addBox(-1.0F, 0.0F, -1.0F, 2, 3, 3);
        child(leftArm, 18, 40, 0.0F, 3.0F, -1.0F).addBox(-4.0F, 0.01F, -4.0F, 8, 0, 8);
        AnimatedPart rightArm = part("right_arm", body, 0, 38, -4.0F, -1.0F, -6.5F);
        rightArm.addBox(-1.0F, 0.0F, -1.0F, 2, 3, 3);
        child(rightArm, 2, 40, 0.0F, 3.0F, 0.0F).addBox(-4.0F, 0.01F, -5.0F, 8, 0, 8);
        AnimatedPart leftLeg = part("left_leg", this.root, 14, 25, 3.5F, -3.0F, 4.0F);
        leftLeg.addBox(-1.0F, 0.0F, -2.0F, 3, 3, 4);
        child(leftLeg, 2, 32, 2.0F, 3.0F, 0.0F).addBox(-4.0F, 0.01F, -4.0F, 8, 0, 8);
        AnimatedPart rightLeg = part("right_leg", this.root, 0, 25, -3.5F, -3.0F, 4.0F);
        rightLeg.addBox(-2.0F, 0.0F, -2.0F, 3, 3, 4);
        child(rightLeg, 18, 32, -2.0F, 3.0F, 0.0F).addBox(-4.0F, 0.01F, -4.0F, 8, 0, 8);
    }

    private AnimatedPart part(String name, ModelRenderer parent, int u, int v, float x, float y, float z) {
        AnimatedPart part = new AnimatedPart(this, u, v, x, y, z);
        parent.addChild(part);
        this.parts.put(name, part);
        return part;
    }

    private ModelRenderer child(ModelRenderer parent, int u, int v, float x, float y, float z) {
        ModelRenderer part = new ModelRenderer(this, u, v);
        part.setRotationPoint(x, y, z);
        parent.addChild(part);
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
        for (AnimatedPart part : this.parts.values()) part.reset();
        EntityFrog frog = (EntityFrog) entity;
        int pose = frog.getPose();
        float poseTime = frog.getPoseAge(this.partialTicks) / TICKS;
        if (pose == EntityFrog.JUMPING) FrogAnimations.JUMP.apply(this.parts, poseTime, 1.0F);
        if (pose == EntityFrog.CROAKING) FrogAnimations.CROAK.apply(this.parts, poseTime, 1.0F);
        if (pose == EntityFrog.TONGUE) FrogAnimations.TONGUE.apply(this.parts, poseTime, 1.0F);
        boolean inWater = frog.isInWater();
        float weight = Math.min(limbSwingAmount * SWING_WEIGHT, 1.0F);
        if (inWater) {
            FrogAnimations.SWIM.apply(this.parts, limbSwing / TICKS * SWIM_SPEED, weight);
            if (limbSwingAmount < MOVING) FrogAnimations.IDLE_WATER.apply(this.parts, age / TICKS, 1.0F);
        } else {
            FrogAnimations.WALK.apply(this.parts, limbSwing / TICKS * WALK_SPEED, weight);
        }
        this.croakingBody.showModel = pose == EntityFrog.CROAKING;
        this.root.render(scale);
    }
}
