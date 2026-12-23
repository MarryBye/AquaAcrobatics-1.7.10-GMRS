package com.marrybye.oceansandcaves.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

import org.lwjgl.opengl.GL11;

/** One of the two shells of the 26.4 sulfur cube, standing on the ground like {@code ModelSlime}. */
public class ModelSulfurCube extends ModelBase {

    /** Edge and height of the middle of the vanilla slime in model pixels. */
    private static final float SLIME = 8.0F;
    private static final float MIDDLE = 20.0F;

    private final ModelRenderer cube;
    private final float size;

    /**
     * @param side  length of the edge in model pixels
     * @param outer the same for the outer shell, which gets the size of a slime
     */
    public ModelSulfurCube(int textureSize, int textureY, int side, int outer) {
        this.textureWidth = textureSize;
        this.textureHeight = textureSize;
        this.size = SLIME / outer;
        this.cube = new ModelRenderer(this, 0, textureY);
        this.cube.addBox(-side / 2.0F, -side / 2.0F, -side / 2.0F, side, side, side);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float headYaw, float headPitch,
        float scale) {
        GL11.glPushMatrix();
        GL11.glTranslatef(0.0F, MIDDLE * scale, 0.0F);
        this.cube.render(scale * this.size);
        GL11.glPopMatrix();
    }
}
