package com.marrybye.oceansandcaves.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

/** One of the two shells of the 26.4 sulfur cube, with its middle at the origin. */
public class ModelSulfurCube extends ModelBase {

    private final ModelRenderer cube;

    /** @param side length of the edge in model pixels */
    public ModelSulfurCube(int textureSize, int textureY, int side) {
        this.textureWidth = textureSize;
        this.textureHeight = textureSize;
        this.cube = new ModelRenderer(this, 0, textureY);
        this.cube.addBox(-side / 2.0F, -side / 2.0F, -side / 2.0F, side, side, side);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float headYaw, float headPitch,
        float scale) {
        this.cube.render(scale);
    }
}
