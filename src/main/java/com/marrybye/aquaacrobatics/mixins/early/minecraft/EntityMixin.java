package com.marrybye.aquaacrobatics.mixins.early.minecraft;

import net.minecraft.block.Block;
import net.minecraft.block.BlockVine;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.marrybye.aquaacrobatics.config.ConfigHandler;
import com.marrybye.aquaacrobatics.entity.IBubbleColumnInteractable;
import com.marrybye.aquaacrobatics.entity.player.IPlayerResizeable;

@SuppressWarnings("unused")
@Mixin(Entity.class)
public abstract class EntityMixin implements IBubbleColumnInteractable {

    @Shadow
    public abstract boolean isSneaking();

    @Shadow
    public double motionY;

    @Shadow
    public float fallDistance;

    @Shadow
    public World worldObj;

    @Shadow
    public double posX;

    @Shadow
    public double posY;

    @Shadow
    public double posZ;

    @Shadow
    public int ticksExisted;

    @Shadow
    public abstract float getEyeHeight();

    @Unique
    private int aqua$lastBubbleTick = -1;
    @Unique
    private boolean aqua$bubbleApplied;
    @Unique
    private boolean aqua$bubbleAirAbove;
    @Unique
    private double aqua$bubbleBaseY;

    @Unique
    @WrapOperation(
        method = "moveEntity",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;isSneaking()Z"))
    public boolean aqua$isSneaking(Entity entity, Operation<Boolean> original) {

        // patches two calls to allow falling off blocks when not pressing sneak key but being in crouching pose
        if (entity instanceof IPlayerResizeable) {

            return ((IPlayerResizeable) entity).isActuallySneaking();
        }

        return original.call(entity);
    }

    /*
     * This is a bit of a hack, but it works
     * for some reason, the orignal value will make IsInWater return false even when the entity is in water
     */
    @Unique
    @ModifyConstant(method = "handleWaterMovement", constant = @Constant(doubleValue = -0.4000000059604645D))
    private double aqua$adjustWaterMovementY(double original) {
        if (this instanceof IPlayerResizeable) {
            IPlayerResizeable resizeable = (IPlayerResizeable) this;
            if (resizeable.getSize(resizeable.getPose()).height < 0.85F) {
                return -0.2500000059604645D;
            }
        }
        return original;
    }

    @Unique
    @Inject(method = "isInsideOfMaterial", at = @At("HEAD"), cancellable = true)
    private void aqua$insideWaterlogged(Material material,
        org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        if (material == Material.water) {
            int x = net.minecraft.util.MathHelper.floor_double(posX);
            double eyeY = posY + getEyeHeight();
            int y = net.minecraft.util.MathHelper.floor_double(eyeY);
            int z = net.minecraft.util.MathHelper.floor_double(posZ);
            if (com.marrybye.aquaacrobatics.common.fluid.FluidlogManager.isWaterlogged(worldObj, x, y, z)) {
                int level = com.marrybye.aquaacrobatics.common.fluid.FluidlogManager.getWaterLevel(worldObj, x, y, z);
                Block above = worldObj.getBlock(x, y + 1, z);
                float surfaceY;
                if (above.getMaterial() == Material.water
                    || com.marrybye.aquaacrobatics.common.fluid.FluidlogManager.getWaterLevel(worldObj, x, y + 1, z)
                        >= 0) {
                    surfaceY = y + 1.0F;
                } else {
                    surfaceY = y + (1.0F - net.minecraft.block.BlockLiquid.getLiquidHeightPercent(level));
                }
                if (eyeY < surfaceY) {
                    cir.setReturnValue(true);
                }
            }
        }
    }

    @Unique
    private void aqua$prepareBubbleTick() {
        if (this.aqua$lastBubbleTick != this.ticksExisted) {
            this.aqua$lastBubbleTick = this.ticksExisted;
            this.aqua$bubbleApplied = false;
            this.aqua$bubbleAirAbove = false;
        }
    }

    @Override
    public void onEnterBubbleColumn(boolean downwards) {
        aqua$prepareBubbleTick();
        if (this.aqua$bubbleApplied) return;
        this.aqua$bubbleApplied = true;
        this.aqua$bubbleAirAbove = false;
        this.aqua$bubbleBaseY = this.motionY;
        if (!downwards) {
            this.motionY = Math.min(0.7, this.motionY + 0.06);
        } else this.motionY = Math.max(-0.3, this.motionY - 0.03);
        this.fallDistance = 0.0F;
    }

    @Override
    public void onEnterBubbleColumnWithAirAbove(boolean downwards) {
        aqua$prepareBubbleTick();
        if (this.aqua$bubbleApplied && this.aqua$bubbleAirAbove) return;
        if (this.aqua$bubbleApplied) {
            // 26.4 gives the air-above bubble cell priority. If an inside-column cell was processed first this tick,
            // undo
            // its smaller impulse before applying the surface launch impulse once.
            this.motionY = this.aqua$bubbleBaseY;
        } else {
            this.aqua$bubbleBaseY = this.motionY;
            this.aqua$bubbleApplied = true;
        }
        this.aqua$bubbleAirAbove = true;
        if (!downwards) {
            this.motionY = Math.min(1.8, this.motionY + 0.1);
        } else this.motionY = Math.max(-0.9, this.motionY - 0.03);
    }

    @Unique
    @ModifyVariable(method = "moveEntity", ordinal = 0, name = "block", at = @At("LOAD"))
    private Block aqua$getFakeClimbingBlock(Block original) {
        if (ConfigHandler.MovementConfig.newClimbingBehavior && original instanceof BlockVine) return Blocks.ladder;
        return original;
    }
}
