package com.marrybye.aquaacrobatics.mixins.early.minecraft.client;

import javax.annotation.Nonnull;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.marrybye.aquaacrobatics.client.model.IModelBipedSwimming;
import com.marrybye.aquaacrobatics.common.entity.EntityDrowned;
import com.marrybye.aquaacrobatics.common.item.ModItems;
import com.marrybye.aquaacrobatics.config.ConfigHandler;
import com.marrybye.aquaacrobatics.entity.player.IPlayerResizeable;
import com.marrybye.aquaacrobatics.integration.efr.EFRIntegration;
import com.marrybye.aquaacrobatics.util.math.MathHelperNew;

@SuppressWarnings("unused")
@Mixin(ModelBiped.class)
public abstract class ModelBipedMixin extends ModelBase implements IModelBipedSwimming {

    @Shadow
    public ModelRenderer bipedHead;
    @Shadow
    public ModelRenderer bipedHeadwear;
    @Shadow
    public ModelRenderer bipedBody;
    @Shadow
    public ModelRenderer bipedRightArm;
    @Shadow
    public ModelRenderer bipedLeftArm;
    @Shadow
    public ModelRenderer bipedRightLeg;
    @Shadow
    public ModelRenderer bipedLeftLeg;
    @Shadow
    public boolean isSneak;

    @Unique
    public float aqua$swimAnimation;

    @WrapOperation(
        method = "render",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/model/ModelBiped;setRotationAngles(FFFFFFLnet/minecraft/entity/Entity;)V"))
    public void aqua$setRotationAngles(ModelBiped modelBiped, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch, float scaleFactor, Entity entityIn, Operation<Void> original) {

        original.call(modelBiped, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scaleFactor, entityIn);
        if (entityIn instanceof IPlayerResizeable) {

            boolean flag = EFRIntegration.getTicksElytraFlying((EntityPlayer) entityIn) > 4;
            boolean flag1 = ((IPlayerResizeable) entityIn).isActuallySwimming();
            if (!flag && this.aqua$swimAnimation > 0.0F) {
                // Use the head angle produced by the vanilla call (derived from the current headPitch) instead of the
                // stale bipedHead.rotateAngleX value from the previous frame.
                float currentHeadX = this.bipedHead.rotateAngleX;
                float targetHeadX = flag1 ? -((float) Math.PI / 4F) : currentHeadX;
                float blended = this.rotLerpRad(this.aqua$swimAnimation, currentHeadX, targetHeadX);
                this.bipedHead.rotateAngleX = blended;
                if (this.bipedHeadwear != null) this.bipedHeadwear.rotateAngleX = blended;
            }
        }
    }

    @Inject(
        method = "setRotationAngles",
        at = @At(value = "FIELD", target = "net/minecraft/client/model/ModelBiped.onGround:F", ordinal = 0))
    public void setRotationAnglesPre(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scaleFactor, Entity entityIn, CallbackInfo callbackInfo) {

        if (!ConfigHandler.MiscellaneousConfig.eatingAnimation || !(entityIn instanceof EntityLivingBase)) {

            return;
        }

        EntityLivingBase livingEntityIn = (EntityLivingBase) entityIn;
        if (livingEntityIn instanceof EntityPlayer player && player.getHeldItem() != null
            && player.getItemInUseCount() > 0) {

            ItemStack stack = livingEntityIn.getHeldItem();
            if (stack != null
                && (stack.getItemUseAction() == EnumAction.eat || stack.getItemUseAction() == EnumAction.drink)) {

                float partialTicks = (float) (ageInTicks - Math.floor(ageInTicks));
                float animationCount = player.getItemInUseCount() - partialTicks + 1.0F;
                int useDuration = Math.max(1, stack.getMaxItemUseDuration());
                float useRatio = animationCount / (float) useDuration;
                float f = 1.0F - (float) Math.pow(useRatio, 27.0D);
                if (useRatio < 0.8F) {

                    f += MathHelper.abs(MathHelper.cos(animationCount / 4.0F * (float) Math.PI) * 0.1F);
                }

                // Animate only the right (holding) arm like 1.13+ HumanoidModel.ArmPose.ITEM.
                bipedRightArm.rotateAngleX = f * (bipedRightArm.rotateAngleX * 0.5F - ((float) Math.PI * 4.0F / 10.0F));
                bipedRightArm.rotateAngleY = f * (float) Math.PI / 6F * (-1.0F);
            }
        }
    }

    @Inject(method = "setRotationAngles", at = @At(value = "TAIL"))
    public void setRotationAnglesPost(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scaleFactor, Entity entityIn, CallbackInfo callbackInfo) {

        boolean isUsingItem = false;
        boolean throwingTrident = false;
        if (entityIn instanceof EntityPlayer player && player.getItemInUseCount() > 0) {
            isUsingItem = true;
            ItemStack held = player.getHeldItem();
            if (held != null && held.getItem() == ModItems.trident) {
                throwingTrident = true;
            }
        } else if (entityIn instanceof EntityDrowned drowned && drowned.isChargingTrident()) {
            isUsingItem = true;
            throwingTrident = true;
        }

        // Exact Minecraft 26.4 HumanoidModel.ArmPose.THROW_TRIDENT: one-handed overhead throw pose
        // (right arm raises straight up over the shoulder; left arm stays natural at the side).
        if (throwingTrident) {
            float walkArmX = MathHelper.cos(limbSwing * 0.6662F + (float) Math.PI) * 2.0F * limbSwingAmount * 0.5F;
            this.bipedRightArm.rotateAngleX = walkArmX * 0.5F - (float) Math.PI;
            this.bipedRightArm.rotateAngleY = 0.0F;
            this.bipedRightArm.rotateAngleZ = MathHelper.cos(ageInTicks * 0.09F) * 0.05F + 0.05F;
            this.bipedRightArm.rotateAngleX += MathHelper.sin(ageInTicks * 0.067F) * 0.05F;
            if (this.isSneak) {
                this.bipedRightArm.rotateAngleX += 0.4F;
            }
        }

        if (this.aqua$swimAnimation > 0.0F) {

            // Exact 26.4 HumanoidModel.setupSwimAnimation: only animate swimming arms when not using an item.
            if (!isUsingItem) {
                float f1 = limbSwing % 26.0F;
                float f2 = this.onGround > 0.0F ? 0.0F : this.aqua$swimAnimation;
                float f3 = this.onGround > 0.0F ? 0.0F : this.aqua$swimAnimation;
                if (f1 < 14.0F) {

                    this.bipedLeftArm.rotateAngleX = this.rotLerpRad(f3, this.bipedLeftArm.rotateAngleX, 0.0F);
                    this.bipedRightArm.rotateAngleX = MathHelperNew.lerp(f2, this.bipedRightArm.rotateAngleX, 0.0F);
                    this.bipedLeftArm.rotateAngleY = this
                        .rotLerpRad(f3, this.bipedLeftArm.rotateAngleY, (float) Math.PI);
                    this.bipedRightArm.rotateAngleY = MathHelperNew
                        .lerp(f2, this.bipedRightArm.rotateAngleY, (float) Math.PI);
                    this.bipedLeftArm.rotateAngleZ = this.rotLerpRad(
                        f3,
                        this.bipedLeftArm.rotateAngleZ,
                        (float) Math.PI + 1.8707964F * this.aqua$getArmAngleSq(f1) / this.aqua$getArmAngleSq(14.0F));
                    this.bipedRightArm.rotateAngleZ = MathHelperNew.lerp(
                        f2,
                        this.bipedRightArm.rotateAngleZ,
                        (float) Math.PI - 1.8707964F * this.aqua$getArmAngleSq(f1) / this.aqua$getArmAngleSq(14.0F));
                } else if (f1 >= 14.0F && f1 < 22.0F) {

                    float f10 = (f1 - 14.0F) / 8.0F;
                    this.bipedLeftArm.rotateAngleX = this
                        .rotLerpRad(f3, this.bipedLeftArm.rotateAngleX, ((float) Math.PI / 2F) * f10);
                    this.bipedRightArm.rotateAngleX = MathHelperNew
                        .lerp(f2, this.bipedRightArm.rotateAngleX, ((float) Math.PI / 2F) * f10);
                    this.bipedLeftArm.rotateAngleY = this
                        .rotLerpRad(f3, this.bipedLeftArm.rotateAngleY, (float) Math.PI);
                    this.bipedRightArm.rotateAngleY = MathHelperNew
                        .lerp(f2, this.bipedRightArm.rotateAngleY, (float) Math.PI);
                    this.bipedLeftArm.rotateAngleZ = this
                        .rotLerpRad(f3, this.bipedLeftArm.rotateAngleZ, 5.012389F - 1.8707964F * f10);
                    this.bipedRightArm.rotateAngleZ = MathHelperNew
                        .lerp(f2, this.bipedRightArm.rotateAngleZ, 1.2707963F + 1.8707964F * f10);
                } else if (f1 >= 22.0F && f1 < 26.0F) {

                    float f9 = (f1 - 22.0F) / 4.0F;
                    this.bipedLeftArm.rotateAngleX = this.rotLerpRad(
                        f3,
                        this.bipedLeftArm.rotateAngleX,
                        ((float) Math.PI / 2F) - ((float) Math.PI / 2F) * f9);
                    this.bipedRightArm.rotateAngleX = MathHelperNew.lerp(
                        f2,
                        this.bipedRightArm.rotateAngleX,
                        ((float) Math.PI / 2F) - ((float) Math.PI / 2F) * f9);
                    this.bipedLeftArm.rotateAngleY = this
                        .rotLerpRad(f3, this.bipedLeftArm.rotateAngleY, (float) Math.PI);
                    this.bipedRightArm.rotateAngleY = MathHelperNew
                        .lerp(f2, this.bipedRightArm.rotateAngleY, (float) Math.PI);
                    this.bipedLeftArm.rotateAngleZ = this
                        .rotLerpRad(f3, this.bipedLeftArm.rotateAngleZ, (float) Math.PI);
                    this.bipedRightArm.rotateAngleZ = MathHelperNew
                        .lerp(f2, this.bipedRightArm.rotateAngleZ, (float) Math.PI);
                }
            }

            this.bipedLeftLeg.rotateAngleX = MathHelperNew.lerp(
                this.aqua$swimAnimation,
                this.bipedLeftLeg.rotateAngleX,
                0.3F * MathHelper.cos(limbSwing * 0.33333334F + (float) Math.PI));
            this.bipedRightLeg.rotateAngleX = MathHelperNew.lerp(
                this.aqua$swimAnimation,
                this.bipedRightLeg.rotateAngleX,
                0.3F * MathHelper.cos(limbSwing * 0.33333334F));
        }

        this.aqua$applyModernCrouchOffsets(entityIn);
    }

    /**
     * Exact Minecraft 26.4 HumanoidModel.setupAnim crouch offsets. 1.7.10 only lowered the head by 1 pixel and raised
     * the legs by 3 pixels while leaving the body and arms standing; the modern model lowers the head by 4.2 pixels,
     * the body and arms by 3.2 pixels and keeps the legs attached at the standing height. Together with the -0.125
     * block render offset from AvatarRenderer#getRenderOffset this brings the crouched head under a 1.5 block gap.
     */
    @Unique
    private void aqua$applyModernCrouchOffsets(Entity entityIn) {
        if (!(entityIn instanceof EntityPlayer)) return;
        if (this.isSneak) {
            this.bipedHead.rotationPointY = 4.2F;
            if (this.bipedHeadwear != null) this.bipedHeadwear.rotationPointY = 4.2F;
            this.bipedBody.rotationPointY = 3.2F;
            this.bipedRightArm.rotationPointY = 5.2F;
            this.bipedLeftArm.rotationPointY = 5.2F;
            this.bipedRightLeg.rotationPointY = 12.0F;
            this.bipedLeftLeg.rotationPointY = 12.0F;
        } else {
            this.bipedHead.rotationPointY = 0.0F;
            if (this.bipedHeadwear != null) this.bipedHeadwear.rotationPointY = 0.0F;
            this.bipedBody.rotationPointY = 0.0F;
            this.bipedRightArm.rotationPointY = 2.0F;
            this.bipedLeftArm.rotationPointY = 2.0F;
            this.bipedRightLeg.rotationPointY = 12.0F;
            this.bipedLeftLeg.rotationPointY = 12.0F;
        }
    }

    @Override
    public void setLivingAnimations(@Nonnull EntityLivingBase entitylivingbaseIn, float limbSwing,
        float limbSwingAmount, float partialTickTime) {

        super.setLivingAnimations(entitylivingbaseIn, limbSwing, limbSwingAmount, partialTickTime);
        if (entitylivingbaseIn instanceof IPlayerResizeable) {

            this.aqua$swimAnimation = ((IPlayerResizeable) entitylivingbaseIn).getSwimAnimation(partialTickTime);
        } else {
            this.aqua$swimAnimation = 0.0F;
        }
    }

    @Unique
    private float aqua$getArmAngleSq(float limbSwing) {

        return -65.0F * limbSwing + limbSwing * limbSwing;
    }

    @Unique
    protected float rotLerpRad(float angleIn, float maxAngleIn, float mulIn) {

        float f = (mulIn - maxAngleIn) % ((float) Math.PI * 2F);
        if (f < -(float) Math.PI) {

            f += ((float) Math.PI * 2F);
        }

        if (f >= (float) Math.PI) {

            f -= ((float) Math.PI * 2F);
        }

        return maxAngleIn + angleIn * f;
    }

    @Override
    public void setSwimAnimation(float aqua$swimAnimation) {

        this.aqua$swimAnimation = aqua$swimAnimation;
    }

}
