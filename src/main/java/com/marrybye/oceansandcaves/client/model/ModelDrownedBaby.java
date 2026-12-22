package com.marrybye.oceansandcaves.client.model;

import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

/**
 * 26.4 {@code BabyZombieModel.createBodyLayer}: baby drowned have an own model and texture instead of a scaled adult.
 */
public class ModelDrownedBaby extends ModelDrowned {

    public ModelDrownedBaby(float inflation) {
        super(inflation);
        this.bipedHead = new ModelRenderer(this, 3, 3);
        this.bipedHead.addBox(-3.0F, -6.25F, -3.0F, 6, 6, 6, 0.0F);
        this.bipedHead.setTextureOffset(35, 3)
            .addBox(-3.0F, -6.15F, -3.0F, 6, 6, 6, 0.25F);
        this.bipedHeadwear = new ModelRenderer(this, 0, 0);
        this.bipedBody = new ModelRenderer(this, 16, 16);
        this.bipedBody.addBox(-2.0F, -2.5F, -1.0F, 4, 5, 2, inflation);
        this.bipedRightArm = limb(36, -0.5F, 5, inflation);
        this.bipedLeftArm = limb(28, -0.5F, 5, inflation);
        this.bipedRightLeg = limb(8, 0.0F, 4, inflation);
        this.bipedLeftLeg = limb(0, 0.0F, 4, inflation);
        place();
    }

    private ModelRenderer limb(int u, float top, int length, float inflation) {
        ModelRenderer limb = new ModelRenderer(this, u, 16);
        limb.addBox(-1.0F, top, -1.0F, 2, length, 2, inflation);
        return limb;
    }

    /** The biped code of 1.7.10 moves the parts to the joints of an adult in every frame. */
    private void place() {
        this.bipedHead.setRotationPoint(0.0F, 15.25F, 0.0F);
        this.bipedBody.setRotationPoint(0.0F, 17.5F, 0.0F);
        this.bipedRightArm.setRotationPoint(-3.0F, 15.5F, 0.0F);
        this.bipedLeftArm.setRotationPoint(3.0F, 15.5F, 0.0F);
        this.bipedRightLeg.setRotationPoint(-1.0F, 20.0F, 0.0F);
        this.bipedLeftLeg.setRotationPoint(1.0F, 20.0F, 0.0F);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale) {
        // The model already has the size of a child, the renderer must not shrink the held item for it.
        this.isChild = false;
        super.render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale, Entity entity) {
        super.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        place();
    }
}
