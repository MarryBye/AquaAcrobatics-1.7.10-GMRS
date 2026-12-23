package com.marrybye.oceansandcaves.common.entity;

import java.util.List;
import java.util.Random;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.block.cave.CaveDamage;
import com.marrybye.oceansandcaves.common.item.ItemAxolotlBucket;
import com.marrybye.oceansandcaves.common.item.ItemFishBucket;
import com.marrybye.oceansandcaves.common.item.ModItems;

/**
 * Axolotl of 26.4. Its brain is written out in {@link #think()} in the order of the 26.4 activities: play dead, fight,
 * breed, follow food or an adult, look for water, wander.
 */
public class EntityAxolotl extends EntityAmphibian {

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

    private int moisture = MAX_MOISTURE;
    private int huntingCooldown;
    private int attackCooldown;
    private int chaseTicks;

    private EntityLivingBase prey;

    private int idleTicks;
    private int waterSearchTicks;

    /** Client animation factors: playing dead, in water, on the ground, moving. */
    private final float[] animation = new float[4];
    private final float[] lastAnimation = new float[4];

    public EntityAxolotl(World world) {
        super(world);
        setSize(0.75F, 0.42F);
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

    @Override
    public boolean canDespawn() {
        return !isFromBucket() && !hasCustomNameTag() && !getLeashed();
    }

    // --- life in water -----------------------------------------------------------------------------------------------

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

    /** 26.4 {@code BinaryAnimator}: ten ticks with a sine curve at both ends. */
    public float getAnimation(int index, float partialTicks) {
        float value = this.lastAnimation[index] + (this.animation[index] - this.lastAnimation[index]) * partialTicks;
        return 0.5F - 0.5F * MathHelper.cos(value * (float) Math.PI);
    }

    // --- brain -------------------------------------------------------------------------------------------------------

    private float huntingSpeed() {
        return isInWater() ? 0.6F : landSpeed();
    }

    @Override
    protected boolean staysNearby() {
        return false;
    }

    @Override
    protected void think() {
        if (this.huntingCooldown > 0) this.huntingCooldown--;
        if (this.attackCooldown > 0) this.attackCooldown--;
        if (this.playDeadTicks > 0) {
            this.playDeadTicks = isInWater() ? this.playDeadTicks - 1 : 0;
            this.prey = null;
            this.hasGoal = false;
        }
        setPlayingDead(this.playDeadTicks > 0);
        if (this.playDeadTicks > 0) return;
        if (isInLove()) {
            stopHunting(false);
            if (seekPartner()) return;
        } else if (hunt()) return;
        if (followFeeder()) return;
        if (isChild() && followAdult()) return;
        if (this.hasGoal) return;
        if (!isInWater() && --this.waterSearchTicks <= 0) {
            this.waterSearchTicks = 20;
            if (findWater(6)) return;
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
        goTo(this.prey, huntingSpeed());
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

    @Override
    protected void breed(EntityAmphibian partner) {
        EntityAxolotl baby = createChild(partner);
        finishBreeding(partner);
        baby.setGrowingAge(-24000);
        baby.setLocationAndAngles(this.posX, this.posY, this.posZ, 0.0F, 0.0F);
        baby.func_110163_bv();
        this.worldObj.spawnEntityInWorld(baby);
    }

    @Override
    public EntityAxolotl createChild(EntityAgeable partner) {
        EntityAxolotl baby = new EntityAxolotl(this.worldObj);
        if (this.rand.nextInt(RARE_VARIANT_CHANCE) == 0) baby.setVariant(RARE_VARIANT);
        else baby.setVariant(
            this.rand.nextBoolean() || !(partner instanceof EntityAxolotl other) ? getVariant() : other.getVariant());
        return baby;
    }

    private boolean followAdult() {
        if (this.hasGoal || this.ticksExisted % 10 != 0) return false;
        EntityAmphibian adult = null;
        double nearest = 256.0D;
        for (EntityAmphibian other : nearby(16.0D)) {
            double distance = getDistanceSqToEntity(other);
            if (!other.isChild() && distance < nearest) {
                nearest = distance;
                adult = other;
            }
        }
        if (adult == null || nearest < 25.0D) return false;
        goTo(adult, huntingSpeed());
        return true;
    }

    // --- movement ----------------------------------------------------------------------------------------------------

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
}
