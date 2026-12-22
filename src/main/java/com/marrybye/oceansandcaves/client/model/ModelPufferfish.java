package com.marrybye.oceansandcaves.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

import com.marrybye.oceansandcaves.common.entity.EntityAquaFish;

/**
 * Full 3-state pufferfish model (small, mid, big) matching Minecraft 26.4 PufferfishSmallModel, PufferfishMidModel
 * and PufferfishBigModel (32x32 texture).
 */
public class ModelPufferfish extends ModelBase {

    // Small state (puff = 0)
    private final ModelRenderer smallBody;
    private final ModelRenderer smallRightEye;
    private final ModelRenderer smallLeftEye;
    private final ModelRenderer smallBackFin;
    private final ModelRenderer smallRightFin;
    private final ModelRenderer smallLeftFin;

    // Mid state (puff = 1)
    private final ModelRenderer midBody;
    private final ModelRenderer midRightFin;
    private final ModelRenderer midLeftFin;
    private final ModelRenderer[] midSpikes;

    // Big state (puff = 2)
    private final ModelRenderer bigBody;
    private final ModelRenderer bigRightFin;
    private final ModelRenderer bigLeftFin;
    private final ModelRenderer[] bigSpikes;

    public ModelPufferfish() {
        textureWidth = 32;
        textureHeight = 32;

        // --- Small ---
        smallBody = new ModelRenderer(this, 0, 27);
        smallBody.addBox(-1.5F, -2.0F, -1.5F, 3, 2, 3);
        smallBody.setRotationPoint(0.0F, 23.0F, 0.0F);

        smallRightEye = new ModelRenderer(this, 24, 6);
        smallRightEye.addBox(-1.5F, 0.0F, -1.5F, 1, 1, 1);
        smallRightEye.setRotationPoint(0.0F, 20.0F, 0.0F);

        smallLeftEye = new ModelRenderer(this, 28, 6);
        smallLeftEye.addBox(0.5F, 0.0F, -1.5F, 1, 1, 1);
        smallLeftEye.setRotationPoint(0.0F, 20.0F, 0.0F);

        smallBackFin = new ModelRenderer(this, -3, 0);
        smallBackFin.addBox(-1.5F, 0.0F, 0.0F, 3, 0, 3);
        smallBackFin.setRotationPoint(0.0F, 22.0F, 1.5F);

        smallRightFin = new ModelRenderer(this, 25, 0);
        smallRightFin.addBox(-1.0F, 0.0F, 0.0F, 1, 0, 2);
        smallRightFin.setRotationPoint(-1.5F, 22.0F, -1.5F);

        smallLeftFin = new ModelRenderer(this, 25, 0);
        smallLeftFin.addBox(0.0F, 0.0F, 0.0F, 1, 0, 2);
        smallLeftFin.setRotationPoint(1.5F, 22.0F, -1.5F);

        // --- Mid ---
        midBody = new ModelRenderer(this, 12, 22);
        midBody.addBox(-2.5F, -5.0F, -2.5F, 5, 5, 5);
        midBody.setRotationPoint(0.0F, 22.0F, 0.0F);

        midRightFin = new ModelRenderer(this, 24, 0);
        midRightFin.addBox(-2.0F, 0.0F, 0.0F, 2, 0, 2);
        midRightFin.setRotationPoint(-2.5F, 18.0F, -1.5F);

        midLeftFin = new ModelRenderer(this, 24, 3);
        midLeftFin.addBox(0.0F, 0.0F, 0.0F, 2, 0, 2);
        midLeftFin.setRotationPoint(2.5F, 18.0F, -1.5F);

        float q = (float) (Math.PI / 4.0D);
        midSpikes = new ModelRenderer[] { spike(19, 17, -2.5F, -1.0F, 0.0F, 5, 1, 0, 0.0F, 17.0F, -2.5F, q, 0.0F, 0.0F),
            spike(11, 17, -2.5F, -1.0F, 0.0F, 5, 1, 0, 0.0F, 17.0F, 2.5F, -q, 0.0F, 0.0F),
            spike(5, 17, -1.0F, -5.0F, 0.0F, 1, 5, 0, -2.5F, 22.0F, -2.5F, 0.0F, -q, 0.0F),
            spike(9, 17, -1.0F, -5.0F, 0.0F, 1, 5, 0, -2.5F, 22.0F, 2.5F, 0.0F, q, 0.0F),
            spike(1, 17, 0.0F, -5.0F, 0.0F, 1, 5, 0, 2.5F, 22.0F, 2.5F, 0.0F, -q, 0.0F),
            spike(1, 17, 0.0F, -5.0F, 0.0F, 1, 5, 0, 2.5F, 22.0F, -2.5F, 0.0F, q, 0.0F),
            spike(18, 20, 0.0F, 0.0F, 0.0F, 5, 1, 0, -2.5F, 22.0F, 2.5F, q, 0.0F, 0.0F),
            spike(17, 19, -2.5F, 0.0F, 0.0F, 5, 1, 1, 0.0F, 22.0F, -2.5F, -q, 0.0F, 0.0F) };

        // --- Big ---
        bigBody = new ModelRenderer(this, 0, 0);
        bigBody.addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8);
        bigBody.setRotationPoint(0.0F, 22.0F, 0.0F);

        bigRightFin = new ModelRenderer(this, 24, 0);
        bigRightFin.addBox(-2.0F, 0.0F, -1.0F, 2, 1, 2);
        bigRightFin.setRotationPoint(-4.0F, 15.0F, -2.0F);

        bigLeftFin = new ModelRenderer(this, 24, 3);
        bigLeftFin.addBox(0.0F, 0.0F, -1.0F, 2, 1, 2);
        bigLeftFin.setRotationPoint(4.0F, 15.0F, -2.0F);

        bigSpikes = new ModelRenderer[] { spike(15, 17, -4.0F, -1.0F, 0.0F, 8, 1, 0, 0.0F, 14.0F, -4.0F, q, 0.0F, 0.0F),
            spike(14, 16, -4.0F, -1.0F, 0.0F, 8, 1, 1, 0.0F, 14.0F, 0.0F, 0.0F, 0.0F, 0.0F),
            spike(23, 18, -4.0F, -1.0F, 0.0F, 8, 1, 0, 0.0F, 14.0F, 4.0F, -q, 0.0F, 0.0F),
            spike(5, 17, -1.0F, -8.0F, 0.0F, 1, 8, 0, -4.0F, 22.0F, -4.0F, 0.0F, -q, 0.0F),
            spike(1, 17, 0.0F, -8.0F, 0.0F, 1, 8, 0, 4.0F, 22.0F, -4.0F, 0.0F, q, 0.0F),
            spike(15, 20, -4.0F, 0.0F, 0.0F, 8, 1, 0, 0.0F, 22.0F, -4.0F, -q, 0.0F, 0.0F),
            spike(15, 20, -4.0F, 0.0F, 0.0F, 8, 1, 0, 0.0F, 22.0F, 0.0F, 0.0F, 0.0F, 0.0F),
            spike(15, 20, -4.0F, 0.0F, 0.0F, 8, 1, 0, 0.0F, 22.0F, 4.0F, q, 0.0F, 0.0F),
            spike(9, 17, -1.0F, -8.0F, 0.0F, 1, 8, 0, -4.0F, 22.0F, 4.0F, 0.0F, q, 0.0F),
            spike(9, 17, 0.0F, -8.0F, 0.0F, 1, 8, 0, 4.0F, 22.0F, 4.0F, 0.0F, -q, 0.0F) };
    }

    private ModelRenderer spike(int tx, int ty, float x, float y, float z, int w, int h, int d, float rx, float ry,
        float rz, float rotX, float rotY, float rotZ) {
        ModelRenderer part = new ModelRenderer(this, tx, ty);
        part.addBox(x, y, z, w, h, d);
        part.setRotationPoint(rx, ry, rz);
        part.rotateAngleX = rotX;
        part.rotateAngleY = rotY;
        part.rotateAngleZ = rotZ;
        return part;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        int puff = entity instanceof EntityAquaFish ? ((EntityAquaFish) entity).getPuffState() : 0;
        if (puff == EntityAquaFish.PUFF_FULL) {
            bigBody.render(scale);
            bigRightFin.render(scale);
            bigLeftFin.render(scale);
            for (ModelRenderer s : bigSpikes) s.render(scale);
        } else if (puff == EntityAquaFish.PUFF_MID) {
            midBody.render(scale);
            midRightFin.render(scale);
            midLeftFin.render(scale);
            for (ModelRenderer s : midSpikes) s.render(scale);
        } else {
            smallBody.render(scale);
            smallRightEye.render(scale);
            smallLeftEye.render(scale);
            smallBackFin.render(scale);
            smallRightFin.render(scale);
            smallLeftFin.render(scale);
        }
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale, Entity entity) {
        float wave = 0.4F * (float) Math.sin(ageInTicks * 0.2F);
        smallRightFin.rotateAngleZ = -0.2F + wave;
        smallLeftFin.rotateAngleZ = 0.2F - wave;
        midRightFin.rotateAngleZ = -0.2F + wave;
        midLeftFin.rotateAngleZ = 0.2F - wave;
        bigRightFin.rotateAngleZ = -0.2F + wave;
        bigLeftFin.rotateAngleZ = 0.2F - wave;
    }
}
