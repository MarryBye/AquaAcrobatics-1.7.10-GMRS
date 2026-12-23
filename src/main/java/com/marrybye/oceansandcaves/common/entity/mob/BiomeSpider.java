package com.marrybye.oceansandcaves.common.entity.mob;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.item.ItemSpawnEgg;

/** The spiders of the biomes: a vanilla spider with a bite of its own. */
public abstract class BiomeSpider extends EntitySpider {

    protected BiomeSpider(World world) {
        super(world);
    }

    protected abstract void onBite(EntityLivingBase target, int difficulty);

    @Override
    public boolean attackEntityAsMob(Entity target) {
        boolean hit = super.attackEntityAsMob(target);
        if (hit && target instanceof EntityLivingBase living) {
            onBite(living, this.worldObj.difficultySetting.getDifficultyId());
        }
        return hit;
    }

    /** One spider of a hundred carries a skeleton; it belongs to the same biome. */
    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        data = super.onSpawnWithEgg(data);
        if (this.riddenByEntity != null && this.riddenByEntity.getClass() == EntitySkeleton.class) {
            this.riddenByEntity.setDead();
            this.riddenByEntity.mountEntity(null);
            EntitySkeleton rider = BiomeMobSpawns.riderOf(this);
            rider.setLocationAndAngles(this.posX, this.posY, this.posZ, this.rotationYaw, 0.0F);
            rider.onSpawnWithEgg(null);
            this.worldObj.spawnEntityInWorld(rider);
            rider.mountEntity(this);
        }
        return data;
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return ItemSpawnEgg.of(this);
    }

    /** Desert: sand in the eyes. */
    public static class Dune extends BiomeSpider {

        public Dune(World world) {
            super(world);
        }

        @Override
        protected void onBite(EntityLivingBase target, int difficulty) {
            MobEffects.potion(target, Potion.blindness, 20 + 20 * difficulty, 0);
        }
    }

    /** Swamp: slows its prey and is quick in water. */
    public static class Marsh extends BiomeSpider {

        public Marsh(World world) {
            super(world);
        }

        @Override
        protected void onBite(EntityLivingBase target, int difficulty) {
            MobEffects.potion(target, Potion.moveSlowdown, 40 * difficulty, 0);
        }

        @Override
        public void moveEntityWithHeading(float strafe, float forward) {
            boolean swims = isInWater();
            super.moveEntityWithHeading(strafe, forward);
            if (swims && !this.worldObj.isRemote && Math.abs(this.motionX) + Math.abs(this.motionZ) < 0.35D) {
                this.motionX *= 1.12D;
                this.motionZ *= 1.12D;
            }
        }
    }

    /** Ice: cold to the bone. */
    public static class Frost extends BiomeSpider {

        public Frost(World world) {
            super(world);
        }

        @Override
        protected void onBite(EntityLivingBase target, int difficulty) {
            MobEffects.freeze(target, 40 + 20 * difficulty);
        }
    }

    /** Lush caves: poison. */
    public static class Moss extends BiomeSpider {

        public Moss(World world) {
            super(world);
        }

        @Override
        protected void onBite(EntityLivingBase target, int difficulty) {
            MobEffects.potion(target, Potion.poison, 40 * difficulty, 0);
        }
    }

    /** Hot caves: fire. */
    public static class Ember extends BiomeSpider {

        public Ember(World world) {
            super(world);
            this.isImmuneToFire = true;
        }

        @Override
        protected void onBite(EntityLivingBase target, int difficulty) {
            target.setFire(1 + difficulty);
        }
    }

    /** Sulfur caves: eats armour. */
    public static class Acid extends BiomeSpider {

        public Acid(World world) {
            super(world);
        }

        @Override
        protected void onBite(EntityLivingBase target, int difficulty) {
            MobEffects.corrode(target, 1 + difficulty);
        }
    }

    /** Jungle: jumps at its prey from afar. */
    public static class Vine extends BiomeSpider {

        private static final int LEAP_INTERVAL = 60;

        private int lastLeap = -LEAP_INTERVAL;

        public Vine(World world) {
            super(world);
        }

        @Override
        protected void onBite(EntityLivingBase target, int difficulty) {
            MobEffects.potion(target, Potion.moveSlowdown, 30 * difficulty, 1);
        }

        @Override
        public void onLivingUpdate() {
            super.onLivingUpdate();
            Entity target = this.entityToAttack;
            if (this.worldObj.isRemote || target == null
                || !this.onGround
                || this.ticksExisted - this.lastLeap < LEAP_INTERVAL) return;
            double x = target.posX - this.posX;
            double z = target.posZ - this.posZ;
            double distance = Math.sqrt(x * x + z * z);
            if (distance < 4.0D || distance > 10.0D || !canEntityBeSeen(target)) return;
            this.lastLeap = this.ticksExisted;
            this.motionX = x / distance * 1.1D;
            this.motionY = 0.5D;
            this.motionZ = z / distance * 1.1D;
        }
    }

    /** Mesa: dust in the joints. */
    public static class Canyon extends BiomeSpider {

        public Canyon(World world) {
            super(world);
        }

        @Override
        protected void onBite(EntityLivingBase target, int difficulty) {
            MobEffects.potion(target, Potion.digSlowdown, 60 * difficulty, 1);
        }
    }

    /** Dripstone caves: arrows bounce off. */
    public static class Dripstone extends BiomeSpider {

        public Dripstone(World world) {
            super(world);
        }

        @Override
        public boolean attackEntityFrom(DamageSource source, float amount) {
            return !MobEffects.bounces(this, source) && super.attackEntityFrom(source, amount);
        }

        @Override
        protected void onBite(EntityLivingBase target, int difficulty) {
            MobEffects.potion(target, Potion.weakness, 40 * difficulty, 0);
        }
    }
}
