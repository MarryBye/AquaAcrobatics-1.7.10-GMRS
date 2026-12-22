package com.marrybye.oceansandcaves.client.render;

import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.marrybye.oceansandcaves.client.model.ModelDrowned;
import com.marrybye.oceansandcaves.client.model.ModelDrownedBaby;
import com.marrybye.oceansandcaves.common.entity.EntityDrowned;

/**
 * Direct port of Minecraft 26.4 {@code DrownedRenderer}, including smooth underwater swimming body tilt, baby
 * textures and the translucent outer layer texture ({@code drowned_outer_layer.png}).
 */
public class RenderDrowned extends RenderBiped {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "oceansandcaves:textures/entity/zombie/drowned.png");
    private static final ResourceLocation BABY_TEXTURE = new ResourceLocation(
        "oceansandcaves:textures/entity/zombie/drowned_baby.png");
    private static final ResourceLocation OUTER_TEXTURE = new ResourceLocation(
        "oceansandcaves:textures/entity/zombie/drowned_outer_layer.png");
    private static final ResourceLocation BABY_OUTER_TEXTURE = new ResourceLocation(
        "oceansandcaves:textures/entity/zombie/drowned_outer_layer_baby.png");

    private final ModelDrowned adult;
    private final ModelDrowned adultOuter = new ModelDrowned(0.25F);
    private final ModelDrowned baby = new ModelDrownedBaby(0.0F);
    private final ModelDrowned babyOuter = new ModelDrownedBaby(0.25F);

    public RenderDrowned() {
        super(new ModelDrowned(), 0.5F);
        this.adult = (ModelDrowned) this.mainModel;
    }

    @Override
    public void doRender(EntityLiving entity, double x, double y, double z, float yaw, float partialTicks) {
        this.modelBipedMain = entity.isChild() ? this.baby : this.adult;
        this.mainModel = this.modelBipedMain;
        this.shadowSize = entity.isChild() ? 0.25F : 0.5F;
        super.doRender(entity, x, y, z, yaw, partialTicks);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        if (entity instanceof EntityDrowned drowned && drowned.isChild()) {
            return BABY_TEXTURE;
        }
        return TEXTURE;
    }

    @Override
    protected void renderModel(EntityLivingBase entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch, float scale) {
        super.renderModel(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        if (entity instanceof EntityDrowned drowned && !entity.isInvisible()) {
            this.bindTexture(drowned.isChild() ? BABY_OUTER_TEXTURE : OUTER_TEXTURE);
            ModelDrowned outer = drowned.isChild() ? this.babyOuter : this.adultOuter;
            outer.onGround = this.mainModel.onGround;
            outer.isRiding = this.mainModel.isRiding;
            outer.isChild = this.mainModel.isChild;
            outer.render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        }
    }

    @Override
    protected void renderEquippedItems(EntityLiving entity, float partialTicks) {
        if (!entity.isChild()) {
            super.renderEquippedItems(entity, partialTicks);
            return;
        }
        // Half the size, measured from the shoulder of the short arm.
        float x = this.baby.bipedRightArm.rotationPointX / 16.0F;
        float y = this.baby.bipedRightArm.rotationPointY / 16.0F;
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, 0.0F);
        GL11.glScalef(0.5F, 0.5F, 0.5F);
        GL11.glTranslatef(-x, -y, 0.0F);
        super.renderEquippedItems(entity, partialTicks);
        GL11.glPopMatrix();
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
