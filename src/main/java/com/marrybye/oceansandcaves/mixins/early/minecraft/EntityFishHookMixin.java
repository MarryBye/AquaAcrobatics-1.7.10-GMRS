package com.marrybye.oceansandcaves.mixins.early.minecraft;

import java.util.Random;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.marrybye.oceansandcaves.common.ModernFishing;

/** 26.4 {@code FishingHook} timings, particles, open water rule and loot weights on the 1.7.10 hook. */
@Mixin(EntityFishHook.class)
public abstract class EntityFishHookMixin extends Entity {

    @Shadow
    public EntityPlayer field_146042_b;
    /** Ticks left to pull the fish out. */
    @Shadow
    private int field_146045_ax;
    /** Ticks until the approaching fish bites. */
    @Shadow
    private int field_146038_az;

    @Unique
    private boolean aqua$openWater = true;

    private EntityFishHookMixin(World world) {
        super(world);
    }

    @Inject(method = "onUpdate", at = @At("HEAD"))
    private void aqua$trackOpenWater(CallbackInfo ci) {
        if (this.worldObj.isRemote) return;
        if (this.field_146045_ax <= 0 && this.field_146038_az <= 0) {
            this.aqua$openWater = true;
        } else if (this.aqua$openWater) {
            this.aqua$openWater = ModernFishing.isOpenWater(this.worldObj, this.posX, this.posY, this.posZ);
        }
    }

    @WrapOperation(
        method = "onUpdate",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/util/MathHelper;getRandomIntegerInRange(Ljava/util/Random;II)I"))
    private int aqua$modernTimings(Random random, int min, int max, Operation<Integer> original) {
        if (ModernFishing.enabled()) {
            if (max == 900) return original.call(random, 100, 600);
            if (max == 30) return original.call(random, 20, 40);
        }
        return original.call(random, min, max);
    }

    /** The first use of the constant pulls the bobber under when the fish bites. */
    @ModifyConstant(method = "onUpdate", constant = @Constant(doubleValue = 0.20000000298023224D, ordinal = 0))
    private double aqua$biteDip(double original) {
        if (!ModernFishing.enabled()) return original;
        return this.motionY + 0.4D * (0.6D + this.rand.nextDouble() * 0.4D);
    }

    @WrapOperation(
        method = "onUpdate",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/WorldServer;func_147487_a(Ljava/lang/String;DDDIDDDD)V"))
    private void aqua$sendParticles(WorldServer world, String name, double x, double y, double z, int count,
        double spreadX, double spreadY, double spreadZ, double speed, Operation<Void> original) {
        if (!ModernFishing.enabled()) {
            original.call(world, name, x, y, z, count, spreadX, spreadY, spreadZ, speed);
            return;
        }
        boolean approaching = this.field_146038_az > 0 || "splash".equals(name);
        if (approaching && !ModernFishing.isWaterSurface(world, x, y, z)) return;
        ModernFishing.sendParticles(world, name, x, y, z, count, spreadX, spreadY, spreadZ, speed);
    }

    @WrapOperation(
        method = "func_146033_f",
        at = @At(value = "INVOKE", target = "Ljava/util/Random;nextFloat()F", remap = false))
    private float aqua$chooseCategory(Random random, Operation<Float> original) {
        if (!ModernFishing.enabled()) return original.call(random);
        return ModernFishing
            .rollCategory(random, EnchantmentHelper.func_151386_g(this.field_146042_b), this.aqua$openWater);
    }

    /** The category roll already contains the luck, and Lure does not change the loot in 26.4. */
    @WrapOperation(
        method = "func_146033_f",
        at = { @At(
            value = "INVOKE",
            target = "Lnet/minecraft/enchantment/EnchantmentHelper;func_151386_g(Lnet/minecraft/entity/EntityLivingBase;)I"),
            @At(
                value = "INVOKE",
                target = "Lnet/minecraft/enchantment/EnchantmentHelper;func_151387_h(Lnet/minecraft/entity/EntityLivingBase;)I") })
    private int aqua$hideRodLevels(EntityLivingBase player, Operation<Integer> original) {
        return ModernFishing.enabled() ? 0 : original.call(player);
    }
}
