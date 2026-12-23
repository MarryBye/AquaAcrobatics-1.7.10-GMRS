package com.marrybye.oceansandcaves.common.entity.mob;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IRangedAttackMob;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIArrowAttack;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import com.marrybye.oceansandcaves.common.block.ModBlocks;
import com.marrybye.oceansandcaves.common.item.ItemSpawnEgg;
import com.marrybye.oceansandcaves.common.item.ModItems;

/** The zombies of the biomes. */
public abstract class BiomeZombie extends EntityZombie {

    private boolean updating;

    protected BiomeZombie(World world) {
        super(world);
    }

    /** Extra effect of a hit. */
    protected abstract void onHit(EntityLivingBase target);

    /** Prefix of the own sounds, or null for the voice of the zombie. */
    protected String voice() {
        return null;
    }

    protected boolean burnsInDaylight() {
        return true;
    }

    /** Whether it turns into a zombie when it drowns. */
    public boolean convertsInWater() {
        return true;
    }

    public String getConversionSound() {
        return "oceansandcaves:entity.husk.converted_to_zombie";
    }

    /** These zombies have no villager form. */
    @Override
    public void setVillager(boolean villager) {}

    @Override
    public void onLivingUpdate() {
        this.updating = true;
        super.onLivingUpdate();
        this.updating = false;
        if (!this.worldObj.isRemote && isEntityAlive()) updateTrait();
    }

    protected void updateTrait() {}

    /** The only ways to catch fire during the update are the sun and real fire. */
    @Override
    public void setFire(int seconds) {
        if (this.updating && !burnsInDaylight() && !this.worldObj.func_147470_e(this.boundingBox)) return;
        super.setFire(seconds);
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        boolean hit = super.attackEntityAsMob(target);
        if (hit && target instanceof EntityLivingBase living) onHit(living);
        return hit;
    }

    protected int difficulty() {
        return this.worldObj.difficultySetting.getDifficultyId();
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

    /** 26.4 {@code Husk}. */
    public static class Husk extends BiomeZombie {

        public Husk(World world) {
            super(world);
        }

        @Override
        protected String voice() {
            return "oceansandcaves:entity.husk.";
        }

        @Override
        protected boolean burnsInDaylight() {
            return false;
        }

        @Override
        protected void onHit(EntityLivingBase target) {
            if (getHeldItem() == null) MobEffects.potion(target, Potion.hunger, 140 * difficulty(), 0);
        }
    }

    /** Swamp: heavy hands of mud, and mud or water heals it. */
    public static class Mired extends BiomeZombie {

        public Mired(World world) {
            super(world);
        }

        @Override
        public boolean convertsInWater() {
            return false;
        }

        @Override
        protected void onHit(EntityLivingBase target) {
            MobEffects.potion(target, Potion.moveSlowdown, 40 * difficulty(), 1);
        }

        @Override
        protected void updateTrait() {
            if (this.ticksExisted % 40 != 0 || getHealth() >= getMaxHealth()) return;
            int x = net.minecraft.util.MathHelper.floor_double(this.posX);
            int y = net.minecraft.util.MathHelper.floor_double(this.boundingBox.minY - 0.2D);
            int z = net.minecraft.util.MathHelper.floor_double(this.posZ);
            if (isInWater() || this.worldObj.getBlock(x, y, z) == ModBlocks.mud) heal(1.0F);
        }
    }

    /** 26.4 {@code Frostbite}: a quarter of them throws ice balls. Health stays that of a zombie, 26.4 gives it 24. */
    public static class Frostbite extends BiomeZombie implements IRangedAttackMob {

        private static final int MELEE_INTERVAL = 30;

        private boolean ranged;
        private int lastHit = -MELEE_INTERVAL;

        public Frostbite(World world) {
            super(world);
            float seconds = world == null || world.difficultySetting == null ? 1.0F : switch (world.difficultySetting) {
                case EASY -> 3.0F;
                case HARD -> 0.75F;
                default -> 1.0F;
            };
            float longest = seconds == 3.0F ? 3.0F : seconds * 2.0F;
            this.tasks.addTask(1, new ThrowIceBalls((int) (20.0F * seconds), (int) (20.0F * longest)));
        }

        @Override
        protected void applyEntityAttributes() {
            super.applyEntityAttributes();
            getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.21D);
        }

        @Override
        protected String voice() {
            return "oceansandcaves:entity.frostbite.";
        }

        @Override
        public String getConversionSound() {
            return "oceansandcaves:entity.frostbite.converted_to_zombie";
        }

        /** 26.4 gives it nothing but the ice ball. */
        @Override
        protected void addRandomArmor() {
            if (this.rand.nextFloat() > 0.75F) setCurrentItemOrArmor(0, new ItemStack(ModItems.iceBall));
        }

        @Override
        public boolean attackEntityAsMob(Entity target) {
            if (this.ticksExisted - this.lastHit < MELEE_INTERVAL) return false;
            this.lastHit = this.ticksExisted;
            return super.attackEntityAsMob(target);
        }

        @Override
        protected void onHit(EntityLivingBase target) {
            MobEffects.freeze(target, 60);
        }

        @Override
        protected void dropFewItems(boolean byPlayer, int looting) {
            super.dropFewItems(byPlayer, looting);
            int count = this.rand.nextInt(4 + looting);
            for (int i = 0; i < count; i++) dropItem(ModItems.iceBall, 1);
        }

        private boolean shouldThrow() {
            if (getHeldItem() == null || getHeldItem().getItem() != ModItems.iceBall) return false;
            EntityLivingBase target = getAttackTarget();
            if (target == null || !target.isEntityAlive()) return false;
            double distance = getDistanceSqToEntity(target);
            return distance <= 256.0D && distance >= (this.ranged ? 9.0D : 25.0D);
        }

        @Override
        public void attackEntityWithRangedAttack(EntityLivingBase target, float power) {
            EntityIceBall ball = new EntityIceBall(this.worldObj, this);
            double x = target.posX - this.posX;
            double y = target.boundingBox.minY + target.height / 3.0D - ball.posY;
            double z = target.posZ - this.posZ;
            double distance = Math.sqrt(x * x + z * z);
            ball.setThrowableHeading(x, y + distance * 0.12D, z, 1.6F, 14 - difficulty() * 4);
            this.worldObj.spawnEntityInWorld(ball);
            playSound(voice() + "throw", 1.0F, 0.4F / (this.rand.nextFloat() * 0.4F + 0.8F));
            swingItem();
        }

        private final class ThrowIceBalls extends EntityAIArrowAttack {

            ThrowIceBalls(int shortest, int longest) {
                super(Frostbite.this, 1.0D, shortest, longest, 16.0F);
            }

            @Override
            public boolean shouldExecute() {
                return shouldThrow() && super.shouldExecute();
            }

            @Override
            public boolean continueExecuting() {
                return shouldExecute();
            }

            @Override
            public void startExecuting() {
                super.startExecuting();
                Frostbite.this.ranged = true;
            }

            @Override
            public void resetTask() {
                super.resetTask();
                Frostbite.this.ranged = false;
            }
        }
    }

    /** Lush caves: poisonous, and bursts into spores. */
    public static class Overgrown extends BiomeZombie {

        public Overgrown(World world) {
            super(world);
        }

        @Override
        protected void onHit(EntityLivingBase target) {
            MobEffects.potion(target, Potion.poison, 40 * difficulty(), 0);
        }

        @Override
        public void onDeath(DamageSource source) {
            super.onDeath(source);
            if (!(this.worldObj instanceof WorldServer world)) return;
            MobEffects.cloud(world, this.posX, this.posY, this.posZ, 2.0D, 0x8FB03A);
            for (Object near : world
                .getEntitiesWithinAABB(EntityPlayer.class, this.boundingBox.expand(2.0D, 1.0D, 2.0D))) {
                MobEffects.potion((EntityPlayer) near, Potion.poison, 60, 0);
            }
        }
    }

    /** Hot caves: sets on fire, and water hurts it. */
    public static class Scorched extends BiomeZombie {

        public Scorched(World world) {
            super(world);
            this.isImmuneToFire = true;
        }

        @Override
        protected boolean burnsInDaylight() {
            return false;
        }

        @Override
        public boolean convertsInWater() {
            return false;
        }

        @Override
        protected void onHit(EntityLivingBase target) {
            target.setFire(2 * difficulty());
        }

        @Override
        protected void updateTrait() {
            if (this.ticksExisted % 10 == 0 && isWet()) attackEntityFrom(DamageSource.drown, 1.0F);
            if (this.ticksExisted % 8 == 0) MobEffects.particles(this, "smoke", 1, 0.0D);
        }
    }

    /** Sulfur caves: its acid eats armour. */
    public static class Corroded extends BiomeZombie {

        public Corroded(World world) {
            super(world);
        }

        @Override
        protected void onHit(EntityLivingBase target) {
            MobEffects.corrode(target, 2 * difficulty());
        }
    }

    /** Jungle: climbs walls, and its vines hold the prey. */
    public static class Entangled extends BiomeZombie {

        public Entangled(World world) {
            super(world);
        }

        @Override
        public boolean isOnLadder() {
            return super.isOnLadder() || !this.worldObj.isRemote && this.isCollidedHorizontally;
        }

        @Override
        protected void onHit(EntityLivingBase target) {
            MobEffects.potion(target, Potion.moveSlowdown, 20 * difficulty(), 3);
        }
    }

    /** Mesa: nothing moves it, and its hit throws far. */
    public static class Claybound extends BiomeZombie {

        public Claybound(World world) {
            super(world);
        }

        @Override
        protected void applyEntityAttributes() {
            super.applyEntityAttributes();
            getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1.0D);
        }

        @Override
        protected void onHit(EntityLivingBase target) {
            target.addVelocity(
                -Math.sin(Math.toRadians(this.rotationYaw)) * 0.8D,
                0.15D,
                Math.cos(Math.toRadians(this.rotationYaw)) * 0.8D);
            target.velocityChanged = true;
        }
    }

    /** Dripstone caves: arrows bounce off. */
    public static class Petrified extends BiomeZombie {

        public Petrified(World world) {
            super(world);
        }

        @Override
        public boolean attackEntityFrom(DamageSource source, float amount) {
            return !MobEffects.bounces(this, source) && super.attackEntityFrom(source, amount);
        }

        @Override
        protected void onHit(EntityLivingBase target) {
            MobEffects.potion(target, Potion.digSlowdown, 60 * difficulty(), 0);
        }
    }
}
