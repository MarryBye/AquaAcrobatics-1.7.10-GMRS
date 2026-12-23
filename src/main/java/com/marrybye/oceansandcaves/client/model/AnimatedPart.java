package com.marrybye.oceansandcaves.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;

import org.lwjgl.opengl.GL11;

/** A part that {@link Keyframes} can move away from its place in the model. */
class AnimatedPart extends ModelRenderer {

    private static final float DEGREES = (float) Math.PI / 180.0F;

    private final float restX;
    private final float restY;
    private final float restZ;
    private float scaleX = 1.0F;
    private float scaleY = 1.0F;
    private float scaleZ = 1.0F;

    AnimatedPart(ModelBase model, int u, int v, float x, float y, float z) {
        super(model, u, v);
        this.restX = x;
        this.restY = y;
        this.restZ = z;
        setRotationPoint(x, y, z);
    }

    void reset() {
        setRotationPoint(this.restX, this.restY, this.restZ);
        this.rotateAngleX = 0.0F;
        this.rotateAngleY = 0.0F;
        this.rotateAngleZ = 0.0F;
        this.scaleX = 1.0F;
        this.scaleY = 1.0F;
        this.scaleZ = 1.0F;
    }

    void turn(float x, float y, float z) {
        this.rotateAngleX += x * DEGREES;
        this.rotateAngleY += y * DEGREES;
        this.rotateAngleZ += z * DEGREES;
    }

    void move(float x, float y, float z) {
        this.rotationPointX += x;
        this.rotationPointY += y;
        this.rotationPointZ += z;
    }

    void scale(float x, float y, float z) {
        this.scaleX += x;
        this.scaleY += y;
        this.scaleZ += z;
    }

    @Override
    public void render(float scale) {
        if (this.scaleX == 1.0F && this.scaleY == 1.0F && this.scaleZ == 1.0F) {
            super.render(scale);
            return;
        }
        if (this.isHidden || !this.showModel) return;
        float x = this.rotationPointX;
        float y = this.rotationPointY;
        float z = this.rotationPointZ;
        float angleX = this.rotateAngleX;
        float angleY = this.rotateAngleY;
        float angleZ = this.rotateAngleZ;
        GL11.glPushMatrix();
        GL11.glTranslatef(x * scale, y * scale, z * scale);
        GL11.glRotatef(angleZ / DEGREES, 0.0F, 0.0F, 1.0F);
        GL11.glRotatef(angleY / DEGREES, 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(angleX / DEGREES, 1.0F, 0.0F, 0.0F);
        GL11.glScalef(this.scaleX, this.scaleY, this.scaleZ);
        setRotationPoint(0.0F, 0.0F, 0.0F);
        this.rotateAngleX = 0.0F;
        this.rotateAngleY = 0.0F;
        this.rotateAngleZ = 0.0F;
        super.render(scale);
        setRotationPoint(x, y, z);
        this.rotateAngleX = angleX;
        this.rotateAngleY = angleY;
        this.rotateAngleZ = angleZ;
        GL11.glPopMatrix();
    }
}
