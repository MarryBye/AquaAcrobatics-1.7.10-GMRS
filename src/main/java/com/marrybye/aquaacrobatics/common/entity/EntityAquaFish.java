package com.marrybye.aquaacrobatics.common.entity;

import java.util.List;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

import com.marrybye.aquaacrobatics.common.item.ModItems;
import com.marrybye.aquaacrobatics.common.world.AquaBiomes;
import com.marrybye.aquaacrobatics.common.world.OceanBlockPlacer;
import com.marrybye.aquaacrobatics.config.ConfigHandler;

public class EntityAquaFish extends EntityWaterMob {

    public static final int TYPE_COD = 0;
    public static final int TYPE_SALMON = 1;
    public static final int TYPE_TROPICAL = 2;
    public static final int TYPE_PUFFERFISH = 3;

    public static final int PUFF_SMALL = 0;
    public static final int PUFF_MID = 1;
    public static final int PUFF_FULL = 2;

    private static final int DATA_TYPE = 20;
    private static final int DATA_PUFF_STATE = 21;
    private static final int DATA_COLOUR = 22;
    private static final int DATA_PATTERN = 23;

    private double swimTargetX;
    private double swimTargetY;
    private double swimTargetZ;
    private double swimSpeedMultiplier = 1.0D;
    private int swimTargetTicks;
    private boolean swimTargetSet;
    private EntityAquaFish schoolLeader;
    private double schoolOffsetX;
    private double schoolOffsetY;
    private double schoolOffsetZ;
    private int inflateCounter;
    private int deflateTimer;
    private int panicInflateTicks;
    private int lastPuffSize = -1;

    public EntityAquaFish(World world) {
        super(world);
        setSize(0.55F, 0.35F);
        setType(rand.nextInt(4));
        setColour(rand.nextInt(16));
        setPattern(rand.nextInt(6) | (rand.nextInt(16) << 4));
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(DATA_TYPE, (byte) 0);
        dataWatcher.addObject(DATA_PUFF_STATE, (byte) 0);
        dataWatcher.addObject(DATA_COLOUR, (byte) 0);
        dataWatcher.addObject(DATA_PATTERN, (byte) 0);
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(3.0D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.7D);
    }

    public int getType() {
        return dataWatcher.getWatchableObjectByte(DATA_TYPE) & 3;
    }

    public void setType(int type) {
        dataWatcher.updateObject(DATA_TYPE, (byte) (type & 3));
    }

    public int getPuffState() {
        return dataWatcher.getWatchableObjectByte(DATA_PUFF_STATE) & 3;
    }

    public void setPuffState(int state) {
        int clamped = Math.max(PUFF_SMALL, Math.min(PUFF_FULL, state));
        dataWatcher.updateObject(DATA_PUFF_STATE, (byte) clamped);
        updatePufferSize(clamped);
    }

    public int getColour() {
        return dataWatcher.getWatchableObjectByte(DATA_COLOUR) & 15;
    }

    public void setColour(int colour) {
        dataWatcher.updateObject(DATA_COLOUR, (byte) (colour & 15));
    }

    public int getPatternIndex() {
        return dataWatcher.getWatchableObjectByte(DATA_PATTERN) & 7;
    }

    public int getPatternColour() {
        return (dataWatcher.getWatchableObjectByte(DATA_PATTERN) >> 4) & 15;
    }

    public int getPatternByte() {
        return dataWatcher.getWatchableObjectByte(DATA_PATTERN) & 0xFF;
    }

    public void setPattern(int packed) {
        dataWatcher.updateObject(DATA_PATTERN, (byte) packed);
    }

    public void startFollowing(EntityAquaFish leader) {
        if (leader == null || leader == this || getType() == TYPE_PUFFERFISH) {
            return;
        }
        this.schoolLeader = leader;
        this.schoolOffsetX = (rand.nextDouble() - 0.5D) * 2.6D;
        this.schoolOffsetY = (rand.nextDouble() - 0.5D) * 1.2D;
        this.schoolOffsetZ = (rand.nextDouble() - 0.5D) * 2.6D;
    }

    private void updatePufferSize(int state) {
        if (getType() != TYPE_PUFFERFISH || state == lastPuffSize) return;
        lastPuffSize = state;
        if (state == PUFF_SMALL) {
            setSize(0.35F, 0.35F);
        } else if (state == PUFF_MID) {
            setSize(0.5F, 0.5F);
        } else {
            setSize(0.7F, 0.7F);
        }
    }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX);
        int y = MathHelper.floor_double(posY);
        int z = MathHelper.floor_double(posZ);
        if (ConfigHandler.oceanConfig != null && !ConfigHandler.oceanConfig.spawnFish) return false;
        if (worldObj.getEntitiesWithinAABB(EntityAquaFish.class, boundingBox.expand(16.0D, 16.0D, 16.0D))
            .size() >= 8) return false;
        if (y >= OceanBlockPlacer.seaLevel(worldObj) - 1) return false;
        boolean canSpawn = worldObj.getBlock(x, y, z)
            .getMaterial() == Material.water
            && worldObj.getBlock(x, y + 1, z)
                .getMaterial() == Material.water
            && worldObj.checkNoEntityCollision(boundingBox);
        if (canSpawn && !worldObj.isRemote) {
            pickSpeciesForBiome(worldObj.getBiomeGenForCoords(x, z), x, z);
        }
        return canSpawn;
    }

    /**
     * Picks the biome-appropriate fish species (rivers: salmon/cod; warm oceans: tropical/puffer; cold/normal:
     * cod/salmon).
     */
    public void pickSpeciesForBiome(BiomeGenBase biome, int x, int z) {
        if (AquaBiomes.isRiver(biome)) {
            setType(rand.nextInt(4) == 0 ? TYPE_COD : TYPE_SALMON);
        } else if (AquaBiomes.isWarm(biome, worldObj.getSeed(), x, z)) {
            setType(rand.nextInt(3) == 0 ? TYPE_PUFFERFISH : TYPE_TROPICAL);
        } else if (AquaBiomes.isCold(biome, worldObj.getSeed(), x, z)) {
            setType(rand.nextBoolean() ? TYPE_SALMON : TYPE_COD);
        } else {
            setType(rand.nextInt(4) == 0 ? TYPE_SALMON : TYPE_COD);
        }
    }

    @Override
    public String getCommandSenderName() {
        if (hasCustomNameTag()) {
            return getCustomNameTag();
        }
        switch (getType()) {
            case TYPE_SALMON:
                return StatCollector.translateToLocal("entity.aquaacrobatics.salmon.name");
            case TYPE_TROPICAL:
                return StatCollector.translateToLocal("entity.aquaacrobatics.tropical_fish.name");
            case TYPE_PUFFERFISH:
                return StatCollector.translateToLocal("entity.aquaacrobatics.pufferfish.name");
            default:
                return StatCollector.translateToLocal("entity.aquaacrobatics.cod.name");
        }
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public void onLivingUpdate() {
        if (getType() == TYPE_PUFFERFISH) {
            updatePufferSize(getPuffState());
            if (!worldObj.isRemote && isEntityAlive() && (ticksExisted & 3) == 0) {
                tickPufferfish();
            }
        }

        if (!worldObj.isRemote && !isInWater()) {
            if (this.onGround && this.isCollidedVertically) {
                this.motionY += 0.4D;
                this.motionX += (this.rand.nextFloat() * 2.0F - 1.0F) * 0.05F;
                this.motionZ += (this.rand.nextFloat() * 2.0F - 1.0F) * 0.05F;
                this.onGround = false;
                this.isAirBorne = true;
                playSound(getFlopSound(), 1.0F, 1.0F);
            }
        }

        super.onLivingUpdate();
    }

    @Override
    protected void updateAITasks() {
        super.updateAITasks();
        if (!isInWater()) {
            setAIMoveSpeed(0.0F);
            this.moveForward = 0.0F;
            return;
        }
        updateSwimTarget();
        updateServerFishMoveControl();
    }

    /**
     * Updates the server-side underwater target: panics/avoids nearby players (26.4 {@code PanicGoal} /
     * {@code AvoidEntityGoal}), follows the school leader when part of a school ({@code AbstractSchoolingFish}), or
     * picks smooth forward-biased cruising waypoints ({@code RandomSwimmingGoal}).
     */
    private void updateSwimTarget() {
        int seaLevel = OceanBlockPlacer.seaLevel(worldObj);
        double maxSwimY = seaLevel - 2.2D;

        // Avoid nearby survival/adventure players within 6 blocks (or panic briefly after taking damage).
        EntityPlayer nearbyPlayer = worldObj.getClosestPlayerToEntity(this, 6.0D);
        if (this.hurtTime > 0
            || (nearbyPlayer != null && !nearbyPlayer.isSneaking() && !nearbyPlayer.capabilities.isCreativeMode)) {
            double awayX = nearbyPlayer != null ? (posX - nearbyPlayer.posX)
                : -Math.sin(rotationYaw * Math.PI / 180.0D);
            double awayZ = nearbyPlayer != null ? (posZ - nearbyPlayer.posZ) : Math.cos(rotationYaw * Math.PI / 180.0D);
            double horiz = Math.sqrt(awayX * awayX + awayZ * awayZ);
            if (horiz > 1.0E-3D) {
                int tx = MathHelper.floor_double(posX + (awayX / horiz) * 6.0D);
                int ty = Math.min(seaLevel - 3, MathHelper.floor_double(posY));
                int tz = MathHelper.floor_double(posZ + (awayZ / horiz) * 6.0D);
                if (isWaterBlock(tx, ty, tz) && isWaterBlock(tx, ty + 1, tz)) {
                    setSwimTarget(tx + 0.5D, Math.min(maxSwimY, ty + 0.3D), tz + 0.5D, 1.45D, 25);
                    return;
                }
            }
        }

        // School followers track an offset around their leader while within 11 blocks (26.4 AbstractSchoolingFish).
        if (schoolLeader != null) {
            if (!schoolLeader.isEntityAlive() || getDistanceSqToEntity(schoolLeader) > 121.0D) {
                schoolLeader = null;
            } else if (schoolLeader.isInWater()) {
                double tx = schoolLeader.swimTargetSet ? (schoolLeader.posX * 0.65D + schoolLeader.swimTargetX * 0.35D)
                    : schoolLeader.posX;
                double ty = Math.min(maxSwimY, schoolLeader.posY + schoolOffsetY);
                double tz = schoolLeader.swimTargetSet ? (schoolLeader.posZ * 0.65D + schoolLeader.swimTargetZ * 0.35D)
                    : schoolLeader.posZ;
                setSwimTarget(tx + schoolOffsetX, ty, tz + schoolOffsetZ, 1.0D, 15);
                return;
            }
        }

        if (swimTargetRemaining() > 0) {
            return;
        }

        int x = MathHelper.floor_double(posX);
        int y = MathHelper.floor_double(posY);
        int z = MathHelper.floor_double(posZ);
        double headingRad = (rotationYaw + 90.0F) * Math.PI / 180.0D;
        for (int attempt = 0; attempt < 12; attempt++) {
            // Bias the first attempts towards a smooth forward arc (+/-75 deg, 4..8 blocks) before falling back to any
            // angle, so cruising fish glide naturally instead of zig-zagging backwards.
            int tx;
            int tz;
            if (attempt < 7) {
                double angle = headingRad + (rand.nextDouble() - 0.5D) * (Math.PI * 0.85D);
                double dist = 4.0D + rand.nextDouble() * 5.0D;
                tx = MathHelper.floor_double(posX + Math.cos(angle) * dist);
                tz = MathHelper.floor_double(posZ + Math.sin(angle) * dist);
            } else {
                tx = x + rand.nextInt(15) - 7;
                tz = z + rand.nextInt(15) - 7;
            }
            int ty = y + rand.nextInt(7) - 3;
            if (ty >= seaLevel - 2) {
                ty = seaLevel - 3;
            }
            int midX = (x + tx) >> 1;
            int midY = (y + ty) >> 1;
            int midZ = (z + tz) >> 1;
            if (isWaterBlock(tx, ty, tz) && isWaterBlock(tx, ty + 1, tz) && isWaterBlock(midX, midY, midZ)) {
                setSwimTarget(tx + 0.5D, ty + 0.3D, tz + 0.5D, 1.0D, 60 + rand.nextInt(60));
                return;
            }
        }
        setSwimTarget(posX, Math.min(posY, seaLevel - 3.0D), posZ, 0.4D, 25);
    }

    /** Exact 26.4 {@code AbstractFish.FishMoveControl}: neutral buoyancy, smooth speed lerp, and smooth yaw turn. */
    private void updateServerFishMoveControl() {
        if (isInsideOfMaterial(Material.water)) {
            this.motionY += 0.005D;
        }
        if (!swimTargetSet) {
            setAIMoveSpeed(0.0F);
            this.moveForward = 0.0F;
            return;
        }

        double dx = swimTargetX - posX;
        double dy = swimTargetY - posY;
        double dz = swimTargetZ - posZ;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist < 0.35D) {
            setAIMoveSpeed(getAIMoveSpeed() * 0.8F);
            this.moveForward = getAIMoveSpeed();
            return;
        }

        float targetSpeed = (float) (swimSpeedMultiplier
            * getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue());
        float speed = getAIMoveSpeed() + (targetSpeed - getAIMoveSpeed()) * 0.125F;
        setAIMoveSpeed(speed);
        this.moveForward = speed;

        if (Math.abs(dy) > 0.05D) {
            this.motionY += (double) speed * (dy / dist) * 0.06D;
        }
        if (dx * dx + dz * dz > 1.0E-4D) {
            float targetYaw = (float) (Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F;
            this.rotationYaw = limitAngle(this.rotationYaw, targetYaw, 12.0F);
            this.renderYawOffset = this.rotationYaw;
            this.rotationYawHead = this.rotationYaw;
        }
    }

    private static float limitAngle(float current, float target, float maxDelta) {
        float delta = MathHelper.wrapAngleTo180_float(target - current);
        if (delta > maxDelta) delta = maxDelta;
        if (delta < -maxDelta) delta = -maxDelta;
        return current + delta;
    }

    private int swimTargetRemaining() {
        if (swimTargetTicks > 0) {
            swimTargetTicks--;
            double dx = swimTargetX - posX;
            double dy = swimTargetY - posY;
            double dz = swimTargetZ - posZ;
            if (dx * dx + dy * dy + dz * dz > 0.81D) {
                return swimTargetTicks;
            }
            swimTargetTicks = 0;
        }
        return 0;
    }

    private void setSwimTarget(double x, double y, double z, double speedMultiplier, int ticks) {
        swimTargetX = x;
        swimTargetY = y;
        swimTargetZ = z;
        swimSpeedMultiplier = speedMultiplier;
        swimTargetTicks = ticks;
        swimTargetSet = true;
    }

    private boolean isWaterBlock(int x, int y, int z) {
        return worldObj.blockExists(x, y, z) && worldObj.getBlock(x, y, z)
            .getMaterial() == Material.water;
    }

    @Override
    protected String getLivingSound() {
        return null;
    }

    @Override
    protected String getHurtSound() {
        switch (getType()) {
            case TYPE_SALMON:
                return "aquaacrobatics:entity.salmon.hurt";
            case TYPE_TROPICAL:
                return "aquaacrobatics:entity.tropical_fish.hurt";
            case TYPE_PUFFERFISH:
                return "aquaacrobatics:entity.puffer_fish.hurt";
            case TYPE_COD:
            default:
                return "aquaacrobatics:entity.cod.hurt";
        }
    }

    @Override
    protected String getDeathSound() {
        switch (getType()) {
            case TYPE_SALMON:
                return "aquaacrobatics:entity.salmon.death";
            case TYPE_TROPICAL:
                return "aquaacrobatics:entity.tropical_fish.death";
            case TYPE_PUFFERFISH:
                return "aquaacrobatics:entity.puffer_fish.death";
            case TYPE_COD:
            default:
                return "aquaacrobatics:entity.cod.death";
        }
    }

    private String getFlopSound() {
        switch (getType()) {
            case TYPE_SALMON:
                return "aquaacrobatics:entity.salmon.flop";
            case TYPE_TROPICAL:
                return "aquaacrobatics:entity.tropical_fish.flop";
            case TYPE_PUFFERFISH:
                return "aquaacrobatics:entity.puffer_fish.flop";
            case TYPE_COD:
            default:
                return "aquaacrobatics:entity.cod.flop";
        }
    }

    @Override
    protected String getSwimSound() {
        return "aquaacrobatics:entity.fish.swim";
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

        // Exact 26.4 AbstractFish.travelInWater: 0.01F forward thrust, 0.9 drag, and -0.005 sink balancing eye
        // buoyancy.
        moveFlying(strafe, forward, 0.01F);
        int feetX = MathHelper.floor_double(posX);
        int aboveY = MathHelper.floor_double(posY + height + 0.35D);
        int feetZ = MathHelper.floor_double(posZ);
        if (worldObj.getBlock(feetX, aboveY, feetZ)
            .getMaterial() != Material.water && motionY > -0.005D) {
            motionY = -0.01D;
        }
        motionY = MathHelper.clamp_double(motionY, -0.05D, 0.05D);
        moveEntity(motionX, motionY, motionZ);
        motionX *= 0.9D;
        motionY *= 0.9D;
        motionZ *= 0.9D;
        if (getAttackTarget() == null) {
            motionY -= 0.005D;
        }
        if (isCollidedHorizontally) {
            swimTargetTicks = 0;
        }
        updateLimbSwing();
    }

    private void updateLimbSwing() {
        this.prevLimbSwingAmount = this.limbSwingAmount;
        double dx = this.posX - this.prevPosX;
        double dz = this.posZ - this.prevPosZ;
        float dist = MathHelper.sqrt_double(dx * dx + dz * dz) * 4.0F;
        if (dist > 1.0F) dist = 1.0F;
        this.limbSwingAmount += (dist - this.limbSwingAmount) * 0.4F;
        this.limbSwing += this.limbSwingAmount;
    }

    @Override
    protected void func_145780_a(int x, int y, int z, net.minecraft.block.Block block) {
        // Fish do not produce footstep sounds.
    }

    @Override
    public void playSound(String name, float volume, float pitch) {
        // Suppress vanilla's loud swim/splash loop sounds for fish (pufferfish puff/sting sounds still play).
        if ("game.neutral.swim".equals(name) || "game.neutral.swim.splash".equals(name)) {
            return;
        }
        super.playSound(name, volume, pitch);
    }

    /** Matches Minecraft 26.4 Pufferfish puff/deflate state machine and sting damage. */
    private void tickPufferfish() {
        if (panicInflateTicks > 0) {
            panicInflateTicks--;
        }
        boolean threatened = panicInflateTicks > 0 || hasThreatNearby();
        if (threatened) {
            inflateCounter++;
            deflateTimer = 0;
            if (getPuffState() == PUFF_SMALL) {
                playSound("aquaacrobatics:entity.puffer_fish.blow_up", 1.0F, getSoundPitch());
                setPuffState(PUFF_MID);
            } else if (inflateCounter > 40 && getPuffState() == PUFF_MID) {
                playSound("aquaacrobatics:entity.puffer_fish.blow_up", 1.0F, getSoundPitch());
                setPuffState(PUFF_FULL);
            }
        } else {
            inflateCounter = 0;
            if (getPuffState() != PUFF_SMALL) {
                deflateTimer++;
                if (deflateTimer > 60 && getPuffState() == PUFF_FULL) {
                    playSound("aquaacrobatics:entity.puffer_fish.blow_out", 1.0F, getSoundPitch());
                    setPuffState(PUFF_MID);
                } else if (deflateTimer > 100 && getPuffState() == PUFF_MID) {
                    playSound("aquaacrobatics:entity.puffer_fish.blow_out", 1.0F, getSoundPitch());
                    setPuffState(PUFF_SMALL);
                }
            }
        }

        int puff = getPuffState();
        if (puff > PUFF_SMALL) {
            @SuppressWarnings("unchecked")
            List<EntityLivingBase> nearby = worldObj
                .getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(0.3D, 0.3D, 0.3D));
            for (EntityLivingBase target : nearby) {
                if (target == this || !target.isEntityAlive() || target instanceof EntityWaterMob) continue;
                if (target instanceof EntityPlayer && ((EntityPlayer) target).capabilities.isCreativeMode) continue;
                sting(target, puff);
            }
        }
    }

    private boolean hasThreatNearby() {
        @SuppressWarnings("unchecked")
        List<EntityLivingBase> nearby = worldObj
            .getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(2.5D, 2.5D, 2.5D));
        for (EntityLivingBase entity : nearby) {
            if (entity == this || !entity.isEntityAlive() || entity instanceof EntityWaterMob) continue;
            if (entity instanceof EntityPlayer && ((EntityPlayer) entity).capabilities.isCreativeMode) continue;
            return true;
        }
        return false;
    }

    private void sting(EntityLivingBase target, int puffState) {
        if (target.attackEntityFrom(DamageSource.causeMobDamage(this), 1.0F + puffState)) {
            target.addPotionEffect(new PotionEffect(Potion.poison.id, 60 * puffState, 0));
            playSound("aquaacrobatics:entity.puffer_fish.sting", 1.0F, 1.0F);
        }
    }

    @Override
    public void onCollideWithPlayer(EntityPlayer player) {
        super.onCollideWithPlayer(player);
        if (!worldObj.isRemote && getType() == TYPE_PUFFERFISH && !player.capabilities.isCreativeMode) {
            int puff = getPuffState();
            if (puff > PUFF_SMALL) {
                sting(player, puff);
            }
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source.getEntity() instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) source.getEntity();
            if (player.getCurrentEquippedItem() != null && player.getCurrentEquippedItem()
                .getItem() == ModItems.trident) {
                amount *= 2.0F;
            }
        }
        boolean hurt = super.attackEntityFrom(source, amount);
        if (hurt && !worldObj.isRemote && getType() == TYPE_PUFFERFISH && isEntityAlive()) {
            panicInflateTicks = 80;
            deflateTimer = 0;
            inflateCounter = 45;
            if (getPuffState() != PUFF_FULL) {
                playSound("aquaacrobatics:entity.puffer_fish.blow_up", 1.0F, getSoundPitch());
                setPuffState(PUFF_FULL);
            }
        }
        return hurt;
    }

    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) {
        int count = 1 + rand.nextInt(1 + looting);
        int meta = getType();
        if (isBurning()) {
            if (meta == TYPE_COD || meta == TYPE_SALMON) {
                entityDropItem(new ItemStack(ModItems.cookedFish, count, meta), 0.0F);
            }
        } else {
            entityDropItem(new ItemStack(ModItems.fish, count, meta), 0.0F);
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setByte("FishType", (byte) getType());
        tag.setByte("PuffState", (byte) getPuffState());
        tag.setByte("FishColour", (byte) getColour());
        tag.setByte("FishPattern", (byte) (getPatternIndex() | (getPatternColour() << 4)));
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setType(tag.getByte("FishType"));
        setPuffState(tag.getByte("PuffState"));
        setColour(tag.getByte("FishColour"));
        setPattern(tag.getByte("FishPattern"));
    }
}
