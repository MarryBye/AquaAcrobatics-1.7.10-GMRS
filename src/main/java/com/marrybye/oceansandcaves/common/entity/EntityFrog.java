package com.marrybye.oceansandcaves.common.entity;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.block.BlockFrogspawn;
import com.marrybye.oceansandcaves.common.block.ModBlocks;

/**
 * Frog of 26.4: it croaks, jumps far, catches small slimes with its tongue and lays its spawn on water. It has no young
 * of its own kind, those are the {@link EntityTadpole tadpoles}.
 */
public class EntityFrog extends EntityAmphibian {

    public static final int STANDING = 0;
    public static final int JUMPING = 1;
    public static final int CROAKING = 2;
    public static final int TONGUE = 3;

    private static final int DATA_POSE = 20;
    private static final int DATA_PREY = 21;

    private static final int CROAK_TICKS = 60;
    private static final int TONGUE_TICKS = 10;
    private static final int BITE_TICK = 6;
    private static final double TONGUE_RANGE = 1.75D;
    private static final double SIGHT = 10.0D;
    private static final float ATTACK_DAMAGE = 10.0F;
    /** 26.4 {@code FrogAi.TIME_BETWEEN_LONG_JUMPS}. */
    private static final int JUMP_INTERVAL = 100;
    private static final double JUMP_SPEED = 0.5D;
    /** How far a jump of this height carries at a speed of one, with the drag of the air. */
    private static final double JUMP_REACH = 5.0D;
    private static final int FALL_REDUCTION = 5;

    private boolean pregnant;
    private int poseTicks;
    private int jumpTicks;
    private int idleTicks;
    private int swimTicks;
    private int chaseTicks;
    private int panicTicks;
    private EntitySlime prey;

    /** Client: the tick in which the shown pose began. */
    private int shownPose;
    private int poseStart;

    public EntityFrog(World world) {
        super(world);
        setSize(0.5F, 0.5F);
        this.jumpTicks = JUMP_INTERVAL + this.rand.nextInt(JUMP_INTERVAL);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(DATA_POSE, (byte) STANDING);
        this.dataWatcher.addObject(DATA_PREY, 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(10.0D);
    }

    public int getPose() {
        return this.dataWatcher.getWatchableObjectByte(DATA_POSE);
    }

    private void setPose(int pose) {
        this.dataWatcher.updateObject(DATA_POSE, (byte) pose);
        this.poseTicks = 0;
    }

    /** Client: ticks since the pose began. */
    public float getPoseAge(float partialTicks) {
        return this.ticksExisted - this.poseStart + partialTicks;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.worldObj.isRemote && this.shownPose != getPose()) {
            this.shownPose = getPose();
            this.poseStart = this.ticksExisted;
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("Pregnant", this.pregnant);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        this.pregnant = tag.getBoolean("Pregnant");
    }

    // --- brain -------------------------------------------------------------------------------------------------------

    @Override
    protected float landSpeed() {
        return this.panicTicks > 0 ? 0.4F : 0.2F;
    }

    @Override
    protected float swimSpeed() {
        return this.panicTicks > 0 ? 0.6F : 0.4F;
    }

    @Override
    protected void think() {
        this.poseTicks++;
        if (this.panicTicks > 0) this.panicTicks--;
        if (this.jumpTicks > 0) this.jumpTicks--;
        this.swimTicks = isInWater() ? this.swimTicks + 1 : 0;
        switch (getPose()) {
            case JUMPING:
                this.hasGoal = false;
                if (this.poseTicks > 2 && (this.onGround || isInWater()) || this.poseTicks > 60) setPose(STANDING);
                return;
            case CROAKING:
                this.hasGoal = false;
                if (this.poseTicks >= CROAK_TICKS || isInWater() || this.panicTicks > 0) setPose(STANDING);
                return;
            case TONGUE:
                this.hasGoal = false;
                catchPrey();
                return;
            default:
        }
        if (hunt()) return;
        if (isInLove() && seekPartner()) return;
        if (followFeeder()) return;
        if (this.pregnant && this.ticksExisted % 20 == 0 && laySpawn()) return;
        if (this.jumpTicks <= 0 && !isInWater() && this.onGround && this.rand.nextInt(10) == 0) {
            this.jumpTicks = JUMP_INTERVAL + this.rand.nextInt(JUMP_INTERVAL / 2);
            if (jumpFar()) return;
        }
        if (this.hasGoal) return;
        if (this.swimTicks > 200 && this.ticksExisted % 20 == 0 && findLand(8)) return;
        if (--this.idleTicks > 0) return;
        this.idleTicks = 20 + this.rand.nextInt(60);
        if (isInWater()) wander();
        else if (this.rand.nextInt(3) == 0) croak();
        else if (this.rand.nextInt(8) != 0 || !findWater(8)) wander();
    }

    @Override
    protected float limbSwingPerBlock() {
        return getPose() == JUMPING ? 0.0F : 25.0F;
    }

    private void croak() {
        setPose(CROAKING);
        playSound("oceansandcaves:entity.frog.ambient", 1.0F, getSoundPitch());
    }

    private boolean findLand(int radius) {
        int x = MathHelper.floor_double(this.posX);
        int y = MathHelper.floor_double(this.posY);
        int z = MathHelper.floor_double(this.posZ);
        for (int i = 0; i < 60; i++) {
            int px = x + this.rand.nextInt(2 * radius + 1) - radius;
            int py = y + this.rand.nextInt(5) - 1;
            int pz = z + this.rand.nextInt(2 * radius + 1) - radius;
            if (!isPerch(px, py, pz) || !canReach(px + 0.5D, py + 0.5D, pz + 0.5D)) continue;
            setGoal(px + 0.5D, py + 0.2D, pz + 0.5D, swimSpeed(), 160);
            return true;
        }
        return false;
    }

    /** Air above a solid top or a lily pad. */
    private boolean isPerch(int x, int y, int z) {
        return this.worldObj.blockExists(x, y, z) && this.worldObj.isAirBlock(x, y, z)
            && (World.doesBlockHaveSolidTopSurface(this.worldObj, x, y - 1, z)
                || this.worldObj.getBlock(x, y - 1, z) == net.minecraft.init.Blocks.waterlily);
    }

    /** 26.4 {@code LongJumpToPreferredBlock}: up to four blocks wide and two high. */
    private boolean jumpFar() {
        int x = MathHelper.floor_double(this.posX);
        int y = MathHelper.floor_double(this.boundingBox.minY + 0.01D);
        int z = MathHelper.floor_double(this.posZ);
        for (int i = 0; i < 20; i++) {
            int px = x + this.rand.nextInt(9) - 4;
            int py = y + this.rand.nextInt(4) - 2;
            int pz = z + this.rand.nextInt(9) - 4;
            double dx = px + 0.5D - this.posX;
            double dz = pz + 0.5D - this.posZ;
            double distance = Math.sqrt(dx * dx + dz * dz);
            if (distance < 1.5D || distance > 4.5D || !isPerch(px, py, pz)) continue;
            if (!canReach(px + 0.5D, py + 1.0D, pz + 0.5D)) continue;
            this.motionX = dx / JUMP_REACH;
            this.motionY = JUMP_SPEED + Math.max(0, py - y) * 0.1D;
            this.motionZ = dz / JUMP_REACH;
            this.isAirBorne = true;
            this.rotationYaw = (float) (Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F;
            this.renderYawOffset = this.rotationYaw;
            this.rotationYawHead = this.rotationYaw;
            this.hasGoal = false;
            setPose(JUMPING);
            playSound("oceansandcaves:entity.frog.long_jump", 1.0F, getSoundPitch());
            return true;
        }
        return false;
    }

    // --- food --------------------------------------------------------------------------------------------------------

    /** Small slimes of every kind; magma cubes are too hot. */
    private boolean isPrey(EntitySlime slime) {
        return slime.isEntityAlive() && slime.getSlimeSize() == 1
            && !(slime instanceof EntityMagmaCube)
            && getDistanceToEntity(slime) < SIGHT
            && canEntityBeSeen(slime);
    }

    private boolean hunt() {
        if (this.prey == null) {
            if ((this.ticksExisted + getEntityId()) % 20 != 0) return false;
            @SuppressWarnings("unchecked")
            List<EntitySlime> around = this.worldObj
                .getEntitiesWithinAABB(EntitySlime.class, this.boundingBox.expand(SIGHT, 4.0D, SIGHT));
            for (EntitySlime slime : around) {
                if (isPrey(slime)
                    && (this.prey == null || getDistanceSqToEntity(slime) < getDistanceSqToEntity(this.prey)))
                    this.prey = slime;
            }
            this.chaseTicks = 0;
            if (this.prey == null) return false;
        }
        if (++this.chaseTicks > 200 || !isPrey(this.prey)) {
            this.prey = null;
            return false;
        }
        if (getDistanceToEntity(this.prey) >= TONGUE_RANGE) {
            goTo(this.prey, speed() * 1.5F);
            return true;
        }
        faceEntity(this.prey, 360.0F, 360.0F);
        this.renderYawOffset = this.rotationYaw;
        this.rotationYawHead = this.rotationYaw;
        this.dataWatcher.updateObject(DATA_PREY, this.prey.getEntityId());
        setPose(TONGUE);
        playSound("oceansandcaves:entity.frog.tongue", 1.0F, 1.0F);
        double pull = 0.4D / Math.max(0.5D, getDistanceToEntity(this.prey));
        this.prey.motionX += (this.posX - this.prey.posX) * pull;
        this.prey.motionZ += (this.posZ - this.prey.posZ) * pull;
        return true;
    }

    private void catchPrey() {
        if (this.poseTicks == BITE_TICK && this.prey != null && this.prey.isEntityAlive()) {
            playSound("oceansandcaves:entity.frog.eat", 1.0F, 1.0F);
            this.prey.attackEntityFrom(DamageSource.causeMobDamage(this), ATTACK_DAMAGE);
        }
        if (this.poseTicks < TONGUE_TICKS) return;
        this.prey = null;
        setPose(STANDING);
    }

    // --- breeding ----------------------------------------------------------------------------------------------------

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return stack != null && stack.getItem() == Items.slime_ball && !this.pregnant;
    }

    @Override
    protected void breed(EntityAmphibian partner) {
        finishBreeding(partner);
        this.pregnant = true;
    }

    /** Goes to the nearest water and lays the spawn on it. */
    private boolean laySpawn() {
        int x = MathHelper.floor_double(this.posX);
        int y = MathHelper.floor_double(this.posY);
        int z = MathHelper.floor_double(this.posZ);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    if (!BlockFrogspawn.canStayAt(this.worldObj, x + dx, y + dy, z + dz)
                        || !this.worldObj.isAirBlock(x + dx, y + dy, z + dz)) continue;
                    this.worldObj.setBlock(x + dx, y + dy, z + dz, ModBlocks.frogspawn);
                    playSound("oceansandcaves:entity.frog.lay_spawn", 1.0F, 1.0F);
                    this.pregnant = false;
                    return true;
                }
            }
        }
        return !this.hasGoal && findWater(10);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable partner) {
        return null;
    }

    // --- damage and sounds -------------------------------------------------------------------------------------------

    @Override
    protected void fall(float distance) {
        super.fall(distance - FALL_REDUCTION);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        boolean hurt = super.attackEntityFrom(source, amount);
        if (hurt && !this.worldObj.isRemote) {
            this.panicTicks = 100;
            this.hasGoal = false;
            this.idleTicks = 0;
        }
        return hurt;
    }

    @Override
    protected Item getDropItem() {
        return null;
    }

    /** Croaking has its own time. */
    @Override
    protected String getLivingSound() {
        return null;
    }

    @Override
    protected String getHurtSound() {
        return "oceansandcaves:entity.frog.hurt";
    }

    @Override
    protected String getDeathSound() {
        return "oceansandcaves:entity.frog.death";
    }

    @Override
    protected void func_145780_a(int x, int y, int z, Block block) {
        playSound("oceansandcaves:entity.frog.step", 0.15F, 1.0F);
    }
}
