package com.marrybye.aquaacrobatics.common.entity;

import java.util.List;
import java.util.UUID;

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
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

import com.marrybye.aquaacrobatics.common.entity.ai.EntityAIDrownedTridentAttack;
import com.marrybye.aquaacrobatics.common.item.ModItems;
import com.marrybye.aquaacrobatics.common.util.LineOfSightHelper;
import com.marrybye.aquaacrobatics.common.world.AquaBiomes;
import com.marrybye.aquaacrobatics.common.world.OceanBlockPlacer;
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
    private static final int DATA_BABY = 23;
    private static final UUID BABY_SPEED_BOOST_ID = UUID.fromString("B9766B59-9566-4402-BC1F-2EE2A276D836");
    private static final AttributeModifier BABY_SPEED_BOOST = new AttributeModifier(
        BABY_SPEED_BOOST_ID,
        "Baby drowned speed boost",
        0.5D,
        1);

    private boolean searchingForLand;
    private boolean beachSeeking;
    private boolean hasSeekTarget;
    private double seekX;
    private double seekY;
    private double seekZ;
    private float swimAmount;
    private float swimAmountO;

    public EntityDrowned(World world) {
        super(world);
        this.stepHeight = 1.0F;
        setSize(0.6F, 1.95F);
        getNavigator().setAvoidsWater(false);
        // Allow the land navigator to path through shallow water to the shore (DrownedGoToBeach/SwimUp); open-ocean
        // travel still uses the cheap custom swim steering below instead of 3D pathfinding.
        getNavigator().setCanSwim(true);

        this.tasks.addTask(1, new EntityAIDrownedGoToWater(this, 1.0D));
        this.tasks.addTask(2, new EntityAIDrownedTridentAttack(this, 1.0D, 40, 10.0F));
        this.tasks.addTask(3, new EntityAIDrownedMeleeAttack(this, 1.0D));
        this.tasks.addTask(5, new EntityAIDrownedGoToBeach(this, 1.0D));
        this.tasks.addTask(6, new EntityAIDrownedSwimUp(this, 1.0D));
        this.tasks.addTask(7, new EntityAIDrownedWander(this, 1.0D));
        this.tasks.addTask(8, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        this.tasks.addTask(9, new EntityAILookIdle(this));

        this.targetTasks.addTask(1, new EntityAIHurtByTarget(this, true));
        this.targetTasks.addTask(2, new EntityAIDrownedNearestTarget(this));
        this.targetTasks.addTask(3, new EntityAIDrownedNearestVillager(this));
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
        this.dataWatcher.addObject(DATA_BABY, (byte) 0);
    }

    public boolean isChild() {
        return this.dataWatcher.getWatchableObjectByte(DATA_BABY) != 0;
    }

    public void setChild(boolean baby) {
        this.dataWatcher.updateObject(DATA_BABY, (byte) (baby ? 1 : 0));
        if (this.worldObj != null && !this.worldObj.isRemote) {
            net.minecraft.entity.ai.attributes.IAttributeInstance speed = this
                .getEntityAttribute(SharedMonsterAttributes.movementSpeed);
            speed.removeModifier(BABY_SPEED_BOOST);
            if (baby) {
                speed.applyModifier(BABY_SPEED_BOOST);
            }
        }
        this.setSize(baby ? 0.49F : 0.6F, baby ? 0.98F : 1.95F);
    }

    @Override
    public float getEyeHeight() {
        return this.isChild() ? 0.775F : super.getEyeHeight();
    }

    public boolean isSearchingForLand() {
        return this.searchingForLand;
    }

    public void setSearchingForLand(boolean searchingForLand) {
        this.searchingForLand = searchingForLand;
    }

    public boolean isBeachSeeking() {
        return this.beachSeeking;
    }

    public void setBeachSeeking(boolean beachSeeking) {
        this.beachSeeking = beachSeeking;
    }

    public boolean hasSeekTarget() {
        return this.hasSeekTarget;
    }

    public void setSeekTarget(double x, double y, double z) {
        this.seekX = x;
        this.seekY = y;
        this.seekZ = z;
        this.hasSeekTarget = true;
    }

    public void clearSeekTarget() {
        this.hasSeekTarget = false;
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
        if (this.searchingForLand || this.beachSeeking) return true;
        EntityLivingBase target = getAttackTarget();
        return target != null && target.isInWater();
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        data = super.onSpawnWithEgg(data);
        if (this.rand.nextFloat() < 0.05F) {
            this.setChild(true);
        }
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
        if (this.worldObj != null && this.worldObj.isRemote) {
            float targetWidth = this.isChild() ? 0.49F : 0.6F;
            float targetHeight = this.isChild() ? 0.98F : 1.95F;
            if (this.width != targetWidth || this.height != targetHeight) {
                this.setSize(targetWidth, targetHeight);
            }
        }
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
            if (shouldSwim) {
                boolean hasDestination = false;
                double destX = 0.0D;
                double destY = 0.0D;
                double destZ = 0.0D;
                if (target != null && target.isEntityAlive()) {
                    destX = target.posX;
                    destY = target.posY + target.height * 0.5D;
                    destZ = target.posZ;
                    hasDestination = true;
                } else if (this.hasSeekTarget) {
                    destX = this.seekX;
                    destY = this.seekY;
                    destZ = this.seekZ;
                    hasDestination = true;
                }
                if (hasDestination) {
                    double dx = destX - this.posX;
                    double dy = destY - (this.posY + this.height * 0.5D);
                    double dz = destZ - this.posZ;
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

                        boolean holdDistance = target != null && hasTrident()
                            && dist < 7.0D
                            && hasWaterLineOfSight(target);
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
                    } else if (this.beachSeeking) {
                        // Reached the shore waypoint from underwater; the goal switches to land navigation.
                    }
                } else if (this.beachSeeking && this.posY < OceanBlockPlacer.seaLevel(this.worldObj) - 0.5D) {
                    // Navigation path target is above the current depth: swim gently upward while the navigator
                    // steers horizontally.
                    this.motionY += 0.006D;
                }
            }
        }

        super.onLivingUpdate();
    }

    /**
     * 1.7.10 mobs do not have the player's water ledge hop. When a Drowned bumps into a shore block with two blocks of
     * free space above it, push up and forward so it can climb onto the beach and follow targets onto land.
     */
    private void tryClimbOutOfWater() {
        float yawRad = this.rotationYaw * (float) Math.PI / 180.0F;
        double forwardX = -MathHelper.sin(yawRad);
        double forwardZ = MathHelper.cos(yawRad);
        int frontX = MathHelper.floor_double(this.posX + forwardX * 0.6D);
        int frontZ = MathHelper.floor_double(this.posZ + forwardZ * 0.6D);
        int feetY = MathHelper.floor_double(this.boundingBox.minY + 0.1D);
        Block ledge = this.worldObj.getBlock(frontX, feetY, frontZ);
        Block above1 = this.worldObj.getBlock(frontX, feetY + 1, frontZ);
        Block above2 = this.worldObj.getBlock(frontX, feetY + 2, frontZ);
        if (ledge.getCollisionBoundingBoxFromPool(this.worldObj, frontX, feetY, frontZ) == null) return;
        if (above1.getCollisionBoundingBoxFromPool(this.worldObj, frontX, feetY + 1, frontZ) != null) return;
        if (above2.getCollisionBoundingBoxFromPool(this.worldObj, frontX, feetY + 2, frontZ) != null) return;
        this.motionY = Math.max(this.motionY, 0.35D);
        this.motionX += forwardX * 0.08D;
        this.motionZ += forwardZ * 0.08D;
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
            }
            if (this.isCollidedHorizontally) {
                this.tryClimbOutOfWater();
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
        if (!ConfigHandler.OceanConfig.spawnDrowned) return false;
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
        if (OceanSpawnHandler.getSpawnLight(this.worldObj, x, y, z) > 7) return false;
        if (this.worldObj.getEntitiesWithinAABB(EntityDrowned.class, this.boundingBox.expand(20.0D, 20.0D, 20.0D))
            .size() >= 3) {
            return false;
        }
        return this.worldObj.checkNoEntityCollision(this.boundingBox);
    }

    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) {
        int flesh = this.rand.nextInt(3) + (looting > 0 ? this.rand.nextInt(looting + 1) : 0);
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

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("IsBaby", this.isChild());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        if (tag.getBoolean("IsBaby")) {
            this.setChild(true);
        }
    }

    /**
     * Collider line-of-sight check: ray traces against real collision shapes so solid blocks (glass, fences, slabs)
     * block while water, kelp, seagrass, coral plants and bubble columns do not.
     */
    public boolean hasWaterLineOfSight(EntityLivingBase target) {
        if (target == null) return false;
        return LineOfSightHelper
            .hasColliderSight(this.worldObj, this.posX, this.posY + this.getEyeHeight(), this.posZ, target);
    }

    /** 26.4 {@code DrownedGoToBeachGoal}: at night, navigate from shallow water onto the nearest shore block. */
    private static final class EntityAIDrownedGoToBeach extends EntityAIBase {

        private final EntityDrowned drowned;
        private final double speed;
        private int targetX;
        private int targetY;
        private int targetZ;
        private int repathCooldown;
        private int tryTicks;

        EntityAIDrownedGoToBeach(EntityDrowned drowned, double speed) {
            this.drowned = drowned;
            this.speed = speed;
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (this.drowned.worldObj.isDaytime()) return false;
            if (!this.drowned.isInWater()) return false;
            int seaLevel = OceanBlockPlacer.seaLevel(this.drowned.worldObj);
            if (this.drowned.posY < seaLevel - 3.0D) return false;
            return this.findBeach();
        }

        private boolean findBeach() {
            int x = MathHelper.floor_double(this.drowned.posX);
            int y = MathHelper.floor_double(this.drowned.posY);
            int z = MathHelper.floor_double(this.drowned.posZ);
            World world = this.drowned.worldObj;
            for (int attempt = 0; attempt < 48; attempt++) {
                int tx = x + this.drowned.rand.nextInt(17) - 8;
                int tz = z + this.drowned.rand.nextInt(17) - 8;
                if (tx == x && tz == z) continue;
                int ty = y + this.drowned.rand.nextInt(5) - 2;
                if (ty < 1 || ty > 254) continue;
                if (!world.blockExists(tx, ty, tz)) continue;
                Block ground = world.getBlock(tx, ty, tz);
                if (ground.getMaterial()
                    .isLiquid()
                    || ground.getMaterial()
                        .isReplaceable())
                    continue;
                if (ground.getCollisionBoundingBoxFromPool(world, tx, ty, tz) == null) continue;
                if (!world.isAirBlock(tx, ty + 1, tz) || !world.isAirBlock(tx, ty + 2, tz)) continue;
                // The block must sit on the waterline so the drowned can swim up to it.
                if (world.getBlock(tx, ty - 1, tz)
                    .getMaterial() != Material.water
                    && world.getBlock(tx + 1, ty, tz)
                        .getMaterial() != Material.water
                    && world.getBlock(tx - 1, ty, tz)
                        .getMaterial() != Material.water
                    && world.getBlock(tx, ty, tz + 1)
                        .getMaterial() != Material.water
                    && world.getBlock(tx, ty, tz - 1)
                        .getMaterial() != Material.water) {
                    continue;
                }
                this.targetX = tx;
                this.targetY = ty + 1;
                this.targetZ = tz;
                return true;
            }
            return false;
        }

        @Override
        public boolean continueExecuting() {
            if (this.drowned.worldObj.isDaytime()) return false;
            if (this.tryTicks > 1200) return false;
            int dx = MathHelper.floor_double(this.drowned.posX) - this.targetX;
            int dz = MathHelper.floor_double(this.drowned.posZ) - this.targetZ;
            if (dx * dx + dz * dz <= 2 && this.drowned.posY >= this.targetY - 1.0D) return false;
            return true;
        }

        @Override
        public void startExecuting() {
            this.drowned.setBeachSeeking(true);
            this.drowned.clearSeekTarget();
            this.repathCooldown = 0;
            this.tryTicks = 0;
        }

        @Override
        public void resetTask() {
            this.drowned.setBeachSeeking(false);
            this.drowned.getNavigator()
                .clearPathEntity();
        }

        @Override
        public void updateTask() {
            this.tryTicks++;
            if (--this.repathCooldown <= 0 || this.drowned.getNavigator()
                .noPath()) {
                this.repathCooldown = 20;
                this.drowned.getNavigator()
                    .tryMoveToXYZ(this.targetX + 0.5D, this.targetY, this.targetZ + 0.5D, this.speed);
            }
        }
    }

    /** 26.4 {@code DrownedSwimUpGoal}: at night, swim up from deep water toward the surface. */
    private static final class EntityAIDrownedSwimUp extends EntityAIBase {

        private final EntityDrowned drowned;
        private final double speed;
        private final int seaLevel;
        private boolean stuck;

        EntityAIDrownedSwimUp(EntityDrowned drowned, double speed) {
            this.drowned = drowned;
            this.speed = speed;
            this.seaLevel = OceanBlockPlacer.seaLevel(drowned.worldObj);
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            return !this.drowned.worldObj.isDaytime() && this.drowned.isInWater()
                && this.drowned.posY < this.seaLevel - 2.0D;
        }

        @Override
        public boolean continueExecuting() {
            return this.shouldExecute() && !this.stuck;
        }

        @Override
        public void startExecuting() {
            this.drowned.setSearchingForLand(true);
            this.stuck = false;
            this.pickNextPos();
        }

        @Override
        public void resetTask() {
            this.drowned.setSearchingForLand(false);
            this.drowned.clearSeekTarget();
        }

        private void pickNextPos() {
            int x = MathHelper.floor_double(this.drowned.posX);
            int z = MathHelper.floor_double(this.drowned.posZ);
            int surfaceY = this.seaLevel - 1;
            for (int attempt = 0; attempt < 10; attempt++) {
                int tx = x + this.drowned.rand.nextInt(9) - 4;
                int tz = z + this.drowned.rand.nextInt(9) - 4;
                if (this.seaLevel < 2 || !this.drowned.worldObj.blockExists(tx, surfaceY, tz)) continue;
                int ty = surfaceY;
                while (ty > 1 && this.drowned.worldObj.getBlock(tx, ty, tz)
                    .getMaterial() != Material.water) {
                    ty--;
                }
                if (this.drowned.worldObj.getBlock(tx, ty, tz)
                    .getMaterial() == Material.water) {
                    this.drowned.setSeekTarget(tx + 0.5D, Math.min(ty + 0.5D, surfaceY), tz + 0.5D);
                    this.drowned.getNavigator()
                        .clearPathEntity();
                    return;
                }
            }
            this.stuck = true;
        }

        @Override
        public void updateTask() {
            if (!this.drowned.hasSeekTarget()) {
                this.pickNextPos();
                return;
            }
            double dx = this.drowned.posX - this.drowned.seekX;
            double dy = this.drowned.posY - this.drowned.seekY;
            double dz = this.drowned.posZ - this.drowned.seekZ;
            if (dx * dx + dy * dy + dz * dz < 1.2D || this.drowned.posY >= this.seaLevel - 1.5D) {
                this.drowned.clearSeekTarget();
                if (this.drowned.posY >= this.seaLevel - 1.5D) {
                    this.drowned.setSearchingForLand(false);
                } else {
                    this.pickNextPos();
                }
            }
        }
    }

    /** Applies Drowned.okTarget to villagers as well as players. */
    private static final class EntityAIDrownedNearestVillager extends EntityAINearestAttackableTarget {

        private final EntityDrowned drowned;

        EntityAIDrownedNearestVillager(EntityDrowned drowned) {
            super(drowned, EntityVillager.class, 20, false);
            this.drowned = drowned;
        }

        @Override
        protected boolean isSuitableTarget(EntityLivingBase target, boolean includeInvulnerable) {
            return this.drowned.okTarget(target) && super.isSuitableTarget(target, includeInvulnerable);
        }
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
                && this.drowned.hasWaterLineOfSight(target)) {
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
