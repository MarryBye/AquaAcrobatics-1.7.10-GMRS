package com.marrybye.oceansandcaves.common.entity.mob;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIArrowAttack;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.item.ItemSpawnEgg;
import com.marrybye.oceansandcaves.mixins.early.minecraft.accessor.EntitySkeletonAccessor;

/** The skeletons of the biomes. Their arrows carry the effect that 26.4 gives by tipped arrows. */
public abstract class BiomeSkeleton extends EntitySkeleton {

    private boolean updating;

    protected BiomeSkeleton(World world) {
        super(world);
    }

    /** Effect of an arrow that hits. */
    protected abstract void onArrowHit(EntityLivingBase target);

    /** Called for every arrow before it flies. */
    protected void onShoot(EntityArrow arrow) {}

    protected String voice() {
        return null;
    }

    protected boolean burnsInDaylight() {
        return true;
    }

    /** 26.4: bogged and parched shoot 30 ticks slower than a skeleton. */
    protected void shootSlowly() {
        EntitySkeletonAccessor accessor = (EntitySkeletonAccessor) this;
        this.tasks.removeTask(accessor.aqua$getArrowAttack());
        accessor.aqua$setArrowAttack(new EntityAIArrowAttack(this, 1.0D, 50, 90, 15.0F));
        if (this.worldObj != null && !this.worldObj.isRemote) setCombatTask();
    }

    /** They never become wither skeletons. */
    @Override
    public void setSkeletonType(int type) {}

    @Override
    public void onLivingUpdate() {
        this.updating = true;
        super.onLivingUpdate();
        this.updating = false;
    }

    /** The only ways to catch fire during the update are the sun and real fire. */
    @Override
    public void setFire(int seconds) {
        if (this.updating && !burnsInDaylight() && !this.worldObj.func_147470_e(this.boundingBox)) return;
        super.setFire(seconds);
    }

    @Override
    protected String getLivingSound() {
        return voice() == null ? super.getLivingSound() : voice() + "ambient";
    }

    @Override
    protected String getHurtSound() {
        return voice() == null ? super.getHurtSound() : voice() + "hurt";
    }

    @Override
    protected String getDeathSound() {
        return voice() == null ? super.getDeathSound() : voice() + "death";
    }

    @Override
    protected void func_145780_a(int x, int y, int z, Block block) {
        if (voice() == null) super.func_145780_a(x, y, z, block);
        else playSound(voice() + "step", 0.15F, 1.0F);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return ItemSpawnEgg.of(this);
    }

    /** 26.4 {@code Parched}. */
    public static class Parched extends BiomeSkeleton {

        public Parched(World world) {
            super(world);
            shootSlowly();
        }

        @Override
        protected void applyEntityAttributes() {
            super.applyEntityAttributes();
            getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(16.0D);
        }

        @Override
        protected String voice() {
            return "oceansandcaves:entity.parched.";
        }

        @Override
        protected boolean burnsInDaylight() {
            return false;
        }

        @Override
        protected void onArrowHit(EntityLivingBase target) {
            MobEffects.potion(target, Potion.weakness, 600, 0);
        }
    }

    /** 26.4 {@code Bogged}. */
    public static class Bogged extends BiomeSkeleton {

        private static final int DATA_SHEARED = 20;

        public Bogged(World world) {
            super(world);
            shootSlowly();
        }

        @Override
        protected void entityInit() {
            super.entityInit();
            this.dataWatcher.addObject(DATA_SHEARED, (byte) 0);
        }

        @Override
        protected void applyEntityAttributes() {
            super.applyEntityAttributes();
            getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(16.0D);
        }

        @Override
        protected String voice() {
            return "oceansandcaves:entity.bogged.";
        }

        @Override
        protected void onArrowHit(EntityLivingBase target) {
            MobEffects.potion(target, Potion.poison, 100, 0);
        }

        public boolean isSheared() {
            return this.dataWatcher.getWatchableObjectByte(DATA_SHEARED) != 0;
        }

        @Override
        protected boolean interact(EntityPlayer player) {
            ItemStack held = player.getHeldItem();
            if (held == null || held.getItem() != Items.shears || isSheared() || !isEntityAlive()) {
                return super.interact(player);
            }
            if (!this.worldObj.isRemote) {
                this.dataWatcher.updateObject(DATA_SHEARED, (byte) 1);
                playSound(voice() + "shear", 1.0F, 1.0F);
                for (int i = 0; i < 2; i++) {
                    entityDropItem(
                        new ItemStack(this.rand.nextBoolean() ? Blocks.brown_mushroom : Blocks.red_mushroom),
                        this.height);
                }
                held.damageItem(1, player);
            }
            return true;
        }

        @Override
        public void writeEntityToNBT(NBTTagCompound tag) {
            super.writeEntityToNBT(tag);
            tag.setBoolean("sheared", isSheared());
        }

        @Override
        public void readEntityFromNBT(NBTTagCompound tag) {
            super.readEntityFromNBT(tag);
            this.dataWatcher.updateObject(DATA_SHEARED, (byte) (tag.getBoolean("sheared") ? 1 : 0));
        }
    }

    /** 26.4 {@code Stray}. */
    public static class Stray extends BiomeSkeleton {

        public Stray(World world) {
            super(world);
        }

        @Override
        protected String voice() {
            return "oceansandcaves:entity.stray.";
        }

        @Override
        protected void onArrowHit(EntityLivingBase target) {
            MobEffects.potion(target, Potion.moveSlowdown, 600, 0);
        }
    }

    /** Lush caves: poison. */
    public static class Sprouted extends BiomeSkeleton {

        public Sprouted(World world) {
            super(world);
        }

        @Override
        protected void onArrowHit(EntityLivingBase target) {
            MobEffects.potion(target, Potion.poison, 80, 0);
        }
    }

    /** Hot caves: burning arrows. */
    public static class Charred extends BiomeSkeleton {

        public Charred(World world) {
            super(world);
            this.isImmuneToFire = true;
        }

        @Override
        protected boolean burnsInDaylight() {
            return false;
        }

        @Override
        protected void onShoot(EntityArrow arrow) {
            arrow.setFire(100);
        }

        @Override
        protected void onArrowHit(EntityLivingBase target) {}
    }

    /** Sulfur caves: acid arrows. */
    public static class Caustic extends BiomeSkeleton {

        public Caustic(World world) {
            super(world);
        }

        @Override
        protected void onArrowHit(EntityLivingBase target) {
            MobEffects.corrode(target, 6);
        }
    }

    /** Jungle: a vine on the arrow pulls the prey to the skeleton. */
    public static class Vinebound extends BiomeSkeleton {

        private EntityLivingBase caught;

        public Vinebound(World world) {
            super(world);
        }

        /** Pulls a tick later: the knockback of the arrow follows after the hit. */
        @Override
        protected void onArrowHit(EntityLivingBase target) {
            this.caught = target;
        }

        @Override
        public void onLivingUpdate() {
            super.onLivingUpdate();
            if (this.caught == null || this.worldObj.isRemote) return;
            if (this.caught.isEntityAlive() && this.caught.worldObj == this.worldObj) {
                MobEffects.pull(this.caught, this, 0.9D);
            }
            this.caught = null;
        }
    }

    /** Mesa: heavy arrows. */
    public static class Drifter extends BiomeSkeleton {

        public Drifter(World world) {
            super(world);
        }

        @Override
        protected void onShoot(EntityArrow arrow) {
            arrow.setKnockbackStrength(2);
        }

        @Override
        protected void onArrowHit(EntityLivingBase target) {}
    }

    /** Dripstone caves: stiff arms. */
    public static class Calcified extends BiomeSkeleton {

        public Calcified(World world) {
            super(world);
        }

        @Override
        protected void onArrowHit(EntityLivingBase target) {
            MobEffects.potion(target, Potion.digSlowdown, 200, 0);
            MobEffects.potion(target, Potion.weakness, 100, 0);
        }
    }
}
