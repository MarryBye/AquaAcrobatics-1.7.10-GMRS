package com.marrybye.oceansandcaves.common.entity;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.item.ItemFishBucket;
import com.marrybye.oceansandcaves.common.item.ItemTadpoleBucket;

/** Tadpole of 26.4: lives in water only and turns into a frog of the place where it grows up. */
public class EntityTadpole extends EntityAmphibian {

    private static final int GROWING_TICKS = 24000;
    private static final int MAX_DRY_TICKS = 300;

    private int dryTicks;
    private int idleTicks;

    public EntityTadpole(World world) {
        super(world);
        setSize(0.4F, 0.3F);
        if (!world.isRemote) setGrowingAge(-GROWING_TICKS);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(6.0D);
    }

    /** It is always young. */
    @Override
    public void setScaleForAge(boolean child) {}

    @Override
    protected float swimSpeed() {
        return 0.35F;
    }

    @Override
    protected void think() {
        if (getGrowingAge() >= 0) {
            growUp();
            return;
        }
        if (!isInWater()) {
            this.hasGoal = false;
            flop();
            return;
        }
        this.dryTicks = 0;
        if (followFeeder() || this.hasGoal || --this.idleTicks > 0) return;
        this.idleTicks = this.rand.nextInt(30);
        wander();
    }

    /** Like a fish on land. */
    private void flop() {
        if (++this.dryTicks > MAX_DRY_TICKS && this.dryTicks % 20 == 0) attackEntityFrom(DamageSource.drown, 2.0F);
        if (!this.onGround || !this.isCollidedVertically) return;
        this.motionX += (this.rand.nextFloat() * 2.0F - 1.0F) * 0.05D;
        this.motionY += 0.4D;
        this.motionZ += (this.rand.nextFloat() * 2.0F - 1.0F) * 0.05D;
        this.isAirBorne = true;
        playSound("oceansandcaves:entity.tropical_fish.flop", 0.3F, 1.5F);
    }

    private void growUp() {
        EntityFrog frog = new EntityFrog(this.worldObj);
        frog.setLocationAndAngles(this.posX, this.posY, this.posZ, this.rotationYaw, 0.0F);
        // Only those that belong to somebody, or the swamps would fill up.
        if (isNoDespawnRequired()) frog.func_110163_bv();
        if (hasCustomNameTag()) frog.setCustomNameTag(getCustomNameTag());
        playSound("oceansandcaves:entity.tadpole.grow_up", 0.15F, 1.0F);
        setDead();
        this.worldObj.spawnEntityInWorld(frog);
    }

    // --- players -----------------------------------------------------------------------------------------------------

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return stack != null && stack.getItem() == Items.slime_ball;
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack held = player.getCurrentEquippedItem();
        if (held != null && held.getItem() == Items.water_bucket && isEntityAlive()) {
            if (!this.worldObj.isRemote) {
                playSound("oceansandcaves:item.bucket.fill_tadpole", 1.0F, 1.0F);
                ItemFishBucket.giveFilled(player, held, ItemTadpoleBucket.fill(this));
                setDead();
            }
            return true;
        }
        return feedChild(player) || super.interact(player);
    }

    public void writeBucketData(NBTTagCompound tag) {
        tag.setInteger("Age", getGrowingAge());
        tag.setFloat("Health", getHealth());
        tag.setByte("Look", (byte) EntityLooks.get(this));
        if (hasCustomNameTag()) tag.setString("CustomName", getCustomNameTag());
    }

    public void readBucketData(NBTTagCompound tag) {
        setGrowingAge(tag.getInteger("Age"));
        setHealth(tag.getFloat("Health"));
        EntityLooks.set(this, tag.getByte("Look"));
        if (tag.hasKey("CustomName")) setCustomNameTag(tag.getString("CustomName"));
    }

    @Override
    protected void breed(EntityAmphibian partner) {}

    @Override
    public EntityAgeable createChild(EntityAgeable partner) {
        return null;
    }

    // --- drops and sounds --------------------------------------------------------------------------------------------

    @Override
    protected Item getDropItem() {
        return null;
    }

    @Override
    protected String getLivingSound() {
        return null;
    }

    @Override
    protected String getHurtSound() {
        return "oceansandcaves:entity.tadpole.hurt";
    }

    @Override
    protected String getDeathSound() {
        return "oceansandcaves:entity.tadpole.death";
    }
}
