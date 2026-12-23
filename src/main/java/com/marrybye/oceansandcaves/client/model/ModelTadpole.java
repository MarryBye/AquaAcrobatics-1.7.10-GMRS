package com.marrybye.oceansandcaves.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

/** 26.4 {@code TadpoleModel}. */
public class ModelTadpole extends ModelBase {

    private final ModelRenderer body;
    private final ModelRenderer tail;

    public ModelTadpole() {
        this.textureWidth = 16;
        this.textureHeight = 16;
        this.body = new ModelRenderer(this, 0, 0);
        this.body.setRotationPoint(0.0F, 22.0F, -3.0F);
        this.body.addBox(-1.5F, -1.0F, 0.0F, 3, 2, 3);
        this.tail = new ModelRenderer(this, 0, 0);
        this.tail.setRotationPoint(0.0F, 22.0F, 0.0F);
        this.tail.addBox(0.0F, -1.0F, 0.0F, 0, 2, 7);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch,
        float scale) {
        this.tail.rotateAngleY = -(entity.isInWater() ? 1.0F : 1.5F) * 0.25F * MathHelper.sin(0.3F * age);
        this.body.render(scale);
        this.tail.render(scale);
    }
}
