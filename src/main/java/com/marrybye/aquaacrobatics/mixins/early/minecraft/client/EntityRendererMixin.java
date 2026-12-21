package com.marrybye.aquaacrobatics.mixins.early.minecraft.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.marrybye.aquaacrobatics.entity.Pose;
import com.marrybye.aquaacrobatics.entity.player.IPlayerResizeable;
import com.marrybye.aquaacrobatics.util.math.MathHelperNew;

@SuppressWarnings("unused")
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {

    @Shadow
    @Final
    private Minecraft mc;

    @Unique
    private float aqua$eyeHeight;
    @Unique
    private float aqua$previousEyeHeight;
    @Unique
    private float aqua$entityEyeHeight;
    @Unique
    private float aqua$partialTicks;
    @Unique
    private float aqua$lastEyeHeightArg;
    @Unique
    private Entity aqua$lastViewEntity;
    @Unique
    private net.minecraft.world.World aqua$lastWorld;

    @Inject(method = "orientCamera", at = @At("HEAD"))
    private void orientCamera(float aqua$partialTicks, CallbackInfo callbackInfo) {

        // field for passing on aqua$partialTicks, workaround as @ModifyVariable is unable to handle method arguments in
        // Mixin <0.8
        this.aqua$partialTicks = aqua$partialTicks;
        Entity viewEntity = this.mc != null ? this.mc.renderViewEntity : null;
        net.minecraft.world.World viewWorld = viewEntity != null ? viewEntity.worldObj : null;
        if (viewEntity != this.aqua$lastViewEntity || (viewWorld != null && viewWorld != this.aqua$lastWorld)) {
            this.aqua$lastViewEntity = viewEntity;
            this.aqua$lastWorld = viewWorld;
            this.aqua$eyeHeight = 0.0F;
            this.aqua$previousEyeHeight = 0.0F;
            this.aqua$entityEyeHeight = 0.0F;
            this.aqua$lastEyeHeightArg = 0.0F;
        }
    }

    @ModifyVariable(
        method = "orientCamera",
        at = @At(value = "FIELD", target = "net/minecraft/entity/EntityLivingBase.prevPosX:D", ordinal = 0),
        ordinal = 1)
    public float getEyeHeight(float eyeHeightArg) {
        Entity entity = this.mc.renderViewEntity;
        // Do not apply eye height patch if the camera is not a player, or if Random Patches is installed
        if (!(entity instanceof EntityPlayer)) {
            return eyeHeightArg;
        }

        IPlayerResizeable resizeable = (IPlayerResizeable) entity;
        Pose pose = resizeable.getPose();

        // Ð•ÑÐ»Ð¸ Ð¼Ñ‹ Ð² ÐºÐ°ÑÑ‚Ð¾Ð¼Ð½Ð¾Ð¹ Ð¿Ð¾Ð·Ð¸Ñ†Ð¸Ð¸ (Ð»ÐµÐ¶Ð¸Ð¼, Ð»ÐµÑ‚Ð¸Ð¼ Ð½Ð° ÑÐ»Ð¸Ñ‚Ñ€Ð°Ñ… Ð¸Ð»Ð¸
        // Ð¸ÑÐ¿Ð¾Ð»ÑŒÐ·ÑƒÐµÐ¼ Ð½Ð¾Ð²Ñ‹Ð¹ ÑˆÐ¸Ñ„Ñ‚ Ð² 1.5 Ð±Ð»Ð¾ÐºÐ°)
        boolean customCamera = pose == Pose.SWIMMING || pose == Pose.FALL_FLYING
            || pose == Pose.SPIN_ATTACK
            || (pose == Pose.CROUCHING && resizeable.isResizingAllowed());

        // ÐšÐ¾Ð³Ð´Ð° ÐºÐ°ÑÑ‚Ð¾Ð¼Ð½Ð°Ñ ÐºÐ°Ð¼ÐµÑ€Ð°, Ð¼Ñ‹ Ð½Ð°Ð¿Ñ€Ð°Ð²Ð»ÑÐµÐ¼ Ð¾Ñ„Ñ„ÑÐµÑ‚ Ð² 0, Ñ‚Ð°Ðº ÐºÐ°Ðº
        // Ñ€ÐµÐ°Ð»ÑŒÐ½Ð°Ñ Ð¿Ð¾Ð·Ð¸Ñ†Ð¸Ñ ÐºÐ°Ð¼ÐµÑ€Ñ‹ ÑƒÐ¶Ðµ ÑÐºÐ¾Ñ€Ñ€ÐµÐºÑ‚Ð¸Ñ€Ð¾Ð²Ð°Ð½Ð° Ð²
        // yOffset
        float target = customCamera ? 0F : eyeHeightArg;
        this.aqua$entityEyeHeight = target;

        // Ð•ÑÐ»Ð¸ Ð°Ñ€Ð³ÑƒÐ¼ÐµÐ½Ñ‚ ÐºÐ°Ð¼ÐµÑ€Ñ‹ Ñ€ÐµÐ·ÐºÐ¾ Ð¿Ñ€Ñ‹Ð³Ð½ÑƒÐ» (ÑÐ¼ÐµÐ½Ð° Ð¿Ð¾Ð·Ñ‹, Ð¿Ñ€Ð¸ ÐºÐ¾Ñ‚Ð¾Ñ€Ð¾Ð¹
        // Ð¼Ñ‹ Ð²Ñ€ÑƒÑ‡Ð½ÑƒÑŽ ÑÐ¼ÐµÑÑ‚Ð¸Ð»Ð¸ posY), ÑÐ³Ð»Ð°Ð¶Ð¸Ð²Ð°ÐµÐ¼ ÑÑ‚Ð¾
        if (this.aqua$lastEyeHeightArg != eyeHeightArg) {
            float diff = eyeHeightArg - this.aqua$lastEyeHeightArg;
            this.aqua$lastEyeHeightArg = eyeHeightArg;

            // Ð¡Ñ€Ð°Ð±Ð°Ñ‚Ñ‹Ð²Ð°ÐµÑ‚ Ñ‚Ð¾Ð»ÑŒÐºÐ¾ Ð½Ð° Ð·Ð½Ð°Ñ‡Ð¸Ñ‚ÐµÐ»ÑŒÐ½Ñ‹Ðµ Ð¿Ñ€Ñ‹Ð¶ÐºÐ¸ (ÑˆÐ¸Ñ„Ñ‚ Ð¸Ð»Ð¸
            // Ð¿Ð¾Ð»Ð·Ð°Ð½Ð¸Ðµ)
            if (Math.abs(diff) > 0.05F) {
                this.aqua$eyeHeight += diff;
                this.aqua$previousEyeHeight += diff;
            }
        }

        return MathHelperNew.lerp(this.aqua$partialTicks, this.aqua$previousEyeHeight, this.aqua$eyeHeight);
    }

    @Inject(method = "updateRenderer", at = @At("TAIL"))
    public void updateRenderer(CallbackInfo callbackInfo) {

        this.aqua$interpolateHeight();
    }

    @Unique
    private void aqua$interpolateHeight() {

        this.aqua$previousEyeHeight = this.aqua$eyeHeight;
        this.aqua$eyeHeight += (this.aqua$entityEyeHeight - this.aqua$eyeHeight) * 0.5F;
    }
}
