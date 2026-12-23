package com.marrybye.oceansandcaves.common.entity.mob;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import com.marrybye.oceansandcaves.common.block.cave.CaveBlocks;
import com.marrybye.oceansandcaves.common.entity.EntityLooks;
import com.marrybye.oceansandcaves.common.item.ItemSpawnEgg;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The slimes of the biomes: sizes, health and damage of the vanilla slime, and a touch of their own. Unlike the vanilla
 * slime they need no slime chunk, only darkness. The smallest ones are harmless.
 */
public abstract class BiomeSlime extends EntitySlime {

    /** The spawn lists hold as many slimes as zombies. One of this many draws gets through. */
    private static final int RARITY = 4;

    protected BiomeSlime(World world) {
        super(world);
    }

    protected abstract void onTouch(EntityLivingBase target, int difficulty);

    /** The block whose crumbs fly around when it lands. */
    protected abstract Block crumbs();

    protected int crumbsMeta() {
        return 0;
    }

    @Override
    protected abstract BiomeSlime createInstance();

    final BiomeSlime sameLook(BiomeSlime part) {
        EntityLooks.set(part, EntityLooks.get(this));
        return part;
    }

    @Override
    protected String getSlimeParticle() {
        return "blockcrack_" + Block.getIdFromBlock(crumbs()) + "_" + crumbsMeta();
    }

    /** The same as in {@code EntitySlime}, which does not tell whether it hit. */
    @Override
    public void onCollideWithPlayer(EntityPlayer player) {
        if (!canDamagePlayer()) return;
        double reach = 0.6D * getSlimeSize();
        if (!canEntityBeSeen(player) || getDistanceSqToEntity(player) >= reach * reach
            || !player.attackEntityFrom(DamageSource.causeMobDamage(this), getAttackStrength())) return;
        playSound("mob.attack", 1.0F, (this.rand.nextFloat() - this.rand.nextFloat()) * 0.2F + 1.0F);
        if (!this.worldObj.isRemote) onTouch(player, this.worldObj.difficultySetting.getDifficultyId());
    }

    @Override
    public boolean getCanSpawnHere() {
        return super.getCanSpawnHere() || canSpawnInDarkness();
    }

    private boolean canSpawnInDarkness() {
        if (this.worldObj.difficultySetting == EnumDifficulty.PEACEFUL || this.rand.nextInt(RARITY) != 0
            || this.worldObj.getWorldInfo()
                .getTerrainType()
                .handleSlimeSpawnReduction(this.rand, this.worldObj))
            return false;
        int x = MathHelper.floor_double(this.posX);
        int y = MathHelper.floor_double(this.boundingBox.minY);
        int z = MathHelper.floor_double(this.posZ);
        return this.worldObj.getBlockLightValue(x, y, z) <= this.rand.nextInt(8)
            && this.worldObj.checkNoEntityCollision(this.boundingBox)
            && this.worldObj.getCollidingBoundingBoxes(this, this.boundingBox)
                .isEmpty()
            && !this.worldObj.isAnyLiquid(this.boundingBox);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return ItemSpawnEgg.of(this);
    }

    /** Desert: sand in the eyes. */
    public static class Sand extends BiomeSlime {

        public Sand(World world) {
            super(world);
        }

        @Override
        protected BiomeSlime createInstance() {
            return sameLook(new Sand(this.worldObj));
        }

        @Override
        protected Block crumbs() {
            return Blocks.sand;
        }

        @Override
        protected void onTouch(EntityLivingBase target, int difficulty) {
            MobEffects.potion(target, Potion.blindness, 20 + 20 * difficulty, 0);
        }
    }

    /** Swamp: the mud sticks to the feet. */
    public static class Mud extends BiomeSlime {

        public Mud(World world) {
            super(world);
        }

        @Override
        protected BiomeSlime createInstance() {
            return sameLook(new Mud(this.worldObj));
        }

        @Override
        protected Block crumbs() {
            return Blocks.dirt;
        }

        @Override
        protected void onTouch(EntityLivingBase target, int difficulty) {
            MobEffects.potion(target, Potion.moveSlowdown, 40 * difficulty, 1);
        }
    }

    /** Ice: cold to the bone. */
    public static class Ice extends BiomeSlime {

        public Ice(World world) {
            super(world);
        }

        @Override
        protected BiomeSlime createInstance() {
            return sameLook(new Ice(this.worldObj));
        }

        @Override
        protected Block crumbs() {
            return Blocks.packed_ice;
        }

        @Override
        protected void onTouch(EntityLivingBase target, int difficulty) {
            MobEffects.freeze(target, 40 + 20 * difficulty);
        }
    }

    /** Lush caves: poison, and its wounds close again. */
    public static class Moss extends BiomeSlime {

        private static final int HEAL_INTERVAL = 40;

        public Moss(World world) {
            super(world);
        }

        @Override
        protected BiomeSlime createInstance() {
            return sameLook(new Moss(this.worldObj));
        }

        @Override
        protected Block crumbs() {
            return CaveBlocks.mossBlock;
        }

        @Override
        public void onLivingUpdate() {
            super.onLivingUpdate();
            if (!this.worldObj.isRemote && isEntityAlive() && this.ticksExisted % HEAL_INTERVAL == 0) heal(1.0F);
        }

        @Override
        protected void onTouch(EntityLivingBase target, int difficulty) {
            MobEffects.potion(target, Potion.poison, 40 * difficulty, 0);
        }
    }

    /** Hot caves: fire. */
    public static class Ember extends BiomeSlime {

        /** As bright as a magma cube. */
        @SideOnly(Side.CLIENT)
        @Override
        public int getBrightnessForRender(float partialTicks) {
            return 15728880;
        }

        public Ember(World world) {
            super(world);
            this.isImmuneToFire = true;
        }

        @Override
        protected BiomeSlime createInstance() {
            return sameLook(new Ember(this.worldObj));
        }

        @Override
        protected Block crumbs() {
            return CaveBlocks.scorchedStone;
        }

        @Override
        protected void onTouch(EntityLivingBase target, int difficulty) {
            target.setFire(1 + difficulty);
        }
    }

    /** Sulfur caves: the sulfur cube of 26.4 as a slime. It eats armour and bursts into a stinking cloud. */
    public static class Sulfur extends BiomeSlime {

        private static final String SOUND = "oceansandcaves:entity.";

        public Sulfur(World world) {
            super(world);
        }

        @Override
        protected BiomeSlime createInstance() {
            return sameLook(new Sulfur(this.worldObj));
        }

        @Override
        protected Block crumbs() {
            return CaveBlocks.sulfur;
        }

        @Override
        protected void onTouch(EntityLivingBase target, int difficulty) {
            MobEffects.corrode(target, 1 + difficulty);
        }

        @Override
        public void onDeath(DamageSource source) {
            super.onDeath(source);
            if (!(this.worldObj instanceof WorldServer world) || getSlimeSize() < 2) return;
            double radius = 0.75D * getSlimeSize();
            MobEffects.cloud(world, this.posX, this.posY, this.posZ, radius, 0xD8D05A);
            for (Object near : world
                .getEntitiesWithinAABB(EntityPlayer.class, this.boundingBox.expand(radius, 1.0D, radius))) {
                MobEffects.potion((EntityPlayer) near, Potion.confusion, 100, 0);
            }
        }

        private String sound(String name) {
            return SOUND + (getSlimeSize() > 1 ? "" : "small_") + "sulfur_cube." + name;
        }

        @Override
        protected String getJumpSound() {
            return sound("jump");
        }

        @Override
        protected String getHurtSound() {
            return sound("hurt");
        }

        @Override
        protected String getDeathSound() {
            return sound("death");
        }
    }

    /** Jungle: its lianas hold everybody for a moment. */
    public static class Vine extends BiomeSlime {

        public Vine(World world) {
            super(world);
        }

        @Override
        protected BiomeSlime createInstance() {
            return sameLook(new Vine(this.worldObj));
        }

        @Override
        protected Block crumbs() {
            return Blocks.leaves;
        }

        /** Jungle leaves. */
        @Override
        protected int crumbsMeta() {
            return 3;
        }

        @Override
        protected void onTouch(EntityLivingBase target, int difficulty) {
            MobEffects.potion(target, Potion.moveSlowdown, 20 * difficulty, 4);
        }
    }

    /** Mesa: throws everybody into the air. */
    public static class Clay extends BiomeSlime {

        public Clay(World world) {
            super(world);
        }

        @Override
        protected BiomeSlime createInstance() {
            return sameLook(new Clay(this.worldObj));
        }

        @Override
        protected Block crumbs() {
            return Blocks.hardened_clay;
        }

        @Override
        protected void onTouch(EntityLivingBase target, int difficulty) {
            MobEffects.lift(target, 0.35D + 0.1D * getSlimeSize());
        }
    }

    /** Dripstone caves: arrows bounce off. */
    public static class Dripstone extends BiomeSlime {

        public Dripstone(World world) {
            super(world);
        }

        @Override
        protected BiomeSlime createInstance() {
            return sameLook(new Dripstone(this.worldObj));
        }

        @Override
        protected Block crumbs() {
            return CaveBlocks.dripstoneBlock;
        }

        @Override
        public boolean attackEntityFrom(DamageSource source, float amount) {
            return !MobEffects.bounces(this, source) && super.attackEntityFrom(source, amount);
        }

        @Override
        protected void onTouch(EntityLivingBase target, int difficulty) {
            MobEffects.potion(target, Potion.digSlowdown, 60 * difficulty, 1);
        }
    }
}
