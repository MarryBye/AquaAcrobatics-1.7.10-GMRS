package com.marrybye.oceansandcaves.mixins.early.minecraft.client;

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

import com.marrybye.oceansandcaves.entity.Pose;
import com.marrybye.oceansandcaves.entity.player.IPlayerResizeable;
import com.marrybye.oceansandcaves.util.math.MathHelperNew;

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

        // Poses that already carry their camera height in yOffset.
        boolean customCamera = pose == Pose.SWIMMING || pose == Pose.FALL_FLYING
            || pose == Pose.SPIN_ATTACK
            || (pose == Pose.CROUCHING && resizeable.isResizingAllowed());

        float target = customCamera ? 0F : eyeHeightArg;
        this.aqua$entityEyeHeight = target;

        // A sudden jump of the argument means the pose changed and posY moved with it: smooth that out.
        if (this.aqua$lastEyeHeightArg != eyeHeightArg) {
            float diff = eyeHeightArg - this.aqua$lastEyeHeightArg;
            this.aqua$lastEyeHeightArg = eyeHeightArg;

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
