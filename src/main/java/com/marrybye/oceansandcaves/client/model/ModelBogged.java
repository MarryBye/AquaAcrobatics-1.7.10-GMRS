package com.marrybye.oceansandcaves.client.model;

import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.model.ModelSkeleton;
import net.minecraft.entity.Entity;

import com.marrybye.oceansandcaves.common.entity.mob.BiomeSkeleton;

/** 26.4 {@code BoggedModel}: a skeleton with mushrooms on the head. */
public class ModelBogged extends ModelSkeleton {

    private static final float QUARTER = (float) Math.PI / 4.0F;

    private final ModelRenderer mushrooms;

    public ModelBogged() {
        this.mushrooms = new ModelRenderer(this, 50, 16);
        this.bipedHead.addChild(this.mushrooms);
        add(16, -3.0F, 3.0F, -8.0F, 3.0F, 0.0F, QUARTER, 0.0F);
        add(16, -3.0F, 3.0F, -8.0F, 3.0F, 0.0F, QUARTER * 3.0F, 0.0F);
        add(22, -3.0F, -3.0F, -8.0F, -3.0F, 0.0F, QUARTER, 0.0F);
        add(22, -3.0F, -3.0F, -8.0F, -3.0F, 0.0F, QUARTER * 3.0F, 0.0F);
        add(28, -4.0F, -2.0F, -1.0F, 4.0F, -QUARTER * 2.0F, 0.0F, QUARTER);
        add(28, -4.0F, -2.0F, -1.0F, 4.0F, -QUARTER * 2.0F, 0.0F, QUARTER * 3.0F);
    }

    private void add(int v, float boxY, float x, float y, float z, float angleX, float angleY, float angleZ) {
        ModelRenderer part = new ModelRenderer(this, 50, v);
        part.addBox(-3.0F, boxY, 0.0F, 6, 4, 0);
        part.setRotationPoint(x, y, z);
        part.rotateAngleX = angleX;
        part.rotateAngleY = angleY;
        part.rotateAngleZ = angleZ;
        this.mushrooms.addChild(part);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float headYaw, float headPitch,
        float scale) {
        this.mushrooms.showModel = !(entity instanceof BiomeSkeleton.Bogged bogged && bogged.isSheared());
        super.render(entity, limbSwing, limbAmount, age, headYaw, headPitch, scale);
    }
}
