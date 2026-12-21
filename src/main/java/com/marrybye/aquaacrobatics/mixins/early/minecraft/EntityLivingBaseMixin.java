package com.marrybye.aquaacrobatics.mixins.early.minecraft;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.marrybye.aquaacrobatics.common.block.BlockBubbleColumn;
import com.marrybye.aquaacrobatics.common.block.ModBlocks;
import com.marrybye.aquaacrobatics.config.ConfigHandler;
import com.marrybye.aquaacrobatics.entity.player.IPlayerResizeable;

@SuppressWarnings("unused")
@Mixin(EntityLivingBase.class)
public abstract class EntityLivingBaseMixin extends Entity {

    public EntityLivingBaseMixin(World worldIn) {

        super(worldIn);
    }

    @Accessor(value = "isJumping")
    public abstract boolean aqua$isJumping();

    @Unique
    @WrapOperation(
        method = "moveEntityWithHeading",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLivingBase;isSneaking()Z"))
    public boolean aqua$isSneaking(EntityLivingBase entity, Operation<Boolean> original) {

        // make sneaking on ladders work again since removing the pose client-side prevents the actual mechanic from
        // working
        if (entity instanceof IPlayerResizeable) {

            return ((IPlayerResizeable) entity).isActuallySneaking();
        }

        return original.call(entity);
    }

    @Unique
    private boolean aqua$isEyeInBubbleColumn() {
        double eyeY = this.posY + (double) this.getEyeHeight();
        int bx = MathHelper.floor_double(this.posX);
        int by = MathHelper.floor_double(eyeY);
        int bz = MathHelper.floor_double(this.posZ);
        Block block = this.worldObj.getBlock(bx, by, bz);
        return block == ModBlocks.bubbleColumn || block instanceof BlockBubbleColumn;
    }

    @Unique
    private boolean aqua$isLosingAir() {
        return this.isInsideOfMaterial(Material.water) && !this.aqua$isEyeInBubbleColumn();
    }

    @Unique
    @WrapOperation(
        method = "onEntityUpdate",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/EntityLivingBase;isInsideOfMaterial(Lnet/minecraft/block/material/Material;)Z"))
    private boolean aqua$checkBubbleBreathing(EntityLivingBase entityLivingBase, Material materialIn,
        Operation<Boolean> original) {
        boolean result = original.call(entityLivingBase, materialIn);
        if (materialIn == Material.water) return result && !this.aqua$isEyeInBubbleColumn();
        return result;
    }

    @Unique
    @ModifyArg(
        method = "onEntityUpdate",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLivingBase;setAir(I)V"),
        index = 0)
    private int aqua$getNewAirValue(int original) {
        if (original != 300 || this.getAir() >= 300) {
            return original;
        }
        int oldAirValue = Math.max(this.getAir(), 0);
        if (this.aqua$isEyeInBubbleColumn()) {
            // 26.4 LivingEntity#increaseAirSupply: one +4 step per tick while the eyes are inside a bubble column.
            return Math.min(oldAirValue + 4, 300);
        }
        if (ConfigHandler.MiscellaneousConfig.slowAirReplenish && this.getAir() >= -20 && !aqua$isLosingAir()) {
            return Math.min(oldAirValue + 4, 300);
        }
        return original;
    }

    @Unique
    @Redirect(
        method = "moveEntityWithHeading",
        at = @At(
            value = "FIELD",
            opcode = Opcodes.GETFIELD,
            target = "net/minecraft/entity/EntityLivingBase.isCollidedHorizontally:Z",
            ordinal = 1))
    private boolean aqua$isJumpingOnLadder(EntityLivingBase instance) {
        if (ConfigHandler.MovementConfig.newClimbingBehavior)
            return instance.isCollidedHorizontally || ((EntityLivingBaseMixin) (Object) instance).aqua$isJumping();
        else return instance.isCollidedHorizontally;
    }
}
