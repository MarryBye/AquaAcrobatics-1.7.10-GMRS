package com.marrybye.aquaacrobatics.client.render;

import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.marrybye.aquaacrobatics.client.model.ModelDrowned;
import com.marrybye.aquaacrobatics.common.entity.EntityDrowned;

/**
 * Direct port of Minecraft 26.4 {@code DrownedRenderer}, including smooth underwater swimming body tilt, baby
 * textures and the translucent outer layer texture ({@code drowned_outer_layer.png}).
 */
public class RenderDrowned extends RenderBiped {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "aquaacrobatics:textures/entity/zombie/drowned.png");
    private static final ResourceLocation BABY_TEXTURE = new ResourceLocation(
        "aquaacrobatics:textures/entity/zombie/drowned_baby.png");
    private static final ResourceLocation OUTER_TEXTURE = new ResourceLocation(
        "aquaacrobatics:textures/entity/zombie/drowned_outer_layer.png");
    private static final ResourceLocation BABY_OUTER_TEXTURE = new ResourceLocation(
        "aquaacrobatics:textures/entity/zombie/drowned_outer_layer_baby.png");

    private final ModelDrowned outerModel = new ModelDrowned(0.25F);

    public RenderDrowned() {
        super(new ModelDrowned(), 0.5F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        if (entity instanceof EntityDrowned drowned && drowned.isChild()) {
            return BABY_TEXTURE;
        }
        return TEXTURE;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase entity, float partialTicks) {
        if (entity instanceof EntityDrowned drowned && drowned.isChild()) {
            GL11.glScalef(0.5F, 0.5F, 0.5F);
        }
    }

    @Override
    protected void renderModel(EntityLivingBase entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch, float scale) {
        super.renderModel(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        if (entity instanceof EntityDrowned drowned && !entity.isInvisible()) {
            this.bindTexture(drowned.isChild() ? BABY_OUTER_TEXTURE : OUTER_TEXTURE);
            this.outerModel.onGround = this.mainModel.onGround;
            this.outerModel.isRiding = this.mainModel.isRiding;
            this.outerModel.isChild = this.mainModel.isChild;
            this.outerModel.render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        }
    }

    @Override
    protected void rotateCorpse(EntityLivingBase entity, float age, float bodyYaw, float partialTicks) {
        super.rotateCorpse(entity, age, bodyYaw, partialTicks);
        if (entity instanceof EntityDrowned drowned) {
            float swimAmount = drowned.getSwimAmount(partialTicks);
            if (swimAmount > 0.0F) {
                float pitch = drowned.prevRotationPitch
                    + (drowned.rotationPitch - drowned.prevRotationPitch) * partialTicks;
                float targetRotX = -10.0F - pitch;
                float rotX = swimAmount * targetRotX;
                float pivotY = drowned.height * 0.5F;
                GL11.glTranslatef(0.0F, pivotY, 0.0F);
                GL11.glRotatef(rotX, 1.0F, 0.0F, 0.0F);
                GL11.glTranslatef(0.0F, -pivotY, 0.0F);
            }
        }
    }
}
