package com.marrybye.oceansandcaves.common.entity;

import java.util.List;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.event.ForgeEventFactory;

import com.marrybye.oceansandcaves.common.world.AquaBiomes;
import com.marrybye.oceansandcaves.common.world.OceanBlockPlacer;
import com.marrybye.oceansandcaves.config.ConfigHandler;

import cpw.mods.fml.common.eventhandler.Event;

public class EntityAquaFish extends EntityWaterMob implements SwimSync.Swimmer {

    /** Distance to the nearest player at which 26.4 removes fish. */
    static final double DESPAWN_DISTANCE = 64.0D;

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
    private static final int DATA_FROM_BUCKET = 24;
    private static final int PATTERN_LARGE_BIT = 8;

    /** 26.4 Pattern enum order: small KOB..SPOTTY then large FLOPPER..CLAYFISH. */
    public static final String[] TYPE_NAMES = { "kob", "sunstreak", "snooper", "dasher", "brinely", "spotty", "flopper",
        "stripey", "glitter", "blockfish", "betty", "clayfish" };

    /** 26.4 DyeColor ids 0..15. */
    public static final String[] COLOUR_NAMES = { "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink",
        "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black" };

    /**
     * The 22 common tropical fish presets from 26.4 {@code TropicalFish.COMMON_VARIANTS}: each row is
     * {patternIndex 0..5, largeBase (0/1), baseColor, patternColor}.
     */
    private static final int[][] COMMON_TROPICAL_VARIANTS = { { 1, 1, 1, 7 }, // Stripey orange / gray
        { 0, 1, 7, 7 }, // Flopper gray / gray
        { 0, 1, 7, 11 }, // Flopper gray / blue
        { 5, 1, 0, 7 }, // Clayfish white / gray
        { 1, 0, 11, 7 }, // Sunstreak blue / gray
        { 0, 0, 1, 0 }, // Kob orange / white
        { 5, 0, 6, 3 }, // Spotty pink / light blue
        { 3, 1, 10, 4 }, // Blockfish purple / yellow
        { 5, 1, 0, 14 }, // Clayfish white / red
        { 5, 0, 0, 4 }, // Spotty white / yellow
        { 2, 1, 0, 7 }, // Glitter white / gray
        { 5, 1, 0, 1 }, // Clayfish white / orange
        { 3, 0, 9, 6 }, // Dasher cyan / pink
        { 4, 0, 5, 3 }, // Brinely lime / light blue
        { 4, 1, 14, 0 }, // Betty red / white
        { 2, 0, 7, 14 }, // Snooper gray / red
        { 3, 1, 14, 0 }, // Blockfish red / white
        { 0, 1, 0, 4 }, // Flopper white / yellow
        { 0, 0, 14, 0 }, // Kob red / white
        { 1, 0, 7, 0 }, // Sunstreak gray / white
        { 3, 0, 9, 4 }, // Dasher cyan / yellow
        { 0, 1, 4, 4 } // Flopper yellow / yellow
    };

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
    private int schoolCheckCooldown;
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
        if (getType() == TYPE_TROPICAL) {
            setRandomTropicalVariant();
        }
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(DATA_TYPE, (byte) 0);
        dataWatcher.addObject(DATA_PUFF_STATE, (byte) 0);
        dataWatcher.addObject(DATA_COLOUR, (byte) 0);
        dataWatcher.addObject(DATA_PATTERN, (byte) 0);
        dataWatcher.addObject(DATA_FROM_BUCKET, (byte) 0);
    }

    public boolean fromBucket() {
        return this.dataWatcher.getWatchableObjectByte(DATA_FROM_BUCKET) != 0;
    }

    public void setFromBucket(boolean fromBucket) {
        this.dataWatcher.updateObject(DATA_FROM_BUCKET, (byte) (fromBucket ? 1 : 0));
    }

    public static int getCommonPresetIndex(int colour, int patternByte) {
        int patternIdx = patternByte & 7;
        boolean large = (patternByte & PATTERN_LARGE_BIT) != 0;
        int patternColour = (patternByte >> 4) & 15;
        for (int i = 0; i < COMMON_TROPICAL_VARIANTS.length; i++) {
            int[] variant = COMMON_TROPICAL_VARIANTS[i];
            if (variant[0] == patternIdx && (variant[1] != 0) == large
                && variant[2] == colour
                && variant[3] == patternColour) {
                return i;
            }
        }
        return -1;
    }

    /** Serializes the Bucketable data stored in a fish bucket item. */
    public void writeBucketData(NBTTagCompound tag) {
        tag.setByte("FishType", (byte) getType());
        tag.setByte("FishColour", (byte) getColour());
        tag.setByte("FishPattern", (byte) getPatternByte());
        tag.setByte("PuffState", (byte) getPuffState());
        if (this.hasCustomNameTag()) {
            tag.setString("CustomName", this.getCustomNameTag());
            tag.setBoolean("CustomNameVisible", this.getAlwaysRenderNameTag());
        }
        tag.setFloat("Health", this.getHealth());
    }

    /** Restores the Bucketable data written by {@link #writeBucketData(NBTTagCompound)}. */
    public void readBucketData(NBTTagCompound tag) {
        setType(tag.getByte("FishType"));
        setColour(tag.getByte("FishColour"));
        setPattern(tag.getByte("FishPattern"));
        if (tag.hasKey("PuffState")) {
            setPuffState(tag.getByte("PuffState"));
        }
        if (tag.hasKey("CustomName") && !tag.getString("CustomName")
            .isEmpty()) {
            setCustomNameTag(tag.getString("CustomName"));
            setAlwaysRenderNameTag(tag.getBoolean("CustomNameVisible"));
        }
        if (tag.hasKey("Health")) {
            float health = tag.getFloat("Health");
            if (health > 0.0F) setHealth(Math.min(this.getMaxHealth(), health));
        }
        setFromBucket(true);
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

    /** 26.4 {@code TropicalFish.Pattern.base() == Base.LARGE}; stored in bit 3 of the synced pattern byte. */
    public boolean isLargeBase() {
        return (getPatternByte() & PATTERN_LARGE_BIT) != 0;
    }

    public void setTropicalVariant(int patternIndex, boolean largeBase, int baseColour, int patternColour) {
        setColour(baseColour);
        setPattern((patternIndex & 7) | (largeBase ? PATTERN_LARGE_BIT : 0) | ((patternColour & 15) << 4));
    }

    /** 26.4 tropical fish spawn: 90% one of the 22 common presets, 10% a random pattern/colour combination. */
    public void setRandomTropicalVariant() {
        if (rand.nextFloat() < 0.9F) {
            int[] variant = COMMON_TROPICAL_VARIANTS[rand.nextInt(COMMON_TROPICAL_VARIANTS.length)];
            setTropicalVariant(variant[0], variant[1] != 0, variant[2], variant[3]);
        } else {
            setTropicalVariant(rand.nextInt(6), rand.nextBoolean(), rand.nextInt(16), rand.nextInt(16));
        }
    }

    public int getMaxSchoolSize() {
        return getType() == TYPE_SALMON ? 5 : 8;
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

    /** 26.4 {@code FollowFlockLeaderGoal}: lone schooling fish join a nearby same-species school. */
    private void tryJoinNearbySchool() {
        if (this.schoolLeader != null || getType() == TYPE_PUFFERFISH) return;
        @SuppressWarnings("unchecked")
        List<EntityAquaFish> nearby = this.worldObj
            .getEntitiesWithinAABB(EntityAquaFish.class, this.boundingBox.expand(8.0D, 8.0D, 8.0D));
        if (nearby.size() >= this.getMaxSchoolSize()) return;
        EntityAquaFish best = null;
        double bestDistSq = 121.0D;
        for (EntityAquaFish other : nearby) {
            if (other == this || other.getType() != this.getType() || !other.isEntityAlive()) continue;
            if (other.schoolLeader != null) continue;
            double distSq = this.getDistanceSqToEntity(other);
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                best = other;
            }
        }
        if (best != null) {
            this.startFollowing(best);
        }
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
    protected boolean canDespawn() {
        return !this.fromBucket() && !this.hasCustomNameTag();
    }

    /** 26.4 {@code MobCategory.WATER_AMBIENT}: fish vanish 64 blocks away, so they never use up the cap unseen. */
    @Override
    protected void despawnEntity() {
        EntityPlayer nearest = this.worldObj.getClosestPlayerToEntity(this, -1.0D);
        if (nearest != null && nearest.getDistanceSqToEntity(this) > DESPAWN_DISTANCE * DESPAWN_DISTANCE
            && !this.isNoDespawnRequired()
            && this.canDespawn()
            && ForgeEventFactory.canEntityDespawn(this) != Event.Result.DENY) {
            this.setDead();
            return;
        }
        super.despawnEntity();
    }

    /** Fish have their own cap. Counting them as water creatures would take the five places of squid and other mods. */
    @Override
    public boolean isCreatureType(EnumCreatureType type, boolean forSpawnCount) {
        return !(forSpawnCount && type == EnumCreatureType.waterCreature) && super.isCreatureType(type, forSpawnCount);
    }

    @Override
    protected boolean interact(EntityPlayer player) {
        ItemStack held = player.getCurrentEquippedItem();
        if (held == null || held.getItem() != Items.water_bucket || !this.isEntityAlive()) return false;
        if (!this.worldObj.isRemote) {
            ItemStack filled = com.marrybye.oceansandcaves.common.item.ItemFishBucket.createFilledBucket(this);
            if (filled == null) return false;
            this.playSound("oceansandcaves:item.bucket.fill_fish", 1.0F, 1.0F);
            com.marrybye.oceansandcaves.common.item.ItemFishBucket.giveFilled(player, held, filled);
            this.setDead();
        }
        return true;
    }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX);
        int y = MathHelper.floor_double(posY);
        int z = MathHelper.floor_double(posZ);
        if (!ConfigHandler.OceanConfig.spawnFish) return false;
        if (worldObj.getEntitiesWithinAABB(EntityAquaFish.class, boundingBox.expand(16.0D, 16.0D, 16.0D))
            .size() >= 8) return false;
        int seaLevel = OceanBlockPlacer.seaLevel(worldObj);
        BiomeGenBase spawnBiome = worldObj.getBiomeGenForCoords(x, z);
        if (y >= (AquaBiomes.isMangroveSwamp(spawnBiome) ? seaLevel : seaLevel - 1)) return false;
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
     * Picks the biome-appropriate fish species using the 26.4 biome spawn weights: rivers spawn only salmon; Warm
     * Oceans spawn pufferfish (15) and tropical fish (25); Lukewarm Oceans spawn cod (15), pufferfish (5) and
     * tropical fish (25); cold/normal oceans mix cod and salmon.
     */
    public void pickSpeciesForBiome(BiomeGenBase biome, int x, int z) {
        long seed = worldObj.getSeed();
        if (AquaBiomes.isMangroveSwamp(biome)) {
            setType(TYPE_TROPICAL);
        } else if (AquaBiomes.isRiver(biome)) {
            setType(TYPE_SALMON);
        } else if (AquaBiomes.isWarmReef(biome, seed, x, z)) {
            setType(rand.nextInt(8) < 3 ? TYPE_PUFFERFISH : TYPE_TROPICAL);
        } else if (AquaBiomes.isLukewarm(biome, seed, x, z)) {
            int cod = AquaBiomes.isDeep(biome) ? 8 : 15;
            int roll = rand.nextInt(cod + 30);
            if (roll < cod) setType(TYPE_COD);
            else if (roll < cod + 5) setType(TYPE_PUFFERFISH);
            else setType(TYPE_TROPICAL);
        } else if (AquaBiomes.isFrozen(biome, seed, x, z)) {
            setType(TYPE_SALMON);
        } else if (AquaBiomes.isCold(biome, seed, x, z)) {
            setType(rand.nextBoolean() ? TYPE_SALMON : TYPE_COD);
        } else {
            setType(TYPE_COD);
        }
        if (getType() == TYPE_TROPICAL) {
            setRandomTropicalVariant();
        }
    }

    @Override
    public String getCommandSenderName() {
        if (hasCustomNameTag()) {
            return getCustomNameTag();
        }
        switch (getType()) {
            case TYPE_SALMON:
                return StatCollector.translateToLocal("entity.oceansandcaves.salmon.name");
            case TYPE_TROPICAL:
                return StatCollector.translateToLocal("entity.oceansandcaves.tropical_fish.name");
            case TYPE_PUFFERFISH:
                return StatCollector.translateToLocal("entity.oceansandcaves.pufferfish.name");
            default:
                return StatCollector.translateToLocal("entity.oceansandcaves.cod.name");
        }
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    private double slowX;
    private double slowZ;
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
        this.slowX = this.motionX;
        this.slowZ = this.motionZ;
        this.swimSync.tickHead();
        if (getType() == TYPE_PUFFERFISH) {
            updatePufferSize(getPuffState());
            if (!worldObj.isRemote && isEntityAlive()) {
                tickPufferfish();
            }
        }

        if (!worldObj.isRemote && getType() != TYPE_PUFFERFISH && isEntityAlive() && --this.schoolCheckCooldown <= 0) {
            this.schoolCheckCooldown = 40 + rand.nextInt(40);
            tryJoinNearbySchool();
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
        this.motionX = SwimSync.keepSlow(this.motionX, this.slowX);
        this.motionZ = SwimSync.keepSlow(this.motionZ, this.slowZ);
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
                    setSwimTarget(
                        posX + (awayX / horiz) * 6.0D,
                        Math.min(maxSwimY, posY),
                        posZ + (awayZ / horiz) * 6.0D,
                        1.45D,
                        25);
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
        if (this.schoolLeader != null && this.hurtTime == 0 && swimSpeedMultiplier == 1.0D && dist < 1.5D) {
            swimBesideLeader(dx, dy, dz);
            return;
        }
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

    /** Near its place in the school a fish keeps the heading and pace of the leader instead of circling the place. */
    private void swimBesideLeader(double dx, double dy, double dz) {
        float yaw = this.schoolLeader.rotationYaw;
        double ahead = -Math.sin(yaw * Math.PI / 180.0D) * dx + Math.cos(yaw * Math.PI / 180.0D) * dz;
        float targetSpeed = this.schoolLeader.getAIMoveSpeed()
            * (float) MathHelper.clamp_double(1.0D + ahead * 0.4D, 0.5D, 1.5D);
        float speed = getAIMoveSpeed() + (targetSpeed - getAIMoveSpeed()) * 0.125F;
        setAIMoveSpeed(speed);
        this.moveForward = speed;
        if (Math.abs(dy) > 0.05D) {
            this.motionY += speed * MathHelper.clamp_double(dy, -1.0D, 1.0D) * 0.06D;
        }
        this.rotationYaw = limitAngle(this.rotationYaw, yaw, 6.0F);
        this.renderYawOffset = this.rotationYaw;
        this.rotationYawHead = this.rotationYaw;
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
                return "oceansandcaves:entity.salmon.hurt";
            case TYPE_TROPICAL:
                return "oceansandcaves:entity.tropical_fish.hurt";
            case TYPE_PUFFERFISH:
                return "oceansandcaves:entity.puffer_fish.hurt";
            case TYPE_COD:
            default:
                return "oceansandcaves:entity.cod.hurt";
        }
    }

    @Override
    protected String getDeathSound() {
        switch (getType()) {
            case TYPE_SALMON:
                return "oceansandcaves:entity.salmon.death";
            case TYPE_TROPICAL:
                return "oceansandcaves:entity.tropical_fish.death";
            case TYPE_PUFFERFISH:
                return "oceansandcaves:entity.puffer_fish.death";
            case TYPE_COD:
            default:
                return "oceansandcaves:entity.cod.death";
        }
    }

    private String getFlopSound() {
        switch (getType()) {
            case TYPE_SALMON:
                return "oceansandcaves:entity.salmon.flop";
            case TYPE_TROPICAL:
                return "oceansandcaves:entity.tropical_fish.flop";
            case TYPE_PUFFERFISH:
                return "oceansandcaves:entity.puffer_fish.flop";
            case TYPE_COD:
            default:
                return "oceansandcaves:entity.cod.flop";
        }
    }

    @Override
    protected String getSwimSound() {
        return "oceansandcaves:entity.fish.swim";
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
            if (inflateCounter <= 0) {
                inflateCounter = 1;
            } else {
                inflateCounter++;
            }
            deflateTimer = 0;
            if (getPuffState() == PUFF_SMALL) {
                playSound("oceansandcaves:entity.puffer_fish.blow_up", 1.0F, getSoundPitch());
                setPuffState(PUFF_MID);
            } else if (inflateCounter > 40 && getPuffState() == PUFF_MID) {
                playSound("oceansandcaves:entity.puffer_fish.blow_up", 1.0F, getSoundPitch());
                setPuffState(PUFF_FULL);
            }
        } else {
            inflateCounter = 0;
            if (getPuffState() != PUFF_SMALL) {
                if (deflateTimer > 60 && getPuffState() == PUFF_FULL) {
                    playSound("oceansandcaves:entity.puffer_fish.blow_out", 1.0F, getSoundPitch());
                    setPuffState(PUFF_MID);
                } else if (deflateTimer > 100 && getPuffState() == PUFF_MID) {
                    playSound("oceansandcaves:entity.puffer_fish.blow_out", 1.0F, getSoundPitch());
                    setPuffState(PUFF_SMALL);
                }
                deflateTimer++;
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
            playSound("oceansandcaves:entity.puffer_fish.sting", 1.0F, 1.0F);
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
        boolean hurt = super.attackEntityFrom(source, amount);
        if (hurt && !worldObj.isRemote && getType() == TYPE_PUFFERFISH && isEntityAlive()) {
            // 26.4 does not snap to full on hit: keep the threat flag and let the 40-tick puff animation play out.
            panicInflateTicks = 80;
            deflateTimer = 0;
        }
        return hurt;
    }

    /**
     * Vanilla fish item of a type: the TYPE constants equal its metadata. The mod has no fish items of its own, so
     * recipes and drops of every mod use the same ones.
     */
    public static ItemStack fishItem(int type, boolean burning) {
        boolean smelted = burning && (type == TYPE_COD || type == TYPE_SALMON);
        return new ItemStack(smelted ? Items.cooked_fished : Items.fish, 1, type);
    }

    /**
     * 26.4 fish loot tables: exactly one fish, cod/salmon smelt when the fish is burning (tropical fish and
     * pufferfish have no cooked variants), 5% bone meal, no Looting count increase.
     */
    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) {
        entityDropItem(fishItem(getType(), isBurning()), 0.0F);
        if (rand.nextFloat() < 0.05F) {
            entityDropItem(new ItemStack(Items.dye, 1, 15), 0.0F);
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setByte("FishType", (byte) getType());
        tag.setByte("PuffState", (byte) getPuffState());
        tag.setByte("FishColour", (byte) getColour());
        tag.setByte("FishPattern", (byte) getPatternByte());
        tag.setBoolean("FromBucket", this.fromBucket());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setType(tag.getByte("FishType"));
        setPuffState(tag.getByte("PuffState"));
        setColour(tag.getByte("FishColour"));
        setPattern(tag.getByte("FishPattern"));
        setFromBucket(tag.getBoolean("FromBucket"));
    }

    @Override
    public net.minecraft.item.ItemStack getPickedResult(net.minecraft.util.MovingObjectPosition target) {
        return com.marrybye.oceansandcaves.common.item.ItemSpawnEgg.of(this);
    }
}
