package com.marrybye.aquaacrobatics.common.entity;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

import com.marrybye.aquaacrobatics.common.entity.ai.EntityAIDrownedTridentAttack;
import com.marrybye.aquaacrobatics.common.item.ModItems;
import com.marrybye.aquaacrobatics.common.world.AquaBiomes;
import com.marrybye.aquaacrobatics.config.ConfigHandler;

/**
 * Direct port of Minecraft 26.4 {@code Drowned}: walks along the seafloor when idle (never floats to the surface),
 * swims smoothly in 3D when chasing underwater targets, throws tridents with the 1-hand overhead animation only when
 * carrying a trident, seeks water and burns in sunlight during the day, and spawns with authentic 26.4 equipment rates.
 */
public class EntityDrowned extends EntityMob {

    private static final int DATA_CHARGING_TRIDENT = 20;
    private static final int DATA_SWIMMING = 21;
    private static final int DATA_AGGRESSIVE = 22;

    private boolean searchingForLand;
    private float swimAmount;
    private float swimAmountO;

    public EntityDrowned(World world) {
        super(world);
        this.stepHeight = 1.0F;
        setSize(0.6F, 1.95F);
        getNavigator().setAvoidsWater(false);
        getNavigator().setCanSwim(false);

        this.tasks.addTask(1, new EntityAIDrownedGoToWater(this, 1.0D));
        this.tasks.addTask(2, new EntityAIDrownedTridentAttack(this, 1.0D, 40, 10.0F));
        this.tasks.addTask(3, new EntityAIDrownedMeleeAttack(this, 1.0D));
        this.tasks.addTask(7, new EntityAIDrownedWander(this, 1.0D));
        this.tasks.addTask(8, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        this.tasks.addTask(9, new EntityAILookIdle(this));

        this.targetTasks.addTask(1, new EntityAIHurtByTarget(this, true));
        this.targetTasks.addTask(2, new EntityAIDrownedNearestTarget(this));
        this.targetTasks.addTask(3, new EntityAINearestAttackableTarget(this, EntityVillager.class, 20, false));
    }

    @Override
    public String getCommandSenderName() {
        if (hasCustomNameTag()) {
            return getCustomNameTag();
        }
        return StatCollector.translateToLocal("entity.aquaacrobatics.drowned.name");
    }

    public float getSwimAmount(float partialTicks) {
        return this.swimAmountO + (this.swimAmount - this.swimAmountO) * partialTicks;
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(DATA_CHARGING_TRIDENT, (byte) 0);
        this.dataWatcher.addObject(DATA_SWIMMING, (byte) 0);
        this.dataWatcher.addObject(DATA_AGGRESSIVE, (byte) 0);
    }

    public boolean isChargingTrident() {
        return this.dataWatcher.getWatchableObjectByte(DATA_CHARGING_TRIDENT) != 0;
    }

    public void setChargingTrident(boolean charging) {
        this.dataWatcher.updateObject(DATA_CHARGING_TRIDENT, (byte) (charging ? 1 : 0));
    }

    public boolean isSwimmingPose() {
        return this.dataWatcher.getWatchableObjectByte(DATA_SWIMMING) != 0;
    }

    public void setSwimmingPose(boolean swimming) {
        this.dataWatcher.updateObject(DATA_SWIMMING, (byte) (swimming ? 1 : 0));
    }

    public boolean isAggressive() {
        return this.dataWatcher.getWatchableObjectByte(DATA_AGGRESSIVE) != 0;
    }

    public void setAggressive(boolean aggressive) {
        this.dataWatcher.updateObject(DATA_AGGRESSIVE, (byte) (aggressive ? 1 : 0));
    }

    public boolean hasTrident() {
        ItemStack held = getHeldItem();
        return held != null && held.getItem() == ModItems.trident;
    }

    /** Exact 26.4 {@code Drowned.okTarget}: attacks at night, or anytime the target is in water. */
    public boolean okTarget(EntityLivingBase target) {
        if (target == null || !target.isEntityAlive()) return false;
        if (target instanceof EntityPlayer player
            && (player.capabilities.isCreativeMode || player.capabilities.disableDamage)) {
            return false;
        }
        return !this.worldObj.isDaytime() || target.isInWater();
    }

    public boolean wantsToSwim() {
        if (this.searchingForLand) return true;
        EntityLivingBase target = getAttackTarget();
        return target != null && target.isInWater();
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        data = super.onSpawnWithEgg(data);
        // Exact 26.4 Drowned.populateDefaultEquipmentSlots: 10% weapon (10/16 trident = 6.25%, 6/16 fishing rod =
        // 3.75%), plus 3% nautilus shell if unarmed (guaranteed drop).
        if (this.rand.nextFloat() > 0.9F) {
            int roll = this.rand.nextInt(16);
            if (roll < 10) {
                setCurrentItemOrArmor(0, new ItemStack(ModItems.trident));
                this.equipmentDropChances[0] = 0.085F;
            } else {
                setCurrentItemOrArmor(0, new ItemStack(Items.fishing_rod));
                this.equipmentDropChances[0] = 0.085F;
            }
        } else if (this.rand.nextFloat() < 0.03F) {
            setCurrentItemOrArmor(0, new ItemStack(ModItems.nautilusShell));
            this.equipmentDropChances[0] = 2.0F; // guaranteed drop
        }
        return data;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(20.0D);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(35.0D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.23D);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(3.0D);
    }

    @Override
    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.UNDEAD;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByWater() {
        return !isSwimmingPose();
    }

    @Override
    protected String getLivingSound() {
        return isInWater() ? "aquaacrobatics:entity.drowned.ambient_water" : "aquaacrobatics:entity.drowned.ambient";
    }

    @Override
    protected String getHurtSound() {
        return isInWater() ? "aquaacrobatics:entity.drowned.hurt_water" : "aquaacrobatics:entity.drowned.hurt";
    }

    @Override
    protected String getDeathSound() {
        return isInWater() ? "aquaacrobatics:entity.drowned.death_water" : "aquaacrobatics:entity.drowned.death";
    }

    @Override
    protected void func_145780_a(int x, int y, int z, Block block) {
        playSound("aquaacrobatics:entity.drowned.step", 0.15F, 1.0F);
    }

    @Override
    protected String getSwimSound() {
        return "aquaacrobatics:entity.drowned.swim";
    }

    @Override
    public void onEntityUpdate() {
        super.onEntityUpdate();
        if (isInWater()) setAir(300);
        this.swimAmountO = this.swimAmount;
        if (isSwimmingPose()) {
            this.swimAmount = Math.min(1.0F, this.swimAmount + 0.09F);
        } else {
            this.swimAmount = Math.max(0.0F, this.swimAmount - 0.09F);
        }
    }

    @Override
    public void onLivingUpdate() {
        // Burn in direct daylight when on dry land (exact 26.4 Zombie/Drowned behavior).
        if (!this.worldObj.isRemote && this.worldObj.isDaytime() && !isInWater() && !this.worldObj.isRaining()) {
            float brightness = getBrightness(1.0F);
            if (brightness > 0.5F && this.rand.nextFloat() * 30.0F < (brightness - 0.4F) * 2.0F
                && this.worldObj.canBlockSeeTheSky(
                    MathHelper.floor_double(this.posX),
                    MathHelper.floor_double(this.posY),
                    MathHelper.floor_double(this.posZ))) {
                if (getEquipmentInSlot(4) == null) {
                    setFire(8);
                }
            }
        }

        if (!this.worldObj.isRemote) {
            boolean inWater = isInWater();
            EntityLivingBase target = getAttackTarget();
            setAggressive(target != null && target.isEntityAlive());
            // Exact 26.4 Drowned.updateSwimming(): only enter swimming pose when submerged and pursuing/swimming up,
            // never flickering half-way while walking along an uneven ocean floor.
            boolean shouldSwim = isInsideOfMaterial(Material.water) && wantsToSwim();
            setSwimmingPose(shouldSwim);

            // Exact 26.4 DrownedMoveControl: steady underwater swimming (~0.14 b/tick terminal speed, never
            // teleporting), matching Drowned.travelInWater (0.9 drag).
            if (shouldSwim && target != null && target.isEntityAlive()) {
                double dx = target.posX - this.posX;
                double dy = (target.posY + target.height * 0.5D) - (this.posY + this.height * 0.5D);
                double dz = target.posZ - this.posZ;
                double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (dist > 0.5D) {
                    float yaw = (float) (Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F;
                    this.rotationYaw = limitAngle(this.rotationYaw, yaw, 90.0F);
                    this.renderYawOffset = this.rotationYaw;
                    double horiz = Math.sqrt(dx * dx + dz * dz);
                    float targetPitch = (float) -(Math.atan2(dy, horiz) * 180.0D / Math.PI);
                    this.rotationPitch = limitAngle(
                        this.rotationPitch,
                        MathHelper.clamp_float(targetPitch, -45.0F, 45.0F),
                        10.0F);

                    boolean holdDistance = hasTrident() && dist < 7.0D && hasWaterLineOfSight(target);
                    if (!holdDistance) {
                        double horizAccel = 0.014D;
                        double vertAccel = 0.020D;
                        this.motionX += (dx / dist) * horizAccel;
                        this.motionY += (dy / dist) * vertAccel;
                        this.motionZ += (dz / dist) * horizAccel;
                    } else {
                        this.motionY += MathHelper.clamp_double(dy * 0.012D, -0.025D, 0.025D);
                    }
                    // Clamp peak underwater speed to authentic 26.4 Drowned swimming speed (~0.18 b/tick).
                    double spdSq = this.motionX * this.motionX + this.motionY * this.motionY
                        + this.motionZ * this.motionZ;
                    if (spdSq > 0.18D * 0.18D) {
                        double scale = 0.18D / Math.sqrt(spdSq);
                        this.motionX *= scale;
                        this.motionY *= scale;
                        this.motionZ *= scale;
                    }
                }
            }
        }

        super.onLivingUpdate();
    }

    private static float limitAngle(float current, float target, float maxDelta) {
        float delta = MathHelper.wrapAngleTo180_float(target - current);
        if (delta > maxDelta) delta = maxDelta;
        if (delta < -maxDelta) delta = -maxDelta;
        return current + delta;
    }

    /**
     * Exact 26.4 {@code Drowned.travelInWater}: when chasing underwater, glides in 3D with 0.9 drag; when idle in
     * water, walks naturally along the ocean floor without floating to the surface.
     */
    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (this.worldObj.isRemote && isInWater()) {
            this.prevLimbSwingAmount = this.limbSwingAmount;
            double dx = this.posX - this.prevPosX;
            double dz = this.posZ - this.prevPosZ;
            float dist = MathHelper.sqrt_double(dx * dx + dz * dz) * 4.0F;
            if (dist > 1.0F) dist = 1.0F;
            this.limbSwingAmount += (dist - this.limbSwingAmount) * 0.4F;
            this.limbSwing += this.limbSwingAmount;
            return;
        }
        if (isInWater()) {
            if (wantsToSwim()) {
                moveFlying(strafe, forward, 0.02F);
                moveEntity(this.motionX, this.motionY, this.motionZ);
                this.motionX *= 0.9D;
                this.motionY *= 0.9D;
                this.motionZ *= 0.9D;
            } else {
                // Idle seafloor walk: gentle downward sink (-0.02), never bobbing up to the surface!
                moveFlying(strafe, forward, 0.025F);
                moveEntity(this.motionX, this.motionY, this.motionZ);
                this.motionX *= 0.8D;
                this.motionY *= 0.8D;
                this.motionZ *= 0.8D;
                this.motionY -= 0.02D;
                if (this.isCollidedHorizontally
                    && isOffsetPositionInLiquid(this.motionX, this.motionY + 0.6D, this.motionZ)) {
                    this.motionY = 0.25D;
                }
            }
            // Update limb swing smoothly underwater.
            this.prevLimbSwingAmount = this.limbSwingAmount;
            double dx = this.posX - this.prevPosX;
            double dz = this.posZ - this.prevPosZ;
            float dist = MathHelper.sqrt_double(dx * dx + dz * dz) * 4.0F;
            if (dist > 1.0F) dist = 1.0F;
            this.limbSwingAmount += (dist - this.limbSwingAmount) * 0.4F;
            this.limbSwing += this.limbSwingAmount;
        } else {
            super.moveEntityWithHeading(strafe, forward);
        }
    }

    @Override
    public boolean getCanSpawnHere() {
        if (ConfigHandler.oceanConfig != null && !ConfigHandler.oceanConfig.spawnDrowned) return false;
        if (this.worldObj.difficultySetting == EnumDifficulty.PEACEFUL) return false;
        int x = MathHelper.floor_double(this.posX);
        int y = MathHelper.floor_double(this.posY);
        int z = MathHelper.floor_double(this.posZ);
        if (this.worldObj.getBlock(x, y, z)
            .getMaterial() != Material.water) return false;
        if (this.worldObj.getBlock(x, y - 1, z)
            .getMaterial() != Material.water) return false;
        BiomeGenBase biome = this.worldObj.getBiomeGenForCoords(x, z);
        boolean isRiver = AquaBiomes.isRiver(biome);
        boolean isOcean = AquaBiomes.isOcean(biome);
        if (!isOcean && !isRiver) return false;
        if (isOcean && !isRiver && y >= 58) return false;
        if (this.worldObj.getBlockLightValue(x, y, z) > 7) return false;
        if (this.worldObj.getEntitiesWithinAABB(EntityDrowned.class, this.boundingBox.expand(20.0D, 20.0D, 20.0D))
            .size() >= 3) {
            return false;
        }
        return this.worldObj.checkNoEntityCollision(this.boundingBox);
    }

    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) {
        int flesh = this.rand.nextInt(3) + looting;
        for (int i = 0; i < flesh; i++) dropItem(Items.rotten_flesh, 1);
        if (this.rand.nextFloat() < 0.05F + looting * 0.01F) {
            dropItem(Items.gold_ingot, 1);
        }
        ItemStack held = getHeldItem();
        boolean holdingShell = held != null && held.getItem() == ModItems.nautilusShell;
        if (!hasTrident() && !holdingShell && this.rand.nextFloat() < 0.03F + looting * 0.01F) {
            entityDropItem(new ItemStack(ModItems.nautilusShell), 0.0F);
        }
    }

    @Override
    protected boolean canDespawn() {
        return true;
    }

    /** Line-of-sight check that ignores underwater plants (kelp, seagrass, coral) and bubble columns. */
    public boolean hasWaterLineOfSight(EntityLivingBase target) {
        if (target == null) return false;
        double x0 = this.posX;
        double y0 = this.posY + getEyeHeight();
        double z0 = this.posZ;
        double dx = target.posX - x0;
        double dy = (target.posY + target.height * 0.5D) - y0;
        double dz = target.posZ - z0;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        int steps = Math.max(1, (int) Math.ceil(dist * 2.0D));
        for (int i = 1; i < steps; i++) {
            double t = (double) i / (double) steps;
            int bx = MathHelper.floor_double(x0 + dx * t);
            int by = MathHelper.floor_double(y0 + dy * t);
            int bz = MathHelper.floor_double(z0 + dz * t);
            if (this.worldObj.getBlock(bx, by, bz)
                .isOpaqueCube()) {
                return false;
            }
        }
        return true;
    }

    /** Full 3D underwater player targeting (1.7.10 EntityAINearestAttackableTarget only scans ±4 blocks in Y). */
    private static final class EntityAIDrownedNearestTarget extends EntityAIBase {

        private final EntityDrowned drowned;
        private EntityPlayer candidate;

        EntityAIDrownedNearestTarget(EntityDrowned drowned) {
            this.drowned = drowned;
            setMutexBits(1);
        }

        @Override
        @SuppressWarnings("unchecked")
        public boolean shouldExecute() {
            if (this.drowned.getAttackTarget() != null && this.drowned.getAttackTarget()
                .isEntityAlive()) {
                return false;
            }
            if (this.drowned.rand.nextInt(10) != 0) return false;
            double range = 24.0D;
            double bestDistSq = range * range;
            EntityPlayer best = null;
            List<EntityPlayer> players = this.drowned.worldObj.playerEntities;
            for (int i = 0; i < players.size(); i++) {
                EntityPlayer player = players.get(i);
                if (Math.abs(player.posY - this.drowned.posY) > 16.0D) continue;
                double dSq = this.drowned.getDistanceSqToEntity(player);
                if (dSq >= bestDistSq) continue;
                if (!this.drowned.okTarget(player)) continue;
                if (this.drowned.hasWaterLineOfSight(player)) {
                    best = player;
                    bestDistSq = dSq;
                }
            }
            if (best != null) {
                this.candidate = best;
                return true;
            }
            return false;
        }

        @Override
        public void startExecuting() {
            this.drowned.setAttackTarget(this.candidate);
        }
    }

    /** Exact 26.4 {@code DrownedAttackGoal}: melee pursuit (respects {@code okTarget} and yields to trident range). */
    private static final class EntityAIDrownedMeleeAttack extends EntityAIBase {

        private final EntityDrowned drowned;
        private final double speed;
        private int attackCooldown;
        private int pathCooldown;

        EntityAIDrownedMeleeAttack(EntityDrowned drowned, double speed) {
            this.drowned = drowned;
            this.speed = speed;
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase target = this.drowned.getAttackTarget();
            if (!this.drowned.okTarget(target)) return false;
            // Yield to trident ranged attack when holding a trident at range > 3 blocks.
            if (this.drowned.hasTrident() && this.drowned.getDistanceSqToEntity(target) > 9.0D
                && this.drowned.canEntityBeSeen(target)) {
                return false;
            }
            return true;
        }

        @Override
        public boolean continueExecuting() {
            return shouldExecute();
        }

        @Override
        public void updateTask() {
            EntityLivingBase target = this.drowned.getAttackTarget();
            if (target == null) return;
            this.drowned.getLookHelper()
                .setLookPositionWithEntity(target, 30.0F, 30.0F);

            if (!this.drowned.isInWater() && --this.pathCooldown <= 0) {
                this.pathCooldown = 10;
                this.drowned.getNavigator()
                    .tryMoveToEntityLiving(target, this.speed);
            }

            if (this.attackCooldown > 0) this.attackCooldown--;
            double reach = this.drowned.width * 2.0F * this.drowned.width * 2.0F + target.width;
            if (this.drowned.getDistanceSqToEntity(target) <= reach && this.attackCooldown <= 0) {
                this.attackCooldown = 20;
                this.drowned.swingItem();
                this.drowned.attackEntityAsMob(target);
            }
        }
    }

    /** Exact 26.4 {@code DrownedGoToWaterGoal}: seeks nearby water during daytime when stranded on land. */
    private static final class EntityAIDrownedGoToWater extends EntityAIBase {

        private final EntityDrowned drowned;
        private final double speed;
        private double waterX, waterY, waterZ;

        EntityAIDrownedGoToWater(EntityDrowned drowned, double speed) {
            this.drowned = drowned;
            this.speed = speed;
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (!this.drowned.worldObj.isDaytime()) return false;
            if (this.drowned.isInWater()) return false;
            int bx = MathHelper.floor_double(this.drowned.posX);
            int by = MathHelper.floor_double(this.drowned.posY);
            int bz = MathHelper.floor_double(this.drowned.posZ);
            for (int i = 0; i < 10; i++) {
                int tx = bx + this.drowned.rand.nextInt(20) - 10;
                int ty = by + this.drowned.rand.nextInt(6) - 3;
                int tz = bz + this.drowned.rand.nextInt(20) - 10;
                if (this.drowned.worldObj.getBlock(tx, ty, tz)
                    .getMaterial() == Material.water) {
                    this.waterX = tx + 0.5D;
                    this.waterY = ty;
                    this.waterZ = tz + 0.5D;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean continueExecuting() {
            return !this.drowned.isInWater() && !this.drowned.getNavigator()
                .noPath();
        }

        @Override
        public void startExecuting() {
            this.drowned.getNavigator()
                .tryMoveToXYZ(this.waterX, this.waterY, this.waterZ, this.speed);
        }
    }

    /**
     * Seafloor wander that avoids running 1.7.10's expensive 35-block 2D A* {@code PathFinder} across open ocean water.
     * On land, delegates to vanilla {@link EntityAIWander}; underwater, strolls smoothly along a random heading.
     */
    private static final class EntityAIDrownedWander extends EntityAIWander {

        private final EntityDrowned drowned;
        private double dirX;
        private double dirZ;
        private int swimTicks;

        EntityAIDrownedWander(EntityDrowned drowned, double speed) {
            super(drowned, speed);
            this.drowned = drowned;
        }

        @Override
        public boolean shouldExecute() {
            if (!this.drowned.isInWater()) {
                return super.shouldExecute();
            }
            if (this.drowned.getAttackTarget() != null) return false;
            if (this.drowned.rand.nextInt(60) != 0) return false;
            double angle = this.drowned.rand.nextDouble() * Math.PI * 2.0D;
            this.dirX = Math.cos(angle);
            this.dirZ = Math.sin(angle);
            this.swimTicks = 40 + this.drowned.rand.nextInt(40);
            return true;
        }

        @Override
        public boolean continueExecuting() {
            if (!this.drowned.isInWater()) {
                return super.continueExecuting();
            }
            return this.swimTicks > 0 && this.drowned.getAttackTarget() == null;
        }

        @Override
        public void startExecuting() {
            if (!this.drowned.isInWater()) {
                super.startExecuting();
            } else {
                this.drowned.getNavigator()
                    .clearPathEntity();
            }
        }

        @Override
        public void updateTask() {
            if (!this.drowned.isInWater()) {
                super.updateTask();
                return;
            }
            this.swimTicks--;
            if (this.drowned.isCollidedHorizontally) {
                this.dirX = -this.dirX;
                this.dirZ = -this.dirZ;
            }
            this.drowned.motionX += this.dirX * 0.012D;
            this.drowned.motionZ += this.dirZ * 0.012D;
            float yaw = (float) (Math.atan2(this.dirZ, this.dirX) * 180.0D / Math.PI) - 90.0F;
            this.drowned.rotationYaw = limitAngle(this.drowned.rotationYaw, yaw, 15.0F);
            this.drowned.renderYawOffset = this.drowned.rotationYaw;
        }
    }
}
