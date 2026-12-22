package com.marrybye.oceansandcaves.common.entity;

import java.util.List;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

import com.marrybye.oceansandcaves.common.block.ModBlocks;
import com.marrybye.oceansandcaves.common.item.ModItems;
import com.marrybye.oceansandcaves.common.util.LineOfSightHelper;
import com.marrybye.oceansandcaves.common.world.AquaBiomes;
import com.marrybye.oceansandcaves.common.world.OceanBlockPlacer;
import com.marrybye.oceansandcaves.config.ConfigHandler;
import com.marrybye.oceansandcaves.network.NetworkHandler;
import com.marrybye.oceansandcaves.network.message.PacketElderGuardianEffect;

/**
 * Direct port of Minecraft 26.4 {@code Guardian} and {@code ElderGuardian}: full 3D underwater swimming (never floating
 * to the surface), laser charge & beam attack (80 ticks / 60 ticks for Elder), thorns retaliation when spikes are
 * extended, Elder Guardian Mining Fatigue III aura, client-side tail/spike/eye animation, and flopping on land.
 */
public class EntityGuardian extends EntityWaterMob implements IMob, SwimSync.Swimmer {

    private static final int DATA_ELDER = 21;
    private static final int DATA_MOVING = 22;
    private static final int DATA_ATTACK_TARGET = 23;

    public static final int ATTACK_TIME = 80;
    public static final int ELDER_ATTACK_TIME = 60;
    private static final int ELDER_EFFECT_INTERVAL = 1200;
    private static final double ELDER_EFFECT_RADIUS = 50.0D;
    private static final int ELDER_EFFECT_DURATION = 6000;
    private static final int ELDER_EFFECT_AMPLIFIER = 2;

    /** 26.4 turns to a target at once (90 degrees per tick), which looks like a jerk. */
    private static final float TARGET_TURN = 20.0F;

    private boolean hasSwimTarget;
    private double swimTargetX;
    private double swimTargetY;
    private double swimTargetZ;
    private double swimSpeed;

    // Client-side animation state (exact 26.4 Guardian fields)
    private float clientSideTailAnimation;
    private float clientSideTailAnimationO;
    private float clientSideTailAnimationSpeed;
    private float clientSideSpikesAnimation;
    private float clientSideSpikesAnimationO;
    private int clientSideAttackTime;
    private int lastSyncedTargetId;
    private EntityLivingBase clientSideCachedAttackTarget;

    private final EntityAIGuardianWander wanderGoal;

    public EntityGuardian(World world) {
        super(world);
        this.experienceValue = 10;
        setSize(0.85F, 0.85F);
        this.clientSideTailAnimation = this.rand.nextFloat();
        this.clientSideTailAnimationO = this.clientSideTailAnimation;

        this.wanderGoal = new EntityAIGuardianWander(this);
        this.tasks.addTask(4, new EntityAIGuardianAttack(this));
        this.tasks.addTask(7, this.wanderGoal);
        this.tasks.addTask(8, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        this.tasks.addTask(9, new EntityAILookIdle(this));

        this.targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        this.targetTasks.addTask(2, new EntityAIGuardianNearestTarget(this));
    }

    @Override
    public String getCommandSenderName() {
        if (hasCustomNameTag()) {
            return getCustomNameTag();
        }
        return StatCollector.translateToLocal(
            isElder() ? "entity.oceansandcaves.elder_guardian.name" : "entity.oceansandcaves.guardian.name");
    }

    @Override
    public int getTalkInterval() {
        return 160;
    }

    @Override
    protected String getLivingSound() {
        if (isElder()) {
            return isInWater() ? "oceansandcaves:entity.elder_guardian.ambient"
                : "oceansandcaves:entity.elder_guardian.ambient_land";
        }
        return isInWater() ? "oceansandcaves:entity.guardian.ambient" : "oceansandcaves:entity.guardian.ambient_land";
    }

    @Override
    protected String getHurtSound() {
        if (isElder()) {
            return isInWater() ? "oceansandcaves:entity.elder_guardian.hurt"
                : "oceansandcaves:entity.elder_guardian.hurt_land";
        }
        return isInWater() ? "oceansandcaves:entity.guardian.hurt" : "oceansandcaves:entity.guardian.hurt_land";
    }

    @Override
    protected String getDeathSound() {
        if (isElder()) {
            return isInWater() ? "oceansandcaves:entity.elder_guardian.death"
                : "oceansandcaves:entity.elder_guardian.death_land";
        }
        return isInWater() ? "oceansandcaves:entity.guardian.death" : "oceansandcaves:entity.guardian.death_land";
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(DATA_ELDER, (byte) 0);
        this.dataWatcher.addObject(DATA_MOVING, (byte) 0);
        this.dataWatcher.addObject(DATA_ATTACK_TARGET, 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(30.0D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.5D);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(6.0D);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16.0D);
    }

    @Override
    public float getEyeHeight() {
        return this.height * 0.5F;
    }

    public int getAttackDuration() {
        return isElder() ? ELDER_ATTACK_TIME : ATTACK_TIME;
    }

    public boolean isElder() {
        return this.dataWatcher.getWatchableObjectByte(DATA_ELDER) != 0;
    }

    public void setElder(boolean elder) {
        this.dataWatcher.updateObject(DATA_ELDER, (byte) (elder ? 1 : 0));
        if (elder) {
            setSize(1.9975F, 1.9975F);
            this.experienceValue = 10;
            getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(80.0D);
            getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.3D);
            getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(8.0D);
            getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(20.0D);
            this.func_110163_bv(); // setPersistenceRequired so monument Elder Guardians never despawn
        } else {
            setSize(0.85F, 0.85F);
            getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(30.0D);
            getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.5D);
            getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(6.0D);
            getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16.0D);
        }
        setHealth(getMaxHealth());
    }

    public boolean isMoving() {
        return this.dataWatcher.getWatchableObjectByte(DATA_MOVING) != 0;
    }

    public void setMoving(boolean moving) {
        this.dataWatcher.updateObject(DATA_MOVING, (byte) (moving ? 1 : 0));
    }

    public void setActiveAttackTarget(int entityId) {
        this.dataWatcher.updateObject(DATA_ATTACK_TARGET, entityId);
    }

    public int getActiveAttackTargetId() {
        return this.dataWatcher.getWatchableObjectInt(DATA_ATTACK_TARGET);
    }

    public boolean hasActiveAttackTarget() {
        return getActiveAttackTargetId() != 0;
    }

    public EntityLivingBase getActiveAttackTarget() {
        int id = getActiveAttackTargetId();
        if (id == 0) {
            this.clientSideCachedAttackTarget = null;
            return null;
        }
        if (this.worldObj.isRemote) {
            if (this.clientSideCachedAttackTarget != null && this.clientSideCachedAttackTarget.getEntityId() == id
                && this.clientSideCachedAttackTarget.isEntityAlive()) {
                return this.clientSideCachedAttackTarget;
            }
            Entity entity = this.worldObj.getEntityByID(id);
            if (entity instanceof EntityLivingBase) {
                this.clientSideCachedAttackTarget = (EntityLivingBase) entity;
                return this.clientSideCachedAttackTarget;
            }
            this.clientSideCachedAttackTarget = null;
            return null;
        }
        return getAttackTarget();
    }

    public float getTailAnimation(float partialTicks) {
        return this.clientSideTailAnimationO
            + (this.clientSideTailAnimation - this.clientSideTailAnimationO) * partialTicks;
    }

    public float getSpikesAnimation(float partialTicks) {
        return this.clientSideSpikesAnimationO
            + (this.clientSideSpikesAnimation - this.clientSideSpikesAnimationO) * partialTicks;
    }

    public float getAttackAnimationScale(float partialTicks) {
        return ((float) this.clientSideAttackTime + partialTicks) / (float) getAttackDuration();
    }

    public float getClientSideAttackTime() {
        return (float) this.clientSideAttackTime;
    }

    void setSwimTarget(double x, double y, double z, double speed) {
        this.swimTargetX = x;
        this.swimTargetY = y;
        this.swimTargetZ = z;
        this.swimSpeed = speed;
        this.hasSwimTarget = true;
    }

    void clearSwimTarget() {
        this.hasSwimTarget = false;
        setMoving(false);
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public void onEntityUpdate() {
        super.onEntityUpdate();
        // 26.4 guardians never drown on land: EntityWaterMob's air loss is neutralized every tick.
        this.setAir(300);
    }

    @Override
    protected boolean canDespawn() {
        return !isElder();
    }

    /** Guardians count as monsters like in 26.4, not against the five water creatures of squid and other mods. */
    @Override
    public boolean isCreatureType(EnumCreatureType type, boolean forSpawnCount) {
        return !(forSpawnCount && type == EnumCreatureType.waterCreature) && super.isCreatureType(type, forSpawnCount);
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!ConfigHandler.OceanConfig.spawnGuardians) return false;
        if (this.worldObj.difficultySetting == EnumDifficulty.PEACEFUL) return false;
        int x = MathHelper.floor_double(this.posX);
        int y = MathHelper.floor_double(this.posY);
        int z = MathHelper.floor_double(this.posZ);
        if (y >= OceanBlockPlacer.seaLevel(this.worldObj) - 9) return false;
        if (this.worldObj.getEntitiesWithinAABB(EntityGuardian.class, this.boundingBox.expand(24.0D, 24.0D, 24.0D))
            .size() >= 2) {
            return false;
        }
        BiomeGenBase biome = this.worldObj.getBiomeGenForCoords(x, z);
        if (!AquaBiomes.isDeep(biome)) return false;
        return this.worldObj.getBlock(x, y, z)
            .getMaterial() == Material.water
            && this.worldObj.getBlock(x, y + 1, z)
                .getMaterial() == Material.water
            && this.worldObj.checkNoEntityCollision(this.boundingBox);
    }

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

    /** The body follows the smooth yaw instead of snapping to it when the mob starts to move. */
    @Override
    protected float func_110146_f(float yaw, float distance) {
        if (!this.worldObj.isRemote) return super.func_110146_f(yaw, distance);
        this.renderYawOffset = this.rotationYaw;
        return distance;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        this.swimSync.tick();
        if (!this.worldObj.isRemote && this.worldObj.difficultySetting == EnumDifficulty.PEACEFUL) {
            setDead();
        }
    }

    @Override
    public void onLivingUpdate() {
        this.swimSync.tickHead();
        // Keep size synced on clients when Elder flag arrives via DataWatcher.
        boolean elderFlag = isElder();
        if (elderFlag && this.width < 1.5F) {
            setSize(1.9975F, 1.9975F);
        }

        if (this.isEntityAlive()) {
            if (this.worldObj.isRemote) {
                updateClientAnimations();
            } else if (elderFlag && (this.ticksExisted + getEntityId()) % ELDER_EFFECT_INTERVAL == 0) {
                applyElderMiningFatigue();
            }

            // Exact 26.4 flopping when out of water on land.
            if (!this.worldObj.isRemote && !isInWater() && this.onGround && this.isCollidedVertically) {
                this.motionY += 0.4D;
                this.motionX += (this.rand.nextFloat() * 2.0F - 1.0F) * 0.4F;
                this.motionZ += (this.rand.nextFloat() * 2.0F - 1.0F) * 0.4F;
                this.rotationYaw = this.rand.nextFloat() * 360.0F;
                this.onGround = false;
                this.isAirBorne = true;
                playSound(
                    isElder() ? "oceansandcaves:entity.elder_guardian.flop" : "oceansandcaves:entity.guardian.flop",
                    1.0F,
                    1.0F);
            }

            if (hasActiveAttackTarget()) {
                this.rotationYaw = this.rotationYawHead;
                if (this.worldObj.isRemote) {
                    // The client looks at the target by itself.
                    this.swimSync.stopHead();
                    this.newRotationYaw = this.rotationYaw;
                    this.newRotationPitch = this.rotationPitch;
                }
            }
        }

        super.onLivingUpdate();
    }

    @Override
    protected void updateAITasks() {
        super.updateAITasks();
        // Run after vanilla EntityMoveHelper.onUpdateMoveHelper(), which otherwise resets moveForward to 0 every tick.
        updateServerMovement();
    }

    private void updateClientAnimations() {
        this.clientSideTailAnimationO = this.clientSideTailAnimation;
        if (!isInWater()) {
            this.clientSideTailAnimationSpeed = 2.0F;
        } else if (isMoving()) {
            if (this.clientSideTailAnimationSpeed < 0.5F) {
                this.clientSideTailAnimationSpeed = 4.0F;
            } else {
                this.clientSideTailAnimationSpeed += (0.5F - this.clientSideTailAnimationSpeed) * 0.1F;
            }
        } else {
            this.clientSideTailAnimationSpeed += (0.125F - this.clientSideTailAnimationSpeed) * 0.2F;
        }
        this.clientSideTailAnimation += this.clientSideTailAnimationSpeed;

        this.clientSideSpikesAnimationO = this.clientSideSpikesAnimation;
        if (!isInWater()) {
            this.clientSideSpikesAnimation = this.rand.nextFloat();
        } else if (isMoving()) {
            this.clientSideSpikesAnimation += (0.0F - this.clientSideSpikesAnimation) * 0.25F;
        } else {
            this.clientSideSpikesAnimation += (1.0F - this.clientSideSpikesAnimation) * 0.06F;
        }

        if (isMoving() && isInWater()) {
            double lookX = -MathHelper.sin(this.rotationYaw * (float) Math.PI / 180.0F);
            double lookZ = MathHelper.cos(this.rotationYaw * (float) Math.PI / 180.0F);
            for (int i = 0; i < 2; i++) {
                this.worldObj.spawnParticle(
                    "bubble",
                    this.posX + (this.rand.nextDouble() - 0.5D) * this.width - lookX * 1.5D,
                    this.posY + this.rand.nextDouble() * this.height,
                    this.posZ + (this.rand.nextDouble() - 0.5D) * this.width - lookZ * 1.5D,
                    0.0D,
                    0.0D,
                    0.0D);
            }
        }

        int currentTargetId = getActiveAttackTargetId();
        if (currentTargetId != this.lastSyncedTargetId) {
            this.lastSyncedTargetId = currentTargetId;
            this.clientSideAttackTime = 0;
            this.clientSideCachedAttackTarget = null;
        }

        if (currentTargetId != 0) {
            if (this.clientSideAttackTime < getAttackDuration()) {
                this.clientSideAttackTime++;
            }
            EntityLivingBase target = getActiveAttackTarget();
            if (target != null) {
                getLookHelper().setLookPositionWithEntity(target, TARGET_TURN, TARGET_TURN);
                getLookHelper().onUpdateLook();

                double scale = getAttackAnimationScale(0.0F);
                double dx = target.posX - this.posX;
                double dy = target.posY + target.height * 0.5D - (this.posY + getEyeHeight());
                double dz = target.posZ - this.posZ;
                double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (dist > 0.01D) {
                    dx /= dist;
                    dy /= dist;
                    dz /= dist;
                    double step = this.rand.nextDouble();
                    while (step < dist) {
                        step += 1.8D - scale + this.rand.nextDouble() * (1.7D - scale);
                        this.worldObj.spawnParticle(
                            "bubble",
                            this.posX + dx * step,
                            this.posY + getEyeHeight() + dy * step,
                            this.posZ + dz * step,
                            0.0D,
                            0.0D,
                            0.0D);
                    }
                }
            }
        } else {
            this.clientSideAttackTime = 0;
        }
    }

    /**
     * Exact 26.4 {@code GuardianMoveControl}: steers smoothly in 3D underwater without surfacing.
     */
    private void updateServerMovement() {
        if (!isInWater() || !this.hasSwimTarget) {
            this.setAIMoveSpeed(0.0F);
            this.moveForward = 0.0F;
            setMoving(false);
            return;
        }

        double dx = this.swimTargetX - this.posX;
        double dy = this.swimTargetY - this.posY;
        double dz = this.swimTargetZ - this.posZ;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double reachDist = Math.max(1.25D, this.width + 0.5D);
        if (dist < reachDist) {
            this.setAIMoveSpeed(0.0F);
            this.moveForward = 0.0F;
            clearSwimTarget();
            return;
        }

        double nx = dx / dist;
        double ny = dy / dist;
        double nz = dz / dist;
        float targetYaw = (float) (Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F;
        this.rotationYaw = limitAngle(this.rotationYaw, targetYaw, 30.0F);
        this.renderYawOffset = this.rotationYaw;

        float baseSpeed = (float) (this.swimSpeed
            * getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue());
        float speed = this.getAIMoveSpeed() + (baseSpeed - this.getAIMoveSpeed()) * 0.125F;
        this.setAIMoveSpeed(speed);

        double wobble = Math.sin((this.ticksExisted + getEntityId()) * 0.5D) * 0.05D;
        double cosYaw = Math.cos(this.rotationYaw * (float) Math.PI / 180.0F);
        double sinYaw = Math.sin(this.rotationYaw * (float) Math.PI / 180.0F);
        this.motionX += wobble * cosYaw;
        this.motionZ += wobble * sinYaw;
        double wobbleY = Math.sin((this.ticksExisted + getEntityId()) * 0.75D) * 0.05D;
        this.motionY += wobbleY * (sinYaw + cosYaw) * 0.25D;
        this.motionY += (double) speed * ny * 0.1D;

        // Forward thrust in facing direction (26.4 Mob.setSpeed -> setZza + Guardian.travelInWater).
        this.moveForward = speed;
        double lookX = this.posX + nx * 2.0D;
        double lookY = this.posY + getEyeHeight() + ny;
        double lookZ = this.posZ + nz * 2.0D;
        getLookHelper().setLookPosition(lookX, lookY, lookZ, 10.0F, 40.0F);
        setMoving(true);
    }

    private static float limitAngle(float current, float target, float maxDelta) {
        float delta = MathHelper.wrapAngleTo180_float(target - current);
        if (delta > maxDelta) delta = maxDelta;
        if (delta < -maxDelta) delta = -maxDelta;
        return current + delta;
    }

    /**
     * Exact 26.4 {@code Guardian.travelInWater}: 3D swimming drag (0.9) and gentle sink (-0.005) when idle.
     */
    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (this.worldObj.isRemote) {
            updateClientLimbSwing();
            return;
        }
        if (isInWater()) {
            moveFlying(strafe, forward, 0.1F);
            moveEntity(this.motionX, this.motionY, this.motionZ);
            this.motionX *= 0.9D;
            this.motionY *= 0.9D;
            this.motionZ *= 0.9D;
            if (!isMoving() && getAttackTarget() == null) {
                this.motionY -= 0.005D;
            }
            // Prevent guardians from breaching out of the water surface.
            int bx = MathHelper.floor_double(this.posX);
            int by = MathHelper.floor_double(this.posY + this.height + 0.5D);
            int bz = MathHelper.floor_double(this.posZ);
            if (this.worldObj.getBlock(bx, by, bz)
                .getMaterial() != Material.water && this.motionY > 0.0D) {
                this.motionY = -0.02D;
            }
            updateClientLimbSwing();
        } else {
            super.moveEntityWithHeading(strafe, forward);
        }
    }

    private void updateClientLimbSwing() {
        this.prevLimbSwingAmount = this.limbSwingAmount;
        double dx = this.posX - this.prevPosX;
        double dz = this.posZ - this.prevPosZ;
        float dist = MathHelper.sqrt_double(dx * dx + dz * dz) * 4.0F;
        if (dist > 1.0F) dist = 1.0F;
        this.limbSwingAmount += (dist - this.limbSwingAmount) * 0.4F;
        this.limbSwing += this.limbSwingAmount;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (!this.worldObj.isRemote) {
            // Exact 26.4 Guardian thorns: 2 damage to direct melee attackers while spikes are extended (!isMoving).
            if (!isMoving() && !source.isMagicDamage()
                && !source.isExplosion()
                && !source.isProjectile()
                && source.getSourceOfDamage() instanceof EntityLivingBase attacker
                && attacker != this) {
                attacker.attackEntityFrom(DamageSource.causeThornsDamage(this), 2.0F);
            }
            if (this.wanderGoal != null) {
                this.wanderGoal.trigger();
            }
        }
        return super.attackEntityFrom(source, amount);
    }

    @SuppressWarnings("unchecked")
    private void applyElderMiningFatigue() {
        List<EntityPlayer> players = this.worldObj.getEntitiesWithinAABB(
            EntityPlayer.class,
            this.boundingBox.expand(ELDER_EFFECT_RADIUS, ELDER_EFFECT_RADIUS, ELDER_EFFECT_RADIUS));
        for (EntityPlayer player : players) {
            if (!player.isEntityAlive() || player.capabilities.isCreativeMode || player.capabilities.disableDamage) {
                continue;
            }
            if (getDistanceSqToEntity(player) > ELDER_EFFECT_RADIUS * ELDER_EFFECT_RADIUS) continue;
            PotionEffect existing = player.getActivePotionEffect(Potion.digSlowdown);
            if (existing == null || existing.getAmplifier() < ELDER_EFFECT_AMPLIFIER || existing.getDuration() < 1200) {
                player.addPotionEffect(
                    new PotionEffect(Potion.digSlowdown.id, ELDER_EFFECT_DURATION, ELDER_EFFECT_AMPLIFIER));
                if (NetworkHandler.INSTANCE != null && player instanceof EntityPlayerMP) {
                    NetworkHandler.INSTANCE.sendTo(new PacketElderGuardianEffect(true), (EntityPlayerMP) player);
                }
            }
        }
    }

    /**
     * 26.4 guardian loot table: 0-2 prismarine shards (+ up to looting), then one roll of cod (weight 2), prismarine
     * crystals (weight 2) or nothing (weight 1); an elder guardian has weight 3 for cod. Elder guardians additionally
     * always drop one wet sponge when killed by a player. A player kill also has a 2.5% chance (+1% per looting level)
     * of
     * one random fish.
     */
    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) {
        int extra = looting > 0 ? this.rand.nextInt(looting + 1) : 0;
        int shards = this.rand.nextInt(3) + extra;
        for (int i = 0; i < shards; i++) {
            entityDropItem(new ItemStack(ModItems.prismarineShard), 0.0F);
        }
        int cod = isElder() ? 3 : 2;
        int roll = this.rand.nextInt(cod + 3);
        if (roll < cod) {
            ItemStack fish = new ItemStack(
                isBurning() ? Items.cooked_fished : Items.fish,
                1 + extra,
                com.marrybye.oceansandcaves.common.entity.EntityAquaFish.TYPE_COD);
            entityDropItem(fish, 0.0F);
        } else if (roll < cod + 2) {
            for (int i = 0; i < 1 + extra; i++) {
                entityDropItem(new ItemStack(ModItems.prismarineCrystals), 0.0F);
            }
        }
        if (!hitByPlayer) return;
        if (isElder()) entityDropItem(new ItemStack(ModBlocks.sponge, 1, 1), 0.0F);
        if (this.rand.nextFloat() < 0.025F + looting * 0.01F) dropRandomFish();
    }

    /** 26.4 {@code gameplay/fishing/fish}: cod 60, salmon 25, tropical fish 2, pufferfish 13. */
    private void dropRandomFish() {
        int roll = this.rand.nextInt(100);
        int type = roll < 60 ? EntityAquaFish.TYPE_COD
            : roll < 85 ? EntityAquaFish.TYPE_SALMON
                : roll < 87 ? EntityAquaFish.TYPE_TROPICAL : EntityAquaFish.TYPE_PUFFERFISH;
        entityDropItem(EntityAquaFish.fishItem(type, isBurning()), 0.0F);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("Elder", isElder());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        float loadedHealth = this.getHealth();
        if (tag.getBoolean("Elder")) {
            setElder(true);
            // setElder raises max health to 80; keep the saved health instead of healing on every chunk reload.
            this.setHealth(loadedHealth);
        }
    }

    /**
     * Line-of-sight check matching 26.4 {@code ClipContext.Block.COLLIDER}: only solid opaque blocks block a guardian's
     * laser, never underwater kelp, seagrass, coral plants or bubble columns (which 1.7.10's default
     * {@code canEntityBeSeen} erroneously treats as opaque raycast obstacles).
     */
    public boolean hasGuardianLineOfSight(Entity target) {
        if (target == null) return false;
        return LineOfSightHelper
            .hasColliderSight(this.worldObj, this.posX, this.posY + this.getEyeHeight(), this.posZ, target);
    }

    /**
     * Full 3D target acquisition replacing 1.7.10's {@code EntityAINearestAttackableTarget} (which only searches ±4
     * blocks vertically and therefore misses players above/below in deep oceans and monuments). Prioritizes survival
     * players in line of sight, then squids.
     */
    private static final class EntityAIGuardianNearestTarget extends EntityAIBase {

        private final EntityGuardian guardian;
        private EntityLivingBase candidate;

        EntityAIGuardianNearestTarget(EntityGuardian guardian) {
            this.guardian = guardian;
            setMutexBits(1);
        }

        @Override
        @SuppressWarnings("unchecked")
        public boolean shouldExecute() {
            if (this.guardian.getAttackTarget() != null && this.guardian.getAttackTarget()
                .isEntityAlive()) {
                return false;
            }
            double range = this.guardian.isElder() ? 20.0D : 16.0D;
            double maxDistSq = range * range;

            EntityPlayer bestPlayer = null;
            double bestPlayerDistSq = maxDistSq;
            List<EntityPlayer> players = this.guardian.worldObj
                .getEntitiesWithinAABB(EntityPlayer.class, this.guardian.boundingBox.expand(range, range, range));
            for (EntityPlayer player : players) {
                if (!player.isEntityAlive() || player.capabilities.isCreativeMode
                    || player.capabilities.disableDamage) {
                    continue;
                }
                double dSq = this.guardian.getDistanceSqToEntity(player);
                if (dSq < bestPlayerDistSq && this.guardian.hasGuardianLineOfSight(player)) {
                    bestPlayer = player;
                    bestPlayerDistSq = dSq;
                }
            }
            if (bestPlayer != null) {
                this.candidate = bestPlayer;
                return true;
            }

            if (this.guardian.rand.nextInt(10) != 0) return false;
            EntitySquid bestSquid = null;
            double bestSquidDistSq = maxDistSq;
            List<EntitySquid> squids = this.guardian.worldObj
                .getEntitiesWithinAABB(EntitySquid.class, this.guardian.boundingBox.expand(range, range, range));
            for (EntitySquid squid : squids) {
                if (!squid.isEntityAlive()) continue;
                double dSq = this.guardian.getDistanceSqToEntity(squid);
                if (dSq > 9.0D && dSq < bestSquidDistSq && this.guardian.hasGuardianLineOfSight(squid)) {
                    bestSquid = squid;
                    bestSquidDistSq = dSq;
                }
            }
            if (bestSquid != null) {
                this.candidate = bestSquid;
                return true;
            }
            return false;
        }

        @Override
        public void startExecuting() {
            this.guardian.setAttackTarget(this.candidate);
        }
    }

    /** Exact 26.4 {@code Guardian.GuardianAttackGoal}: 80/60-tick laser charge + magic & mob damage. */
    private static final class EntityAIGuardianAttack extends EntityAIBase {

        private final EntityGuardian guardian;
        private int attackTime;

        EntityAIGuardianAttack(EntityGuardian guardian) {
            this.guardian = guardian;
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase target = this.guardian.getAttackTarget();
            return isValidTarget(target);
        }

        @Override
        public boolean continueExecuting() {
            EntityLivingBase target = this.guardian.getAttackTarget();
            if (!isValidTarget(target)) return false;
            double maxRange = this.guardian.isElder() ? 22.0D : 18.0D;
            return this.guardian.getDistanceSqToEntity(target) <= maxRange * maxRange;
        }

        private boolean isValidTarget(EntityLivingBase target) {
            if (target == null || !target.isEntityAlive()) return false;
            if (target instanceof EntityPlayer player
                && (player.capabilities.isCreativeMode || player.capabilities.disableDamage)) {
                return false;
            }
            return true;
        }

        @Override
        public void startExecuting() {
            this.attackTime = -10;
            this.guardian.clearSwimTarget();
            EntityLivingBase target = this.guardian.getAttackTarget();
            if (target != null) {
                this.guardian.getLookHelper()
                    .setLookPositionWithEntity(target, TARGET_TURN, TARGET_TURN);
            }
            this.guardian.isAirBorne = true;
        }

        @Override
        public void resetTask() {
            this.guardian.setActiveAttackTarget(0);
            this.guardian.setAttackTarget(null);
            if (this.guardian.wanderGoal != null) {
                this.guardian.wanderGoal.trigger();
            }
        }

        @Override
        public void updateTask() {
            EntityLivingBase target = this.guardian.getAttackTarget();
            if (target == null) return;

            this.guardian.clearSwimTarget();
            this.guardian.getLookHelper()
                .setLookPositionWithEntity(target, TARGET_TURN, TARGET_TURN);

            if (!this.guardian.hasGuardianLineOfSight(target)) {
                this.guardian.setAttackTarget(null);
                return;
            }

            this.attackTime++;
            int duration = this.guardian.getAttackDuration();
            if (this.attackTime == 0) {
                this.guardian.setActiveAttackTarget(target.getEntityId());
                this.guardian.playSound("oceansandcaves:entity.guardian.attack", 0.25F, 0.7F);
            } else if (this.attackTime > 0 && this.attackTime < duration && (this.attackTime % 15) == 0) {
                float progress = (float) this.attackTime / (float) duration;
                this.guardian
                    .playSound("oceansandcaves:entity.guardian.attack", progress * progress, 0.7F + 0.5F * progress);
            } else if (this.attackTime >= duration) {
                float magicDamage = 1.0F;
                if (this.guardian.worldObj.difficultySetting == EnumDifficulty.HARD) {
                    magicDamage += 2.0F;
                }
                if (this.guardian.isElder()) {
                    magicDamage += 2.0F;
                }
                float baseDamage = (float) this.guardian.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getAttributeValue();
                target.attackEntityFrom(DamageSource.causeMobDamage(this.guardian), baseDamage);
                target.hurtResistantTime = 0;
                target
                    .attackEntityFrom(DamageSource.causeIndirectMagicDamage(this.guardian, this.guardian), magicDamage);
                this.guardian.setAttackTarget(null);
            }
        }
    }

    /** 3D underwater wandering goal matching 26.4 {@code RandomStrollGoal} with water target selection. */
    private static final class EntityAIGuardianWander extends EntityAIBase {

        private final EntityGuardian guardian;
        private int cooldown = 10;
        private int swimTicks;
        private int stuckTicks;
        private boolean forceTrigger;

        EntityAIGuardianWander(EntityGuardian guardian) {
            this.guardian = guardian;
            setMutexBits(1);
        }

        void trigger() {
            this.forceTrigger = true;
        }

        @Override
        public boolean shouldExecute() {
            if (!this.guardian.isInWater()) return false;
            if (this.guardian.hasActiveAttackTarget()) return false;
            if (this.forceTrigger) {
                this.forceTrigger = false;
                return pickWaterPoint();
            }
            if (this.cooldown > 0) {
                this.cooldown--;
                return false;
            }
            int chance = this.guardian.isElder() ? 60 : 40;
            if (this.guardian.rand.nextInt(chance) != 0) return false;
            return pickWaterPoint();
        }

        @Override
        public boolean continueExecuting() {
            return this.guardian.isInWater() && !this.guardian.hasActiveAttackTarget()
                && this.guardian.hasSwimTarget
                && this.swimTicks > 0
                && this.stuckTicks < 16;
        }

        @Override
        public void startExecuting() {
            this.swimTicks = 120;
            this.stuckTicks = 0;
        }

        @Override
        public void updateTask() {
            this.swimTicks--;
            double dx = this.guardian.posX - this.guardian.prevPosX;
            double dy = this.guardian.posY - this.guardian.prevPosY;
            double dz = this.guardian.posZ - this.guardian.prevPosZ;
            if (this.guardian.isCollidedHorizontally || (dx * dx + dy * dy + dz * dz) < 0.0004D) {
                this.stuckTicks++;
            } else if (this.stuckTicks > 0) {
                this.stuckTicks--;
            }
        }

        @Override
        public void resetTask() {
            this.guardian.clearSwimTarget();
            this.cooldown = 20 + this.guardian.rand.nextInt(35);
            this.swimTicks = 0;
            this.stuckTicks = 0;
        }

        private boolean pickWaterPoint() {
            int maxWaterY = OceanBlockPlacer.seaLevel(this.guardian.worldObj) - 2;
            int gx = MathHelper.floor_double(this.guardian.posX);
            int gy = MathHelper.floor_double(this.guardian.posY);
            int gz = MathHelper.floor_double(this.guardian.posZ);
            for (int attempt = 0; attempt < 14; attempt++) {
                int tx = gx + this.guardian.rand.nextInt(21) - 10;
                int ty = gy + this.guardian.rand.nextInt(9) - 4;
                int tz = gz + this.guardian.rand.nextInt(21) - 10;
                if (ty < 8 || ty > maxWaterY) continue;
                if (!this.guardian.worldObj.blockExists(tx, ty, tz)) continue;
                if (this.guardian.worldObj.getBlock(tx, ty, tz)
                    .getMaterial() != Material.water
                    || this.guardian.worldObj.getBlock(tx, ty + 1, tz)
                        .getMaterial() != Material.water) {
                    continue;
                }
                double targetX = tx + 0.5D;
                double targetY = ty + 0.5D;
                double targetZ = tz + 0.5D;
                if (!isClearWaterPath(targetX, targetY, targetZ)) {
                    continue;
                }
                this.guardian.setSwimTarget(targetX, targetY, targetZ, 1.0D);
                return true;
            }
            return false;
        }

        private boolean isClearWaterPath(double targetX, double targetY, double targetZ) {
            double x0 = this.guardian.posX;
            double y0 = this.guardian.posY + this.guardian.height * 0.5D;
            double z0 = this.guardian.posZ;
            double dx = targetX - x0;
            double dy = targetY - y0;
            double dz = targetZ - z0;
            int steps = Math.max(2, (int) Math.ceil(Math.sqrt(dx * dx + dy * dy + dz * dz)));
            for (int i = 1; i <= steps; i++) {
                double t = (double) i / (double) steps;
                int bx = MathHelper.floor_double(x0 + dx * t);
                int by = MathHelper.floor_double(y0 + dy * t);
                int bz = MathHelper.floor_double(z0 + dz * t);
                if (!this.guardian.worldObj.blockExists(bx, by, bz) || this.guardian.worldObj.getBlock(bx, by, bz)
                    .getMaterial() != Material.water) {
                    return false;
                }
            }
            double halfW = this.guardian.width * 0.5D;
            net.minecraft.util.AxisAlignedBB destBox = net.minecraft.util.AxisAlignedBB.getBoundingBox(
                targetX - halfW,
                targetY - 0.5D,
                targetZ - halfW,
                targetX + halfW,
                targetY - 0.5D + this.guardian.height,
                targetZ + halfW);
            return this.guardian.worldObj.getCollidingBoundingBoxes(this.guardian, destBox)
                .isEmpty();
        }
    }

    @Override
    public net.minecraft.item.ItemStack getPickedResult(net.minecraft.util.MovingObjectPosition target) {
        return com.marrybye.oceansandcaves.common.item.ItemSpawnEgg.of(this);
    }
}
