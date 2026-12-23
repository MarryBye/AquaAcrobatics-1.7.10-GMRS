package com.marrybye.oceansandcaves.common.entity;

import java.util.List;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.item.ItemSpawnEgg;

/**
 * An animal at home both in water and on land: axolotls, turtles, frogs and tadpoles. 1.7.10 has no path finder for
 * water, so it moves in straight lines to one goal at a time. What it wants is decided in {@link #think()}.
 */
public abstract class EntityAmphibian extends EntityAnimal implements SwimSync.Swimmer {

    private static final double DESPAWN_DISTANCE = 128.0D;

    private final SwimSync swimSync = new SwimSync(this);
    private double slowX;
    private double slowZ;
    private float upwards;
    private int matingTicks;

    protected boolean hasGoal;
    private double goalX;
    private double goalY;
    private double goalZ;
    private float goalSpeed;
    private int goalTicks;

    protected EntityAmphibian(World world) {
        super(world);
        this.stepHeight = 1.0F;
    }

    /** The speeds of the goals are multiplied by this, and it is 1 as in 26.4. */
    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(1.0D);
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    /** One tick of the brain. It moves with {@link #setGoal}. */
    protected abstract void think();

    protected abstract void breed(EntityAmphibian partner);

    protected float landSpeed() {
        return 0.15F;
    }

    protected float swimSpeed() {
        return 0.5F;
    }

    protected float speed() {
        return isInWater() ? swimSpeed() : landSpeed();
    }

    /**
     * 1.7.10 stops everything slower than 0.005, 26.4 only below 0.003, and an axolotl on land moves between the two.
     */
    @Override
    protected void updateAITasks() {
        this.motionX = SwimSync.keepSlow(this.motionX, this.slowX);
        this.motionZ = SwimSync.keepSlow(this.motionZ, this.slowZ);
        this.entityAge++;
        this.worldObj.theProfiler.startSection("amphibian");
        despawnEntity();
        getEntitySenses().clearSensingCache();
        getLookHelper().onUpdateLook();
        if (!isInLove()) this.matingTicks = 0;
        think();
        followGoal();
        this.worldObj.theProfiler.endSection();
    }

    /** Whether it lives on in the world like a land animal instead of vanishing out of sight. */
    protected boolean staysNearby() {
        return true;
    }

    /** Wild ones only vanish where nobody can see them, or the shores would fill up while players travel. */
    @Override
    protected void despawnEntity() {
        if (!staysNearby()) {
            super.despawnEntity();
            return;
        }
        if (isNoDespawnRequired() || hasCustomNameTag() || getLeashed()) return;
        EntityPlayer player = this.worldObj.getClosestPlayerToEntity(this, -1.0D);
        if (player != null && getDistanceSqToEntity(player) > DESPAWN_DISTANCE * DESPAWN_DISTANCE) setDead();
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        if (staysNearby()) func_110163_bv();
        return super.onSpawnWithEgg(data);
    }

    /** Fed animals belong to somebody. */
    @Override
    public void func_146082_f(EntityPlayer player) {
        super.func_146082_f(player);
        func_110163_bv();
    }

    /** Everybody of the same kind around. */
    @SuppressWarnings("unchecked")
    protected List<EntityAmphibian> nearby(double range) {
        return (List<EntityAmphibian>) (List<?>) this.worldObj
            .getEntitiesWithinAABB(getClass(), this.boundingBox.expand(range, range, range));
    }

    protected EntityPlayer findFeeder() {
        EntityPlayer player = this.worldObj.getClosestPlayerToEntity(this, 10.0D);
        return player != null && isBreedingItem(player.getCurrentEquippedItem()) ? player : null;
    }

    /** Follows a player with food. */
    protected boolean followFeeder() {
        EntityPlayer feeder = findFeeder();
        if (feeder == null) return false;
        if (getDistanceSqToEntity(feeder) > 6.25D) goTo(feeder, speed());
        else this.hasGoal = false;
        getLookHelper().setLookPositionWithEntity(feeder, 30.0F, 30.0F);
        return true;
    }

    /** A tenth of the time that is left, as for every young animal of 26.4. */
    protected boolean feedChild(EntityPlayer player) {
        ItemStack held = player.getCurrentEquippedItem();
        if (!isChild() || !isBreedingItem(held) || !isEntityAlive()) return false;
        if (!player.capabilities.isCreativeMode && --held.stackSize <= 0) {
            player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
        }
        func_110163_bv();
        addGrowth(Math.max(1, -getGrowingAge() / 20 / 10));
        this.worldObj.spawnParticle("happyVillager", this.posX, this.posY + this.height, this.posZ, 0.0D, 0.0D, 0.0D);
        return true;
    }

    /** The end of every courtship: hearts, experience and a pause for both. */
    protected void finishBreeding(EntityAmphibian partner) {
        setGrowingAge(6000);
        partner.setGrowingAge(6000);
        resetInLove();
        partner.resetInLove();
        this.worldObj.setEntityState(this, (byte) 18);
        if (this.worldObj.getGameRules()
            .getGameRuleBooleanValue("doMobLoot")) {
            this.worldObj.spawnEntityInWorld(
                new EntityXPOrb(this.worldObj, this.posX, this.posY, this.posZ, 1 + this.rand.nextInt(7)));
        }
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return ItemSpawnEgg.of(this);
    }

    @Override
    public boolean isPushedByWater() {
        return false;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    /** The vanilla test looks at a box 0.8 blocks lower than the entity, which is nothing for flat animals. */
    @Override
    public boolean handleWaterMovement() {
        if (this.worldObj
            .handleMaterialAcceleration(this.boundingBox.contract(0.001D, 0.001D, 0.001D), Material.water, this)) {
            if (!this.inWater && this.ticksExisted > 1) splash();
            this.fallDistance = 0.0F;
            this.inWater = true;
            extinguish();
        } else {
            this.inWater = false;
        }
        return this.inWater;
    }

    private void splash() {
        double speed = Math.sqrt(
            this.motionX * this.motionX * 0.2D + this.motionY * this.motionY + this.motionZ * this.motionZ * 0.2D);
        playSound(
            getSplashSound(),
            Math.min((float) speed * 0.2F, 1.0F),
            1.0F + (this.rand.nextFloat() - this.rand.nextFloat()) * 0.4F);
        double surface = MathHelper.floor_double(this.boundingBox.minY) + 1.0D;
        for (int i = 0; i < 1.0F + this.width * 20.0F; i++) {
            double x = this.posX + (this.rand.nextFloat() * 2.0F - 1.0F) * this.width;
            double z = this.posZ + (this.rand.nextFloat() * 2.0F - 1.0F) * this.width;
            this.worldObj.spawnParticle("splash", x, surface, z, this.motionX, this.motionY, this.motionZ);
        }
    }

    /** The server does not tell the client whether a mob stands on the ground. */
    public boolean isStanding() {
        return !this.worldObj.getCollidingBoundingBoxes(this, this.boundingBox.getOffsetBoundingBox(0.0D, -0.05D, 0.0D))
            .isEmpty();
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (this.worldObj.isRemote) {
            updateLimbSwing();
            return;
        }
        if (!isInWater()) {
            super.moveEntityWithHeading(strafe, forward);
            return;
        }
        // 26.4 travelInWater: no gravity and a drag of 0.9.
        moveFlying(strafe, forward, getAIMoveSpeed());
        this.motionY += this.upwards * getAIMoveSpeed();
        moveEntity(this.motionX, this.motionY, this.motionZ);
        this.motionX *= 0.9D;
        this.motionY *= 0.9D;
        this.motionZ *= 0.9D;
        updateLimbSwing();
    }

    protected float limbSwingPerBlock() {
        return 4.0F;
    }

    private void updateLimbSwing() {
        this.prevLimbSwingAmount = this.limbSwingAmount;
        double dx = this.posX - this.prevPosX;
        double dz = this.posZ - this.prevPosZ;
        float distance = Math.min(MathHelper.sqrt_double(dx * dx + dz * dz) * limbSwingPerBlock(), 1.0F);
        this.limbSwingAmount += (distance - this.limbSwingAmount) * 0.4F;
        this.limbSwing += this.limbSwingAmount;
    }

    @Override
    public SwimSync aqua$getSwimSync() {
        return this.swimSync;
    }

    @Override
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int steps) {
        if (!this.swimSync.ignoresTracker()) super.setPositionAndRotation2(x, y, z, yaw, pitch, steps);
    }

    @Override
    public void setRotationYawHead(float yaw) {
        if (!this.swimSync.ignoresTracker()) super.setRotationYawHead(yaw);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        this.swimSync.tick();
    }

    /** The body follows the smooth yaw instead of snapping to it when the mob starts to move. */
    @Override
    protected float func_110146_f(float yaw, float distance) {
        if (!this.worldObj.isRemote) return super.func_110146_f(yaw, distance);
        this.renderYawOffset = this.rotationYaw;
        return distance;
    }

    @Override
    public void onLivingUpdate() {
        this.swimSync.tickHead();
        this.slowX = this.motionX;
        this.slowZ = this.motionZ;
        super.onLivingUpdate();
    }

    /** Goes to the nearest water surface. */
    protected boolean findWater(int radius) {
        int x = MathHelper.floor_double(this.posX);
        int y = MathHelper.floor_double(this.posY);
        int z = MathHelper.floor_double(this.posZ);
        int nearest = Integer.MAX_VALUE;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    int distance = dx * dx + dy * dy * 2 + dz * dz;
                    if (distance >= nearest || !isWater(x + dx, y + dy, z + dz)
                        || isWater(x + dx, y + dy + 1, z + dz)
                        || this.worldObj.getBlock(x + dx, y + dy + 1, z + dz)
                            .isOpaqueCube())
                        continue;
                    nearest = distance;
                    setGoal(x + dx + 0.5D, y + dy, z + dz + 0.5D, landSpeed(), 200);
                }
            }
        }
        return nearest != Integer.MAX_VALUE;
    }

    protected void wander() {
        for (int i = 0; i < 10; i++) {
            int x = MathHelper.floor_double(this.posX) + this.rand.nextInt(21) - 10;
            int y = MathHelper.floor_double(this.posY) + this.rand.nextInt(15) - 7;
            int z = MathHelper.floor_double(this.posZ) + this.rand.nextInt(21) - 10;
            if (!this.worldObj.blockExists(x, y, z)) continue;
            if (isInWater()) {
                if (!isWater(x, y, z) || !canReach(x + 0.5D, y + 0.3D, z + 0.5D)) continue;
                setGoal(x + 0.5D, y + 0.3D, z + 0.5D, swimSpeed(), 120);
            } else {
                y = MathHelper.floor_double(this.posY);
                setGoal(x + 0.5D, y, z + 0.5D, landSpeed(), 80);
            }
            return;
        }
    }

    protected boolean isWater(int x, int y, int z) {
        return this.worldObj.blockExists(x, y, z) && this.worldObj.getBlock(x, y, z)
            .getMaterial() == Material.water;
    }

    protected boolean canReach(double x, double y, double z) {
        return this.worldObj.rayTraceBlocks(
            Vec3.createVectorHelper(this.posX, this.posY + this.height * 0.5D, this.posZ),
            Vec3.createVectorHelper(x, y, z)) == null;
    }

    protected void goTo(Entity entity, float speed) {
        setGoal(entity.posX, entity.boundingBox.minY + entity.height * 0.3D, entity.posZ, speed, 40);
    }

    protected void setGoal(double x, double y, double z, float speed, int ticks) {
        this.hasGoal = true;
        this.goalX = x;
        this.goalY = y;
        this.goalZ = z;
        this.goalSpeed = speed;
        this.goalTicks = ticks;
    }

    /**
     * 26.4 {@code SmoothSwimmingMoveControl} with the values of the axolotl: 85, 10, 0.1 and 0.5. Everybody else uses
     * them too.
     */
    private void followGoal() {
        this.moveStrafing = 0.0F;
        this.upwards = 0.0F;
        double dx = this.goalX - this.posX;
        double dy = this.goalY - this.posY;
        double dz = this.goalZ - this.posZ;
        double flat = Math.sqrt(dx * dx + dz * dz);
        // Water below the rim of a pool is reached only by stepping over the rim.
        double near = !isInWater() && dy < -0.5D ? 0.1D : 0.4D;
        boolean arrived = flat < near && (Math.abs(dy) < 0.5D || !isInWater());
        if (this.hasGoal && (arrived || --this.goalTicks <= 0)) this.hasGoal = false;
        if (!this.hasGoal) {
            setAIMoveSpeed(0.0F);
            if (isInWater()) this.rotationPitch = turn(this.rotationPitch, 0.0F, 5.0F);
            return;
        }
        float wantedYaw = (float) (Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F;
        if (flat > 0.05D) this.rotationYaw = turn(this.rotationYaw, wantedYaw, 10.0F);
        this.renderYawOffset = this.rotationYaw;
        this.rotationYawHead = this.rotationYaw;
        float speed = this.goalSpeed
            * (float) getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue();
        if (isInWater()) {
            setAIMoveSpeed(speed * 0.1F);
            float wantedPitch = MathHelper
                .clamp_float((float) (-Math.atan2(dy, flat) * 180.0D / Math.PI), -85.0F, 85.0F);
            this.rotationPitch = turn(this.rotationPitch, wantedPitch, 5.0F);
            float pitch = this.rotationPitch * (float) Math.PI / 180.0F;
            setMoveForward(MathHelper.cos(pitch) * speed);
            this.upwards = -MathHelper.sin(pitch) * speed;
            // At the edge of a pool the goal may lie above the water.
            if (this.isCollidedHorizontally && dy > 0.0D && !isWaterAbove()) this.motionY = 0.3D;
        } else {
            float left = Math.abs(MathHelper.wrapAngleTo180_float(this.rotationYaw - wantedYaw));
            float turning = 1.0F - MathHelper.clamp_float((left - 10.0F) / 50.0F, 0.0F, 1.0F);
            this.rotationPitch = 0.0F;
            setAIMoveSpeed(speed * 0.5F * turning);
        }
    }

    private boolean isWaterAbove() {
        return isWater(
            MathHelper.floor_double(this.posX),
            MathHelper.floor_double(this.posY) + 1,
            MathHelper.floor_double(this.posZ));
    }

    protected static float turn(float from, float to, float limit) {
        return from + MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(to - from), -limit, limit);
    }

    /** They have caps of their own in {@link OceanSpawnHandler} and must not take the places of land animals. */
    @Override
    public boolean isCreatureType(EnumCreatureType type, boolean forSpawnCount) {
        return !forSpawnCount && super.isCreatureType(type, false);
    }

    protected boolean seekPartner() {
        EntityAmphibian partner = null;
        double nearest = 64.0D;
        for (EntityAmphibian other : nearby(8.0D)) {
            double distance = getDistanceSqToEntity(other);
            if (other != this && other.isInLove() && distance < nearest) {
                nearest = distance;
                partner = other;
            }
        }
        if (partner == null) {
            this.matingTicks = 0;
            return false;
        }
        goTo(partner, isInWater() ? swimSpeed() : landSpeed());
        if (++this.matingTicks >= 60 && nearest < 9.0D) {
            this.matingTicks = 0;
            breed(partner);
        }
        return true;
    }
}
