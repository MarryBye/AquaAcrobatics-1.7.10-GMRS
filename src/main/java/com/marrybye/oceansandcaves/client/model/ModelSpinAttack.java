package com.marrybye.oceansandcaves.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;

/**
 * Direct port of Minecraft 26.4 {@code SpinAttackEffectModel}: two counter-rotating concentric riptide vortex cones
 * rendered around a player performing a Riptide spin attack.
 */
public class ModelSpinAttack extends ModelBase {

    private final ModelRenderer[] boxes = new ModelRenderer[2];
    private final float[] scales = new float[2];

    public ModelSpinAttack() {
        textureWidth = 64;
        textureHeight = 64;

        for (int i = 0; i < 2; i++) {
            float yOffset = -3.2F + 9.6F * (i + 1);
            scales[i] = 0.75F * (i + 1);
            ModelRenderer box = new ModelRenderer(this, 0, 0);
            box.setTextureSize(64, 64);
            box.addBox(-8.0F, -16.0F + yOffset, -8.0F, 16, 32, 16);
            boxes[i] = box;
        }
    }

    public void renderVortex(float ageInTicks, float scale) {
        for (int i = 0; i < boxes.length; i++) {
            GL11.glPushMatrix();
            float s = scales[i];
            GL11.glScalef(s, s, s);
            float angle = MathHelper.wrapAngleTo180_float(ageInTicks * -(45.0F + (i + 1) * 5.0F));
            boxes[i].rotateAngleY = angle * (float) (Math.PI / 180.0D);
            boxes[i].render(scale);
            GL11.glPopMatrix();
        }
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale) {
        renderVortex(ageInTicks, scale);
    }
}
