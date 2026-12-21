package com.marrybye.aquaacrobatics.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

/** Large tropical fish model (26.4 {@code TropicalFishLargeModel}, 32x32 texture, tropical_b assets). */
public class ModelTropicalFishB extends ModelBase {

    private final ModelRenderer body;
    private final ModelRenderer tail;
    private final ModelRenderer rightFin;
    private final ModelRenderer leftFin;
    private final ModelRenderer topFin;
    private final ModelRenderer bottomFin;

    public ModelTropicalFishB() {
        textureWidth = 32;
        textureHeight = 32;

        body = new ModelRenderer(this, 0, 20);
        body.addBox(-1.0F, -3.0F, -3.0F, 2, 6, 6);
        body.setRotationPoint(0.0F, 19.0F, 0.0F);

        tail = new ModelRenderer(this, 21, 16);
        tail.addBox(0.0F, -3.0F, 0.0F, 0, 6, 5);
        tail.setRotationPoint(0.0F, 19.0F, 3.0F);

        rightFin = new ModelRenderer(this, 2, 16);
        rightFin.addBox(-2.0F, 0.0F, 0.0F, 2, 2, 0);
        rightFin.setRotationPoint(-1.0F, 20.0F, 0.0F);
        rightFin.rotateAngleY = 0.7853982F;

        leftFin = new ModelRenderer(this, 2, 12);
        leftFin.addBox(0.0F, 0.0F, 0.0F, 2, 2, 0);
        leftFin.setRotationPoint(1.0F, 20.0F, 0.0F);
        leftFin.rotateAngleY = -0.7853982F;

        topFin = new ModelRenderer(this, 20, 11);
        topFin.addBox(0.0F, -4.0F, 0.0F, 0, 4, 6);
        topFin.setRotationPoint(0.0F, 16.0F, -3.0F);

        bottomFin = new ModelRenderer(this, 20, 21);
        bottomFin.addBox(0.0F, 0.0F, 0.0F, 0, 4, 6);
        bottomFin.setRotationPoint(0.0F, 22.0F, -3.0F);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        body.render(scale);
        tail.render(scale);
        rightFin.render(scale);
        leftFin.render(scale);
        topFin.render(scale);
        bottomFin.render(scale);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale, Entity entity) {
        float amplitude = entity != null && entity.isInWater() ? 1.0F : 1.5F;
        tail.rotateAngleY = -amplitude * 0.45F * (float) Math.sin(0.6F * ageInTicks);
    }
}
