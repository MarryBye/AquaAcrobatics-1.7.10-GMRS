package com.marrybye.oceansandcaves.common.entity;

import net.minecraft.block.Block;
import net.minecraft.block.BlockSand;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.block.ModBlocks;
import com.marrybye.oceansandcaves.common.item.ModItems;

/**
 * Turtle of 26.4: it swims, comes back to its home beach and buries its eggs there. Unlike in 26.4 it also comes ashore
 * without eggs to lie in the sun, so that the beaches are not empty.
 */
public class EntityTurtle extends EntityAmphibian {

    private static final int DATA_FLAGS = 20;
    private static final int HAS_EGG = 1;
    private static final int LAYING = 2;

    private static final float CHILD_SCALE = 0.3F;
    private static final int LAYING_TICKS = 200;
    private static final int PANIC_TICKS = 100;
    /** After this time without reaching the home beach every other sand is good enough. */
    private static final int MAX_WAY_HOME = 2400;
    private static final int MIN_ASHORE = 1200;
    private static final int MIN_AT_SEA = 2400;
    private static final double HOME_RANGE = 4.0D;

    private int homeX;
    private int homeY;
    private int homeZ;
    private boolean hasHome;
    private boolean ashore = true;
    private int moodTicks;
    private int wayHomeTicks;
    private int layingTicks;
    private int panicTicks;
    private int idleTicks;
    private boolean wasChild;

    public EntityTurtle(World world) {
        super(world);
        setSize(1.2F, 0.4F);
        this.moodTicks = MIN_ASHORE + this.rand.nextInt(MIN_ASHORE);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(DATA_FLAGS, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(30.0D);
    }

    private boolean hasState(int flag) {
        return (this.dataWatcher.getWatchableObjectByte(DATA_FLAGS) & flag) != 0;
    }

    private void setState(int flag, boolean on) {
        int flags = this.dataWatcher.getWatchableObjectByte(DATA_FLAGS);
        this.dataWatcher.updateObject(DATA_FLAGS, (byte) (on ? flags | flag : flags & ~flag));
    }

    public boolean hasEgg() {
        return hasState(HAS_EGG);
    }

    public boolean isLaying() {
        return hasState(LAYING);
    }

    public void setHome(int x, int y, int z) {
        this.homeX = x;
        this.homeY = y;
        this.homeZ = z;
        this.hasHome = true;
    }

    private void setHomeHere() {
        setHome(
            MathHelper.floor_double(this.posX),
            MathHelper.floor_double(this.boundingBox.minY + 0.01D),
            MathHelper.floor_double(this.posZ));
    }

    public static boolean isSand(World world, int x, int y, int z) {
        return world.getBlock(x, y, z) instanceof BlockSand;
    }

    // --- saved data --------------------------------------------------------------------------------------------------

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        if (this.hasHome) tag.setIntArray("Home", new int[] { this.homeX, this.homeY, this.homeZ });
        tag.setBoolean("HasEgg", hasEgg());
        tag.setBoolean("Ashore", this.ashore);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        int[] home = tag.getIntArray("Home");
        if (home.length == 3) setHome(home[0], home[1], home[2]);
        setState(HAS_EGG, tag.getBoolean("HasEgg"));
        this.ashore = !tag.hasKey("Ashore") || tag.getBoolean("Ashore");
    }

    // --- growing up --------------------------------------------------------------------------------------------------

    @Override
    public void setScaleForAge(boolean child) {
        setScale(child ? CHILD_SCALE : 1.0F);
    }

    /** 26.4: a scute falls off when a young turtle is grown up. */
    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (this.worldObj.isRemote) return;
        if (this.wasChild && !isChild()
            && this.worldObj.getGameRules()
                .getGameRuleBooleanValue("doMobLoot"))
            dropItem(ModItems.turtleScute, 1);
        this.wasChild = isChild();
    }

    // --- brain -------------------------------------------------------------------------------------------------------

    @Override
    protected float landSpeed() {
        return isChild() || this.panicTicks > 0 ? 0.42F : 0.26F;
    }

    @Override
    protected float swimSpeed() {
        return this.panicTicks > 0 ? 0.5F : isChild() ? 0.25F : 0.35F;
    }

    @Override
    protected void think() {
        if (!this.hasHome) setHomeHere();
        if (this.panicTicks > 0) this.panicTicks--;
        if (hasEgg()) {
            bringEggsHome();
            return;
        }
        if (this.panicTicks > 0 && !isInWater() && !this.hasGoal && findWater(7)) return;
        if (isInLove() && seekPartner()) return;
        if (followFeeder()) return;
        if (--this.moodTicks <= 0) {
            this.ashore = !this.ashore && !isChild();
            int least = this.ashore ? MIN_ASHORE : MIN_AT_SEA;
            this.moodTicks = least + this.rand.nextInt(least);
            this.hasGoal = false;
        }
        if (isChild()) this.ashore = false;
        if (this.hasGoal) return;
        if (this.ashore && isInWater()) {
            if (isAtHome()) wander();
            else stepHome();
        } else if (!this.ashore && !isInWater() && this.ticksExisted % 20 == 0 && findWater(16)) {
            return;
        } else if (--this.idleTicks <= 0) {
            this.idleTicks = isInWater() ? 5 + this.rand.nextInt(40) : 60 + this.rand.nextInt(200);
            wander();
        }
    }

    private double distanceToHome() {
        double x = this.homeX + 0.5D - this.posX;
        double z = this.homeZ + 0.5D - this.posZ;
        return Math.sqrt(x * x + z * z);
    }

    private boolean isAtHome() {
        return distanceToHome() < HOME_RANGE;
    }

    /** A piece of the way home. An obstacle makes it try other directions. */
    private void stepHome() {
        double distance = distanceToHome();
        double straight = Math.atan2(this.homeZ + 0.5D - this.posZ, this.homeX + 0.5D - this.posX);
        double step = Math.min(distance, 10.0D);
        for (int attempt = 0; attempt < 8; attempt++) {
            double angle = straight + (this.rand.nextDouble() - 0.5D) * attempt * 0.7D;
            double x = this.posX + Math.cos(angle) * step;
            double z = this.posZ + Math.sin(angle) * step;
            double y = distance < 16.0D ? this.homeY + 0.2D
                : this.posY + MathHelper.clamp_double(this.homeY - 1.0D - this.posY, -2.0D, 2.0D);
            if (isInWater() && attempt < 7 && !canReach(x, y + 0.5D, z)) continue;
            setGoal(x, y, z, speed(), 100);
            return;
        }
    }

    private void bringEggsHome() {
        if (isLaying()) {
            layEggs();
            return;
        }
        this.wayHomeTicks++;
        int x = MathHelper.floor_double(this.posX);
        int y = MathHelper.floor_double(this.boundingBox.minY + 0.01D);
        int z = MathHelper.floor_double(this.posZ);
        boolean lost = this.wayHomeTicks > MAX_WAY_HOME;
        if ((lost || isAtHome()) && canLayAt(x, y, z)) {
            this.hasGoal = false;
            this.layingTicks = 0;
            setState(LAYING, true);
            return;
        }
        if (this.hasGoal) return;
        if ((lost || isAtHome()) && goToSand(x, y, z)) return;
        if (!isAtHome() && !lost) stepHome();
        else wander();
    }

    private boolean canLayAt(int x, int y, int z) {
        return !isInWater() && isStanding() && this.worldObj.isAirBlock(x, y, z) && isSand(this.worldObj, x, y - 1, z);
    }

    private boolean goToSand(int x, int y, int z) {
        for (int i = 0; i < 40; i++) {
            int px = x + this.rand.nextInt(17) - 8;
            int py = y + this.rand.nextInt(5) - 2;
            int pz = z + this.rand.nextInt(17) - 8;
            if (!this.worldObj.isAirBlock(px, py, pz) || !isSand(this.worldObj, px, py - 1, pz)) continue;
            setGoal(px + 0.5D, py, pz + 0.5D, speed(), 160);
            return true;
        }
        return false;
    }

    private void layEggs() {
        int x = MathHelper.floor_double(this.posX);
        int y = MathHelper.floor_double(this.boundingBox.minY + 0.01D);
        int z = MathHelper.floor_double(this.posZ);
        this.hasGoal = false;
        if (!canLayAt(x, y, z)) {
            setState(LAYING, false);
            return;
        }
        if (++this.layingTicks % 5 == 0) {
            Block sand = this.worldObj.getBlock(x, y - 1, z);
            this.worldObj.playAuxSFX(
                2001,
                x,
                y - 1,
                z,
                Block.getIdFromBlock(sand) + (this.worldObj.getBlockMetadata(x, y - 1, z) << 12));
        }
        if (this.layingTicks < LAYING_TICKS) return;
        playSound("oceansandcaves:entity.turtle.lay_egg", 0.3F, 0.9F + this.rand.nextFloat() * 0.2F);
        this.worldObj.setBlock(x, y, z, ModBlocks.turtleEgg, this.rand.nextInt(4), 3);
        setState(LAYING, false);
        setState(HAS_EGG, false);
        this.wayHomeTicks = 0;
    }

    // --- breeding ----------------------------------------------------------------------------------------------------

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return stack != null && stack.getItem() == ModItems.seagrass && !hasEgg();
    }

    @Override
    protected void breed(EntityAmphibian partner) {
        finishBreeding(partner);
        setState(HAS_EGG, true);
        this.wayHomeTicks = 0;
    }

    @Override
    public EntityAgeable createChild(EntityAgeable partner) {
        return new EntityTurtle(this.worldObj);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        return feedChild(player) || super.interact(player);
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setHomeHere();
        return super.onSpawnWithEgg(data);
    }

    // --- damage and sounds -------------------------------------------------------------------------------------------

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        boolean hurt = super.attackEntityFrom(source, amount);
        if (hurt && !this.worldObj.isRemote) {
            this.panicTicks = PANIC_TICKS;
            this.hasGoal = false;
            this.idleTicks = 0;
            setState(LAYING, false);
        }
        return hurt;
    }

    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        int count = this.rand.nextInt(3) + this.rand.nextInt(looting + 1);
        for (int i = 0; i < count; i++) dropItem(ModItems.seagrass, 1);
    }

    @Override
    protected Item getDropItem() {
        return ModItems.seagrass;
    }

    @Override
    public int getTalkInterval() {
        return 200;
    }

    @Override
    protected String getLivingSound() {
        return isInWater() || isChild() ? null : "oceansandcaves:entity.turtle.ambient_land";
    }

    @Override
    protected String getHurtSound() {
        return "oceansandcaves:entity.turtle.hurt" + (isChild() ? "_baby" : "");
    }

    @Override
    protected String getDeathSound() {
        return "oceansandcaves:entity.turtle.death" + (isChild() ? "_baby" : "");
    }

    @Override
    protected String getSwimSound() {
        return "oceansandcaves:entity.turtle.swim";
    }

    @Override
    protected void func_145780_a(int x, int y, int z, Block block) {
        playSound("oceansandcaves:entity.turtle.shamble" + (isChild() ? "_baby" : ""), 0.15F, 1.0F);
    }
}
