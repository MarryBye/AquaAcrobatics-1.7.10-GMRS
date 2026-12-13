package com.marrybye.aquaacrobatics.client.render;

import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.marrybye.aquaacrobatics.client.model.ModelDrowned;
import com.marrybye.aquaacrobatics.common.entity.EntityDrowned;

/**
 * Direct port of Minecraft 26.4 {@code DrownedRenderer}, including smooth underwater swimming body tilt.
 */
public class RenderDrowned extends RenderBiped {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "aquaacrobatics:textures/entity/zombie/drowned.png");

    public RenderDrowned() {
        super(new ModelDrowned(), 0.5F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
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
