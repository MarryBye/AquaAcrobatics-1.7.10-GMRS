package com.marrybye.oceansandcaves.mixins.early.minecraft;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.marrybye.oceansandcaves.config.ConfigHandler;
import com.marrybye.oceansandcaves.entity.IBubbleColumnInteractable;
import com.marrybye.oceansandcaves.entity.IRockableBoat;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@Mixin(EntityBoat.class) // this needs more testing
public abstract class EntityBoatMixin extends Entity implements IBubbleColumnInteractable, IRockableBoat {

    @Unique
    private boolean aqua$rocking;
    @Unique
    private boolean aqua$rockingDownwards;
    @Unique
    private float aqua$rockingIntensity;
    @Unique
    private float aqua$rockingAngle;
    @Unique
    private float aqua$prevRockingAngle;

    public EntityBoatMixin(World worldIn) {
        super(worldIn);
    }

    @Override
    public void onEnterBubbleColumnWithAirAbove(boolean downwards) {
        if (!worldObj.isRemote) {
            this.aqua$rocking = true;
            this.aqua$rockingDownwards = downwards;
            if (this.aqua$getRockingTicks() == 0) {
                this.aqua$setRockingTicks(60);
            }
        }
        if (!this.isInWater() && this.rand.nextInt(100) == 0) {
            this.worldObj.playSound(
                this.posX,
                this.posY,
                this.posZ,
                this.getSplashSound(),
                1.0F,
                0.8F + 0.4F * this.rand.nextFloat(),
                false);
            this.worldObj.spawnParticle(
                "splash",
                this.posX + this.rand.nextFloat(),
                this.posY + 0.7D,
                this.posZ + this.rand.nextFloat(),
                0.0D,
                0.0D,
                0.0D);
        }
    }

    @Override
    public void aqua$doRegisterData() {
        this.getDataWatcher()
            .addObject(ConfigHandler.MiscellaneousConfig.BoatId, 0);
    }

    @Inject(method = "onUpdate", at = @At("TAIL"))
    private void aqua$updateRocking(CallbackInfo ci) {
        if (this.worldObj.isRemote) {
            int i = this.aqua$getRockingTicks();
            if (i > 0) {
                this.aqua$rockingIntensity += 0.05F;
            } else {
                this.aqua$rockingIntensity -= 0.1F;
            }

            this.aqua$rockingIntensity = MathHelper.clamp_float(this.aqua$rockingIntensity, 0.0F, 1.0F);
            this.aqua$prevRockingAngle = this.aqua$rockingAngle;
            this.aqua$rockingAngle = 10.0F
                * (float) Math.sin((double) (0.5F * (float) this.worldObj.getTotalWorldTime()))
                * this.aqua$rockingIntensity;
            if (i > 0) {
                if (this.rand.nextInt(20) == 0) {
                    this.worldObj.spawnParticle(
                        "splash",
                        this.posX + (double) this.rand.nextFloat(),
                        this.posY + 0.7D,
                        this.posZ + (double) this.rand.nextFloat(),
                        0.0D,
                        0.0D,
                        0.0D);
                }
                if (this.rand.nextInt(100) == 0) {
                    this.worldObj.playSound(
                        this.posX,
                        this.posY,
                        this.posZ,
                        this.getSplashSound(),
                        1.0F,
                        0.8F + 0.4F * this.rand.nextFloat(),
                        false);
                }
            }
        } else {
            if (!this.aqua$rocking) {
                this.aqua$setRockingTicks(0);
            }

            int k = this.aqua$getRockingTicks();
            if (k > 0) {
                --k;
                this.aqua$setRockingTicks(k);
                int j = 60 - k - 1;
                if (j > 0 && k == 0) {
                    this.aqua$setRockingTicks(0);
                    if (this.aqua$rockingDownwards) {
                        this.motionY -= 0.7D;
                        this.aqua$removePassengers();
                    } else {
                        this.motionY = this.aqua$isPlayerRiding() ? 2.7D : 0.6D;
                    }
                }

                this.aqua$rocking = false;
            }
        }

    }

    @Unique
    private boolean aqua$isPlayerRiding() {
        return this.riddenByEntity != null && EntityPlayer.class.isAssignableFrom(this.riddenByEntity.getClass());
    }

    @Unique
    public void aqua$setRockingTicks(int p_203055_1_) {
        this.dataWatcher.updateObject(ConfigHandler.MiscellaneousConfig.BoatId, p_203055_1_);
    }

    @Unique
    public int aqua$getRockingTicks() {
        if (!ConfigHandler.MiscellaneousConfig.bubbleColumns) return 0;
        return this.dataWatcher.getWatchableObjectInt(ConfigHandler.MiscellaneousConfig.BoatId);
    }

    @SideOnly(Side.CLIENT)
    public float getRockingAngle(float partialTicks) {
        if (!ConfigHandler.MiscellaneousConfig.bubbleColumns) return 0.0f;
        return this.aqua$prevRockingAngle + (this.aqua$rockingAngle - this.aqua$prevRockingAngle) * partialTicks;
    }

    @Unique
    private void aqua$removePassengers() {
        if (this.riddenByEntity != null) {
            this.riddenByEntity.mountEntity(null);
            this.riddenByEntity = null;
        }
    }
}
