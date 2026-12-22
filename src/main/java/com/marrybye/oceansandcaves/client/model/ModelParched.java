package com.marrybye.oceansandcaves.client.model;

import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.model.ModelSkeleton;

/** 26.4 {@code SkeletonModel.createSingleModelDualBodyLayer}: the bones and the rags in one texture. */
public class ModelParched extends ModelSkeleton {

    public ModelParched() {
        this.textureWidth = 64;
        this.textureHeight = 64;

        this.bipedHead = new ModelRenderer(this, 0, 0);
        this.bipedHead.addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8, 0.0F);
        this.bipedHead.setTextureOffset(0, 32)
            .addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8, 0.2F);
        this.bipedHeadwear = new ModelRenderer(this, 0, 0);

        this.bipedBody = new ModelRenderer(this, 16, 16);
        this.bipedBody.addBox(-4.0F, 0.0F, -2.0F, 8, 12, 4, 0.0F);
        this.bipedBody.setTextureOffset(28, 0)
            .addBox(-4.0F, 10.0F, -2.0F, 8, 1, 4, 0.0F);
        this.bipedBody.setTextureOffset(16, 48)
            .addBox(-4.0F, 0.0F, -2.0F, 8, 12, 4, 0.025F);

        this.bipedRightArm = limb(40, 16, 42, 33, -1.55F, -2.0F);
        this.bipedRightArm.setRotationPoint(-5.5F, 2.0F, 0.0F);
        this.bipedLeftArm = limb(56, 16, 40, 48, -1.45F, -2.0F);
        this.bipedLeftArm.setRotationPoint(5.5F, 2.0F, 0.0F);
        this.bipedRightLeg = limb(0, 16, 0, 49, -1.5F, 0.0F);
        this.bipedRightLeg.setRotationPoint(-2.0F, 12.0F, 0.0F);
        this.bipedLeftLeg = limb(0, 16, 4, 49, -1.5F, 0.0F);
        this.bipedLeftLeg.setRotationPoint(2.0F, 12.0F, 0.0F);
    }

    /** A bone two pixels wide in a sleeve of three. */
    private ModelRenderer limb(int boneU, int boneV, int sleeveU, int sleeveV, float sleeveX, float y) {
        ModelRenderer limb = new ModelRenderer(this, boneU, boneV);
        limb.addBox(-1.0F, y, -1.0F, 2, 12, 2, 0.0F);
        limb.setTextureOffset(sleeveU, sleeveV)
            .addBox(sleeveX, y == 0.0F ? y : y - 0.025F, -1.5F, 3, 12, 3, 0.0F);
        return limb;
    }
}
