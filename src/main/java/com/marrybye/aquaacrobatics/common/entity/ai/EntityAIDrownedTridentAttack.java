package com.marrybye.aquaacrobatics.common.entity.ai;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.item.ItemStack;

import com.marrybye.aquaacrobatics.common.entity.EntityDrowned;
import com.marrybye.aquaacrobatics.common.entity.EntityThrownTrident;
import com.marrybye.aquaacrobatics.common.item.ModItems;

/**
 * Exact port of Minecraft 26.4 {@code Drowned.DrownedTridentAttackGoal}: runs ONLY when the Drowned is carrying a
 * trident, raises the right arm in the 1-hand overhead {@code THROW_TRIDENT} pose while charging, and fires every 40
 * ticks with the 26.4 ballistic arc and difficulty-scaled spread.
 */
public class EntityAIDrownedTridentAttack extends EntityAIBase {

    private final EntityDrowned attacker;
    private final double speed;
    private final int attackInterval;
    private final float maxDistanceSq;
    private int attackTimer;
    private int seeTime;

    public EntityAIDrownedTridentAttack(EntityDrowned attacker, double speed, int attackInterval, float maxDistance) {
        this.attacker = attacker;
        this.speed = speed;
        this.attackInterval = attackInterval;
        this.maxDistanceSq = maxDistance * maxDistance;
        setMutexBits(3);
    }

    @Override
    public boolean shouldExecute() {
        if (!attacker.hasTrident()) return false;
        EntityLivingBase target = attacker.getAttackTarget();
        if (!attacker.okTarget(target)) return false;
        double distSq = attacker.getDistanceSqToEntity(target);
        return distSq > 9.0D && distSq <= maxDistanceSq && attacker.hasWaterLineOfSight(target);
    }

    @Override
    public boolean continueExecuting() {
        if (!attacker.hasTrident()) return false;
        EntityLivingBase target = attacker.getAttackTarget();
        if (!attacker.okTarget(target)) return false;
        double distSq = attacker.getDistanceSqToEntity(target);
        return distSq > 4.0D && distSq <= maxDistanceSq * 1.5D && seeTime >= -40;
    }

    @Override
    public void startExecuting() {
        this.attackTimer = 20;
        this.seeTime = 0;
        this.attacker.setChargingTrident(true);
    }

    @Override
    public void resetTask() {
        this.attacker.setChargingTrident(false);
        this.seeTime = 0;
        this.attackTimer = -1;
    }

    @Override
    public void updateTask() {
        EntityLivingBase target = attacker.getAttackTarget();
        if (target == null) return;

        double distSq = attacker.getDistanceSqToEntity(target);
        boolean canSee = attacker.hasWaterLineOfSight(target);
        if (canSee) {
            this.seeTime++;
        } else {
            this.seeTime = 0;
        }

        if (distSq <= this.maxDistanceSq && this.seeTime >= 5) {
            attacker.getNavigator()
                .clearPathEntity();
        } else if (!attacker.isInWater()) {
            attacker.getNavigator()
                .tryMoveToEntityLiving(target, this.speed);
        }

        attacker.getLookHelper()
            .setLookPositionWithEntity(target, 30.0F, 30.0F);
        attacker.setChargingTrident(canSee);

        if (--this.attackTimer <= 0) {
            if (!canSee) return;
            throwTrident(target);
            this.attackTimer = this.attackInterval;
        }
    }

    private void throwTrident(EntityLivingBase target) {
        ItemStack held = attacker.getHeldItem();
        ItemStack tridentStack = held != null && held.getItem() == ModItems.trident ? held.copy()
            : new ItemStack(ModItems.trident);
        EntityThrownTrident trident = new EntityThrownTrident(attacker.worldObj, attacker, tridentStack);
        double dx = target.posX - attacker.posX;
        double dy = (target.posY + target.height * 0.3333333333D) - trident.posY;
        double dz = target.posZ - attacker.posZ;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        int diff = attacker.worldObj.difficultySetting.getDifficultyId();
        float inaccuracy = (float) Math.max(2, 14 - diff * 4);
        trident.setThrowableHeading(dx, dy + horiz * 0.2D, dz, 1.6F, inaccuracy);
        attacker.worldObj.playSoundAtEntity(
            attacker,
            "aquaacrobatics:entity.drowned.shoot",
            1.0F,
            1.0F / (attacker.getRNG()
                .nextFloat() * 0.4F + 0.8F));
        attacker.worldObj.spawnEntityInWorld(trident);
    }
}
