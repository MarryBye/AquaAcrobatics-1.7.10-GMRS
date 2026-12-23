package com.marrybye.oceansandcaves.common.entity.mob;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import com.marrybye.oceansandcaves.common.block.cave.BlockSpeleothem;
import com.marrybye.oceansandcaves.common.item.ItemSpawnEgg;

/**
 * The endermen of the biomes. Health, damage and temper are those of the vanilla enderman; a hit has an effect, and an
 * angry one leaves something behind where it teleports away.
 */
public abstract class BiomeEnderman extends EntityEnderman {

    private static final double TRACE_RADIUS = 3.0D;

    protected BiomeEnderman(World world) {
        super(world);
    }

    protected abstract void onHit(EntityLivingBase target, int difficulty);

    /** Colour of the cloud that stays behind, or -1 for none. */
    protected int traceColor() {
        return -1;
    }

    /** What the cloud does to a player in it. */
    protected void onTrace(EntityPlayer player) {}

    @Override
    public boolean attackEntityAsMob(Entity target) {
        boolean hit = super.attackEntityAsMob(target);
        if (hit && !this.worldObj.isRemote && target instanceof EntityLivingBase living) {
            onHit(living, this.worldObj.difficultySetting.getDifficultyId());
        }
        return hit;
    }

    @Override
    protected boolean teleportTo(double x, double y, double z) {
        double oldX = this.posX;
        double oldY = this.posY;
        double oldZ = this.posZ;
        if (!super.teleportTo(x, y, z)) return false;
        if (traceColor() >= 0 && this.entityToAttack != null && this.worldObj instanceof WorldServer world) {
            MobEffects.cloud(world, oldX, oldY, oldZ, TRACE_RADIUS * 0.7D, traceColor());
            AxisAlignedBB cloud = AxisAlignedBB.getBoundingBox(oldX, oldY, oldZ, oldX, oldY + 2.0D, oldZ)
                .expand(TRACE_RADIUS, 1.0D, TRACE_RADIUS);
            for (Object player : world.getEntitiesWithinAABB(EntityPlayer.class, cloud)) {
                onTrace((EntityPlayer) player);
            }
        }
        return true;
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return ItemSpawnEgg.of(this);
    }

    /** Desert: a cloud of sand that blinds. */
    public static class Sand extends BiomeEnderman {

        public Sand(World world) {
            super(world);
        }

        @Override
        protected int traceColor() {
            return 0xE2CB94;
        }

        @Override
        protected void onTrace(EntityPlayer player) {
            MobEffects.potion(player, Potion.blindness, 60, 0);
        }

        @Override
        protected void onHit(EntityLivingBase target, int difficulty) {
            MobEffects.potion(target, Potion.blindness, 20 + 20 * difficulty, 0);
        }
    }

    /** Swamp: does not fear water. */
    public static class Bog extends BiomeEnderman {

        public Bog(World world) {
            super(world);
        }

        @Override
        public boolean isWet() {
            return false;
        }

        @Override
        protected void onHit(EntityLivingBase target, int difficulty) {
            MobEffects.potion(target, Potion.moveSlowdown, 40 * difficulty, 1);
        }
    }

    /** Ice: frost. */
    public static class Frozen extends BiomeEnderman {

        public Frozen(World world) {
            super(world);
        }

        @Override
        protected int traceColor() {
            return 0xCBE6EF;
        }

        @Override
        protected void onTrace(EntityPlayer player) {
            MobEffects.freeze(player, 80);
        }

        @Override
        protected void onHit(EntityLivingBase target, int difficulty) {
            MobEffects.freeze(target, 60 + 40 * difficulty);
        }
    }

    /** Lush caves: spores. */
    public static class Blooming extends BiomeEnderman {

        public Blooming(World world) {
            super(world);
        }

        @Override
        protected int traceColor() {
            return 0xF08CC0;
        }

        @Override
        protected void onTrace(EntityPlayer player) {
            MobEffects.potion(player, Potion.poison, 40, 0);
        }

        @Override
        protected void onHit(EntityLivingBase target, int difficulty) {
            MobEffects.potion(target, Potion.poison, 40 * difficulty, 0);
        }
    }

    /** Hot caves: fire. */
    public static class Magma extends BiomeEnderman {

        public Magma(World world) {
            super(world);
            this.isImmuneToFire = true;
        }

        @Override
        protected void onHit(EntityLivingBase target, int difficulty) {
            target.setFire(1 + difficulty);
        }
    }

    /** Sulfur caves: gas and acid. */
    public static class Sulfur extends BiomeEnderman {

        public Sulfur(World world) {
            super(world);
        }

        @Override
        protected int traceColor() {
            return 0xD8D05A;
        }

        @Override
        protected void onTrace(EntityPlayer player) {
            MobEffects.potion(player, Potion.confusion, 120, 0);
        }

        @Override
        protected void onHit(EntityLivingBase target, int difficulty) {
            MobEffects.corrode(target, 2 * difficulty);
        }
    }

    /** Jungle: pulls its prey over with a vine. Rain does not get through its leaves, or it would never rest here. */
    public static class Vine extends BiomeEnderman {

        private static final int PULL_INTERVAL = 100;

        private int lastPull;

        public Vine(World world) {
            super(world);
        }

        @Override
        public boolean isWet() {
            return isInWater();
        }

        @Override
        public void onLivingUpdate() {
            super.onLivingUpdate();
            if (this.worldObj.isRemote || this.ticksExisted - this.lastPull < PULL_INTERVAL
                || !(this.entityToAttack instanceof EntityLivingBase target)) return;
            double distance = getDistanceToEntity(target);
            if (distance < 5.0D || distance > 16.0D || !canEntityBeSeen(target)) return;
            this.lastPull = this.ticksExisted;
            MobEffects.pull(target, this, 1.1D);
            this.worldObj.playSoundAtEntity(target, "dig.grass", 1.0F, 0.7F);
        }

        @Override
        protected void onHit(EntityLivingBase target, int difficulty) {
            MobEffects.potion(target, Potion.moveSlowdown, 20 * difficulty, 2);
        }
    }

    /** Mesa: changes places with whom it hits. */
    public static class Canyon extends BiomeEnderman {

        public Canyon(World world) {
            super(world);
        }

        @Override
        protected void onHit(EntityLivingBase target, int difficulty) {
            if (!target.isEntityAlive() || target.ridingEntity != null
                || target.riddenByEntity != null
                || this.ridingEntity != null
                || this.riddenByEntity != null) return;
            double x = this.posX;
            double y = this.boundingBox.minY;
            double z = this.posZ;
            AxisAlignedBB place = this.boundingBox
                .getOffsetBoundingBox(target.posX - x, target.boundingBox.minY - y, target.posZ - z);
            if (!this.worldObj.func_147461_a(place)
                .isEmpty()) return;
            setPositionAndUpdate(target.posX, target.boundingBox.minY, target.posZ);
            target.setPositionAndUpdate(x, y, z);
            this.worldObj.playSoundEffect(x, y, z, "mob.endermen.portal", 1.0F, 1.0F);
        }
    }

    /** Dripstone caves: the ceiling comes down with its fists. */
    public static class Dripstone extends BiomeEnderman {

        public Dripstone(World world) {
            super(world);
        }

        @Override
        protected void onHit(EntityLivingBase target, int difficulty) {
            MobEffects.potion(target, Potion.digSlowdown, 60 * difficulty, 0);
            if (this.worldObj.getGameRules()
                .getGameRuleBooleanValue("mobGriefing")) {
                BlockSpeleothem.shake(this.worldObj, target.posX, target.posY, target.posZ, 2);
            }
        }
    }
}
