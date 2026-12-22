package com.marrybye.oceansandcaves.common.entity;

import java.util.List;
import java.util.Random;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.block.cave.CaveDamage;
import com.marrybye.oceansandcaves.common.item.ItemAxolotlBucket;
import com.marrybye.oceansandcaves.common.item.ItemFishBucket;
import com.marrybye.oceansandcaves.common.item.ModItems;

/**
 * Axolotl of 26.4. Its brain is written out in {@link #think()} in the order of the 26.4 activities: play dead, fight,
 * breed, follow food or an adult, look for water, wander. It swims in a straight line to its goal, because 1.7.10 has
 * no path finder for water.
 */
public class EntityAxolotl extends EntityAnimal implements SwimSync.Swimmer {

    public static final String[] VARIANTS = { "lucy", "wild", "gold", "cyan", "blue" };

    private static final int COMMON_VARIANTS = 4;
    private static final int RARE_VARIANT = 4;
    private static final int RARE_VARIANT_CHANCE = 1200;

    private static final int DATA_VARIANT = 20;
    private static final int DATA_PLAYING_DEAD = 21;
    private static final int DATA_FROM_BUCKET = 22;

    private static final int PLAY_DEAD_TICKS = 200;
    private static final int MAX_MOISTURE = 6000;
    private static final int DAMAGE_INTERVAL = 20;
    private static final int HUNTING_COOLDOWN = 2400;
    private static final int ATTACK_INTERVAL = 20;
    /** 26.4 gives up a target that it could not reach for ten seconds. */
    private static final int MAX_CHASE_TICKS = 200;
    private static final int REGENERATION_STEP = 100;
    private static final int MAX_REGENERATION = 2400;
    private static final double TARGET_RANGE = 8.0D;
    private static final double SUPPORT_RANGE = 20.0D;

    private int playDeadTicks;
    private double slowX;
    private double slowZ;
    private int moisture = MAX_MOISTURE;
    private int huntingCooldown;
    private int attackCooldown;
    private int chaseTicks;
    private int matingTicks;
    private EntityLivingBase prey;

    private boolean hasGoal;
    private double goalX;
    private double goalY;
    private double goalZ;
    private float goalSpeed;
    private int goalTicks;
    private int idleTicks;
    private int waterSearchTicks;
    private float upwards;

    /** Client animation factors: playing dead, in water, on the ground, moving. */
    private final float[] animation = new float[4];
    private final float[] lastAnimation = new float[4];

    public EntityAxolotl(World world) {
        super(world);
        setSize(0.75F, 0.42F);
        this.stepHeight = 1.0F;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(DATA_VARIANT, (byte) 0);
        this.dataWatcher.addObject(DATA_PLAYING_DEAD, (byte) 0);
        this.dataWatcher.addObject(DATA_FROM_BUCKET, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(14.0D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(1.0D);
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    public int getVariant() {
        return MathHelper.clamp_int(this.dataWatcher.getWatchableObjectByte(DATA_VARIANT), 0, VARIANTS.length - 1);
    }

    public void setVariant(int variant) {
        this.dataWatcher.updateObject(DATA_VARIANT, (byte) MathHelper.clamp_int(variant, 0, VARIANTS.length - 1));
    }

    public static int randomCommonVariant(Random random) {
        return random.nextInt(COMMON_VARIANTS);
    }

    public boolean isPlayingDead() {
        return this.dataWatcher.getWatchableObjectByte(DATA_PLAYING_DEAD) != 0;
    }

    private void setPlayingDead(boolean dead) {
        this.dataWatcher.updateObject(DATA_PLAYING_DEAD, (byte) (dead ? 1 : 0));
    }

    public boolean isFromBucket() {
        return this.dataWatcher.getWatchableObjectByte(DATA_FROM_BUCKET) != 0;
    }

    public void setFromBucket(boolean fromBucket) {
        this.dataWatcher.updateObject(DATA_FROM_BUCKET, (byte) (fromBucket ? 1 : 0));
    }

    // --- saved data --------------------------------------------------------------------------------------------------

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("Variant", getVariant());
        tag.setBoolean("FromBucket", isFromBucket());
        tag.setInteger("Moisture", this.moisture);
        tag.setInteger("HuntingCooldown", this.huntingCooldown);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setVariant(tag.getInteger("Variant"));
        setFromBucket(tag.getBoolean("FromBucket"));
        if (tag.hasKey("Moisture")) this.moisture = tag.getInteger("Moisture");
        this.huntingCooldown = tag.getInteger("HuntingCooldown");
    }

    public void writeBucketData(NBTTagCompound tag) {
        tag.setInteger("Variant", getVariant());
        tag.setInteger("Age", getGrowingAge());
        tag.setFloat("Health", getHealth());
        tag.setInteger("HuntingCooldown", this.huntingCooldown);
        if (hasCustomNameTag()) tag.setString("CustomName", getCustomNameTag());
    }

    public void readBucketData(NBTTagCompound tag) {
        setVariant(tag.getInteger("Variant"));
        setGrowingAge(tag.getInteger("Age"));
        if (tag.hasKey("Health")) setHealth(tag.getFloat("Health"));
        this.huntingCooldown = tag.getInteger("HuntingCooldown");
        if (tag.hasKey("CustomName")) setCustomNameTag(tag.getString("CustomName"));
    }

    // --- spawning ----------------------------------------------------------------------------------------------------

    /** Axolotls have a cap of their own in 26.4 and must not take the places of land animals. */
    @Override
    public boolean isCreatureType(EnumCreatureType type, boolean forSpawnCount) {
        return !forSpawnCount && super.isCreatureType(type, false);
    }

    @Override
    public boolean canDespawn() {
        return !isFromBucket() && !hasCustomNameTag() && !getLeashed();
    }

    // --- life in water -----------------------------------------------------------------------------------------------

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByWater() {
        return false;
    }

    /** The vanilla test looks at a box 0.8 blocks lower than the entity, which is nothing for such a flat animal. */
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

    @Override
    public float getEyeHeight() {
        return isChild() ? 0.09375F : 0.2751F;
    }

    @Override
    public void onEntityUpdate() {
        super.onEntityUpdate();
        if (this.worldObj.isRemote) {
            updateAnimation();
            return;
        }
        if (!isEntityAlive()) return;
        if (isWet()) {
            this.moisture = MAX_MOISTURE;
        } else if (--this.moisture <= -DAMAGE_INTERVAL) {
            this.moisture = 0;
            attackEntityFrom(CaveDamage.DRY_OUT, 2.0F);
        }
    }

    private void updateAnimation() {
        boolean dead = isPlayingDead();
        boolean water = !dead && isInWater();
        boolean ground = !dead && !water && isStanding();
        boolean moving = this.limbSwingAmount > 0.01F || this.rotationPitch != this.prevRotationPitch
            || this.rotationYaw != this.prevRotationYaw;
        boolean[] active = { dead, water, ground, moving };
        for (int i = 0; i < active.length; i++) {
            this.lastAnimation[i] = this.animation[i];
            this.animation[i] = MathHelper.clamp_float(this.animation[i] + (active[i] ? 0.1F : -0.1F), 0.0F, 1.0F);
        }
    }

    /** The server does not tell the client whether a mob stands on the ground. */
    public boolean isStanding() {
        return !this.worldObj.getCollidingBoundingBoxes(this, this.boundingBox.getOffsetBoundingBox(0.0D, -0.05D, 0.0D))
            .isEmpty();
    }

    /** 26.4 {@code BinaryAnimator}: ten ticks with a sine curve at both ends. */
    public float getAnimation(int index, float partialTicks) {
        float value = this.lastAnimation[index] + (this.animation[index] - this.lastAnimation[index]) * partialTicks;
        return 0.5F - 0.5F * MathHelper.cos(value * (float) Math.PI);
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

    private void updateLimbSwing() {
        this.prevLimbSwingAmount = this.limbSwingAmount;
        double dx = this.posX - this.prevPosX;
        double dz = this.posZ - this.prevPosZ;
        float distance = Math.min(MathHelper.sqrt_double(dx * dx + dz * dz) * 4.0F, 1.0F);
        this.limbSwingAmount += (distance - this.limbSwingAmount) * 0.4F;
        this.limbSwing += this.limbSwingAmount;
    }

    // --- brain -------------------------------------------------------------------------------------------------------

    private final SwimSync swimSync = new SwimSync(this);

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

    /**
     * 1.7.10 stops everything slower than 0.005, 26.4 only below 0.003, and an axolotl on land moves between the two.
     */
    @Override
    protected void updateAITasks() {
        this.motionX = SwimSync.keepSlow(this.motionX, this.slowX);
        this.motionZ = SwimSync.keepSlow(this.motionZ, this.slowZ);
        this.entityAge++;
        this.worldObj.theProfiler.startSection("axolotl");
        despawnEntity();
        getEntitySenses().clearSensingCache();
        getLookHelper().onUpdateLook();
        if (this.huntingCooldown > 0) this.huntingCooldown--;
        if (this.attackCooldown > 0) this.attackCooldown--;
        if (this.playDeadTicks > 0) {
            this.playDeadTicks = isInWater() ? this.playDeadTicks - 1 : 0;
            this.prey = null;
            this.hasGoal = false;
        }
        setPlayingDead(this.playDeadTicks > 0);
        if (this.playDeadTicks <= 0) think();
        followGoal();
        this.worldObj.theProfiler.endSection();
    }

    private float speed(float inWater) {
        return isInWater() ? inWater : 0.15F;
    }

    private void think() {
        if (isInLove()) {
            stopHunting(false);
            if (seekPartner()) return;
        } else {
            this.matingTicks = 0;
            if (hunt()) return;
        }
        EntityPlayer feeder = findFeeder();
        if (feeder != null) {
            if (getDistanceSqToEntity(feeder) > 6.25D) goTo(feeder, speed(0.5F));
            else this.hasGoal = false;
            getLookHelper().setLookPositionWithEntity(feeder, 30.0F, 30.0F);
            return;
        }
        if (isChild() && followAdult()) return;
        if (this.hasGoal) return;
        if (!isInWater() && --this.waterSearchTicks <= 0) {
            this.waterSearchTicks = 20;
            if (findWater()) return;
        }
        if (--this.idleTicks <= 0) {
            this.idleTicks = 10 + this.rand.nextInt(isInWater() ? 40 : 100);
            wander();
        }
    }

    /** The target must be in water, within eight blocks and in sight. */
    private boolean isPrey(EntityLivingBase entity) {
        if (!entity.isEntityAlive() || !entity.isInWater()
            || getDistanceSqToEntity(entity) > TARGET_RANGE * TARGET_RANGE) return false;
        boolean enemy = entity instanceof EntityDrowned || entity instanceof EntityGuardian;
        boolean food = entity instanceof EntityAquaFish || entity instanceof EntitySquid;
        return (enemy || food && this.huntingCooldown <= 0) && canEntityBeSeen(entity);
    }

    private boolean hunt() {
        if (this.prey == null) {
            if ((this.ticksExisted + getEntityId()) % 10 != 0) return false;
            double nearest = Double.MAX_VALUE;
            @SuppressWarnings("unchecked")
            List<EntityLivingBase> around = this.worldObj.getEntitiesWithinAABB(
                EntityLivingBase.class,
                this.boundingBox.expand(TARGET_RANGE, TARGET_RANGE, TARGET_RANGE));
            for (EntityLivingBase entity : around) {
                double distance = getDistanceSqToEntity(entity);
                if (distance < nearest && isPrey(entity)) {
                    nearest = distance;
                    this.prey = entity;
                }
            }
            this.chaseTicks = 0;
            if (this.prey == null) return false;
        }
        if (!this.prey.isEntityAlive()) {
            EntityLivingBase killer = this.prey.func_94060_bK();
            if (killer instanceof EntityPlayer player && getDistanceToEntity(player) <= SUPPORT_RANGE) {
                support(player);
            }
            stopHunting(true);
            return false;
        }
        if (getDistanceSqToEntity(this.prey) > 256.0D || ++this.chaseTicks > MAX_CHASE_TICKS) {
            stopHunting(true);
            return false;
        }
        goTo(this.prey, speed(0.6F));
        double reach = this.width * 2.0F * this.width * 2.0F + this.prey.width;
        if (this.attackCooldown <= 0
            && getDistanceSq(this.prey.posX, this.prey.boundingBox.minY, this.prey.posZ) <= Math.max(reach, 1.5D)) {
            this.attackCooldown = ATTACK_INTERVAL;
            this.chaseTicks = 0;
            playSound("oceansandcaves:entity.axolotl.attack", 1.0F, getSoundPitch());
            this.prey.attackEntityFrom(DamageSource.causeMobDamage(this), 2.0F);
        }
        return true;
    }

    private void stopHunting(boolean cooldown) {
        if (this.prey == null) return;
        this.prey = null;
        this.hasGoal = false;
        if (cooldown) this.huntingCooldown = HUNTING_COOLDOWN;
    }

    /** Regeneration for a player who killed the target of an axolotl. */
    private static void support(EntityPlayer player) {
        PotionEffect regeneration = player.getActivePotionEffect(Potion.regeneration);
        int left = regeneration == null ? 0 : regeneration.getDuration();
        if (left < MAX_REGENERATION) {
            player.addPotionEffect(
                new PotionEffect(Potion.regeneration.id, Math.min(MAX_REGENERATION, left + REGENERATION_STEP), 0));
        }
        player.removePotionEffect(Potion.digSlowdown.id);
    }

    private boolean seekPartner() {
        EntityAxolotl partner = null;
        double nearest = 64.0D;
        for (EntityAxolotl other : nearbyAxolotls(8.0D)) {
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
        goTo(partner, isInWater() ? 0.5F : 0.15F);
        if (++this.matingTicks >= 60 && nearest < 9.0D) {
            this.matingTicks = 0;
            breed(partner);
        }
        return true;
    }

    private void breed(EntityAxolotl partner) {
        EntityAxolotl baby = createChild(partner);
        setGrowingAge(6000);
        partner.setGrowingAge(6000);
        resetInLove();
        partner.resetInLove();
        baby.setGrowingAge(-24000);
        baby.setLocationAndAngles(this.posX, this.posY, this.posZ, 0.0F, 0.0F);
        baby.func_110163_bv();
        this.worldObj.spawnEntityInWorld(baby);
        this.worldObj.setEntityState(this, (byte) 18);
        if (this.worldObj.getGameRules()
            .getGameRuleBooleanValue("doMobLoot")) {
            this.worldObj.spawnEntityInWorld(
                new EntityXPOrb(this.worldObj, this.posX, this.posY, this.posZ, 1 + this.rand.nextInt(7)));
        }
    }

    @Override
    public EntityAxolotl createChild(EntityAgeable partner) {
        EntityAxolotl baby = new EntityAxolotl(this.worldObj);
        if (this.rand.nextInt(RARE_VARIANT_CHANCE) == 0) baby.setVariant(RARE_VARIANT);
        else baby.setVariant(
            this.rand.nextBoolean() || !(partner instanceof EntityAxolotl other) ? getVariant() : other.getVariant());
        return baby;
    }

    @SuppressWarnings("unchecked")
    private List<EntityAxolotl> nearbyAxolotls(double range) {
        return this.worldObj.getEntitiesWithinAABB(EntityAxolotl.class, this.boundingBox.expand(range, range, range));
    }

    private EntityPlayer findFeeder() {
        EntityPlayer player = this.worldObj.getClosestPlayerToEntity(this, 10.0D);
        return player != null && isBreedingItem(player.getCurrentEquippedItem()) ? player : null;
    }

    private boolean followAdult() {
        if (this.hasGoal || this.ticksExisted % 10 != 0) return false;
        EntityAxolotl adult = null;
        double nearest = 256.0D;
        for (EntityAxolotl other : nearbyAxolotls(16.0D)) {
            double distance = getDistanceSqToEntity(other);
            if (!other.isChild() && distance < nearest) {
                nearest = distance;
                adult = other;
            }
        }
        if (adult == null || nearest < 25.0D) return false;
        goTo(adult, speed(0.6F));
        return true;
    }

    private boolean findWater() {
        int x = MathHelper.floor_double(this.posX);
        int y = MathHelper.floor_double(this.posY);
        int z = MathHelper.floor_double(this.posZ);
        int nearest = Integer.MAX_VALUE;
        for (int dx = -6; dx <= 6; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                for (int dz = -6; dz <= 6; dz++) {
                    int distance = dx * dx + dy * dy * 2 + dz * dz;
                    if (distance >= nearest || !isWater(x + dx, y + dy, z + dz)
                        || isWater(x + dx, y + dy + 1, z + dz)
                        || this.worldObj.getBlock(x + dx, y + dy + 1, z + dz)
                            .isOpaqueCube())
                        continue;
                    nearest = distance;
                    setGoal(x + dx + 0.5D, y + dy, z + dz + 0.5D, 0.15F, 200);
                }
            }
        }
        return nearest != Integer.MAX_VALUE;
    }

    private void wander() {
        for (int i = 0; i < 10; i++) {
            int x = MathHelper.floor_double(this.posX) + this.rand.nextInt(21) - 10;
            int y = MathHelper.floor_double(this.posY) + this.rand.nextInt(15) - 7;
            int z = MathHelper.floor_double(this.posZ) + this.rand.nextInt(21) - 10;
            if (!this.worldObj.blockExists(x, y, z)) continue;
            if (isInWater()) {
                if (!isWater(x, y, z) || !canReach(x + 0.5D, y + 0.3D, z + 0.5D)) continue;
                setGoal(x + 0.5D, y + 0.3D, z + 0.5D, 0.5F, 120);
            } else {
                y = MathHelper.floor_double(this.posY);
                setGoal(x + 0.5D, y, z + 0.5D, 0.15F, 80);
            }
            return;
        }
    }

    private boolean isWater(int x, int y, int z) {
        return this.worldObj.blockExists(x, y, z) && this.worldObj.getBlock(x, y, z)
            .getMaterial() == Material.water;
    }

    private boolean canReach(double x, double y, double z) {
        return this.worldObj.rayTraceBlocks(
            Vec3.createVectorHelper(this.posX, this.posY + this.height * 0.5D, this.posZ),
            Vec3.createVectorHelper(x, y, z)) == null;
    }

    // --- movement ----------------------------------------------------------------------------------------------------

    private void goTo(Entity entity, float speed) {
        setGoal(entity.posX, entity.boundingBox.minY + entity.height * 0.3D, entity.posZ, speed, 40);
    }

    private void setGoal(double x, double y, double z, float speed, int ticks) {
        this.hasGoal = true;
        this.goalX = x;
        this.goalY = y;
        this.goalZ = z;
        this.goalSpeed = speed;
        this.goalTicks = ticks;
    }

    /** 26.4 {@code SmoothSwimmingMoveControl} with the values of the axolotl: 85, 10, 0.1 and 0.5. */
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

    private static float turn(float from, float to, float limit) {
        return from + MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(to - from), -limit, limit);
    }

    // --- damage ------------------------------------------------------------------------------------------------------

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        float health = getHealth();
        if (!this.worldObj.isRemote && this.rand.nextInt(3) == 0
            && (this.rand.nextInt(3) < amount || health / getMaxHealth() < 0.5F)
            && amount < health
            && isInWater()
            && (source.getEntity() != null || source.getSourceOfDamage() != null)
            && !isPlayingDead()) {
            this.playDeadTicks = PLAY_DEAD_TICKS;
            addPotionEffect(new PotionEffect(Potion.regeneration.id, PLAY_DEAD_TICKS, 0));
        }
        return super.attackEntityFrom(source, amount);
    }

    // --- players -----------------------------------------------------------------------------------------------------

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return stack != null && stack.getItem() == ModItems.tropicalFishBucket;
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack held = player.getCurrentEquippedItem();
        if (held != null && isEntityAlive()) {
            if (held.getItem() == Items.water_bucket) {
                if (!this.worldObj.isRemote) {
                    playSound("oceansandcaves:item.bucket.fill_axolotl", 1.0F, 1.0F);
                    ItemFishBucket.giveFilled(player, held, ItemAxolotlBucket.fill(this));
                    setDead();
                }
                return true;
            }
            if (isBreedingItem(held)) {
                boolean child = isChild();
                if (!child && (getGrowingAge() != 0 || isInLove())) return false;
                if (!player.capabilities.isCreativeMode) {
                    player.inventory
                        .setInventorySlotContents(player.inventory.currentItem, new ItemStack(Items.water_bucket));
                }
                // A tenth of the time that is left, as for every young animal of 26.4.
                if (child) addGrowth(-getGrowingAge() / 20 / 10);
                else func_146082_f(player);
                return true;
            }
        }
        return super.interact(player);
    }

    // --- sounds ------------------------------------------------------------------------------------------------------

    @Override
    protected String getLivingSound() {
        if (isPlayingDead()) return null;
        return isInWater() ? "oceansandcaves:entity.axolotl.idle_water" : "oceansandcaves:entity.axolotl.idle_air";
    }

    @Override
    protected String getHurtSound() {
        return "oceansandcaves:entity.axolotl.hurt";
    }

    @Override
    protected String getDeathSound() {
        return "oceansandcaves:entity.axolotl.death";
    }

    @Override
    protected String getSwimSound() {
        return "oceansandcaves:entity.axolotl.swim";
    }

    @Override
    protected String getSplashSound() {
        return "oceansandcaves:entity.axolotl.splash";
    }

    @Override
    public net.minecraft.item.ItemStack getPickedResult(net.minecraft.util.MovingObjectPosition target) {
        return com.marrybye.oceansandcaves.common.item.ItemSpawnEgg.of(this);
    }
}
