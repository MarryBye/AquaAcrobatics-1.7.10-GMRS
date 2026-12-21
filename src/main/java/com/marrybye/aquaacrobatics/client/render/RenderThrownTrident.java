package com.marrybye.aquaacrobatics.client.render;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.marrybye.aquaacrobatics.client.model.ModelTrident;
import com.marrybye.aquaacrobatics.common.entity.EntityThrownTrident;

public class RenderThrownTrident extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "aquaacrobatics:textures/entity/trident/trident.png");

    private final ModelTrident model = new ModelTrident();

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        GL11.glPushMatrix();
        GL11.glTranslatef((float) x, (float) y, (float) z);
        float yawDiff = MathHelper.wrapAngleTo180_float(entity.rotationYaw - entity.prevRotationYaw);
        GL11.glRotatef(entity.prevRotationYaw + yawDiff * partialTicks - 90.0F, 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(
            entity.prevRotationPitch + (entity.rotationPitch - entity.prevRotationPitch) * partialTicks + 90.0F,
            0.0F,
            0.0F,
            1.0F);
        bindEntityTexture(entity);
        model.render(entity, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0625F);
        if (entity instanceof EntityThrownTrident) {
            ItemStack stack = ((EntityThrownTrident) entity).getTridentStack();
            TridentGlint.render(model, stack);
        }
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
