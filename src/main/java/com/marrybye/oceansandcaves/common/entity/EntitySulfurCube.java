package com.marrybye.oceansandcaves.common.entity;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.OceansAndCaves;
import com.marrybye.oceansandcaves.common.block.cave.CaveBlocks;
import com.marrybye.oceansandcaves.common.block.cave.CaveDamage;
import com.marrybye.oceansandcaves.common.item.ItemFishBucket;
import com.marrybye.oceansandcaves.common.item.ItemSulfurCubeBucket;

/**
 * Sulfur cube of 26.4: a peaceful slime of the sulfur caves. A grown one swallows a block and turns into a ball that
 * rolls, bounces, floats or explodes, depending on the block ({@link SulfurCubeArchetype}).
 */
public class EntitySulfurCube extends EntityAgeable {

    private static final int DATA_BLOCK = 16;
    private static final int DATA_FUSE = 17;
    private static final int PICKUP_PAUSE = 100;
    private static final double SEARCH_RANGE = 8.0D;
    private static final double PUSH_DISTANCE = 1.3D;
    private static final double GRAVITY = 0.08D;

    public float targetSquish;
    public float squish;
    public float oldSquish;

    private boolean wasOnGround;
    private boolean fromBucket;
    private int pickupTimer;
    private int pushSoundCooldown;
    private int fuse = -1;
    private int lastMaxFuse = -1;
    private int jumpDelay;
    private int nextDirectionTime;
    private float wantedYaw;
    private float moveSpeed;
    private int kickedAt = -1;
    private int frozenX;
    private int frozenY = Integer.MIN_VALUE;
    private int frozenZ;
    /** Last position of each pushing player with its time: 1.7.10 does not know how fast a player moves. */
    private final Map<EntityPlayer, double[]> pushers = new WeakHashMap<>();

    public EntitySulfurCube(World world) {
        super(world);
        setSize(0.98F, 0.98F);
        this.wantedYaw = this.rand.nextInt(360);
        this.stepHeight = 0.6F;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObjectByDataType(DATA_BLOCK, 5);
        this.dataWatcher.addObject(DATA_FUSE, -1);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(8.0D);
    }

    /** 26.4 {@code AbstractCubeMob.getSize}. */
    public int getSize() {
        return isChild() ? 1 : 2;
    }

    // --- age ---------------------------------------------------------------------------------------------------------

    @Override
    public void setGrowingAge(int age) {
        boolean wasChild = isChild();
        super.setGrowingAge(age);
        if (wasChild == isChild()) return;
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(4.0D * getSize());
        if (!this.worldObj.isRemote) setHealth(getMaxHealth());
    }

    @Override
    public EntityAgeable createChild(EntityAgeable other) {
        return new EntitySulfurCube(this.worldObj);
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        return data;
    }

    // --- block inside ------------------------------------------------------------------------------------------------

    public ItemStack getSwallowed() {
        return this.dataWatcher.getWatchableObjectItemStack(DATA_BLOCK);
    }

    public boolean hasBlock() {
        return getSwallowed() != null;
    }

    public void setSwallowed(ItemStack stack) {
        this.dataWatcher.updateObject(DATA_BLOCK, stack);
        this.dataWatcher.setObjectWatched(DATA_BLOCK);
        this.stepHeight = stack == null ? 0.6F : 0.0F;
        this.frozenY = Integer.MIN_VALUE;
        if (stack != null) {
            this.moveForward = 0.0F;
            this.isJumping = false;
        }
    }

    private SulfurCubeArchetype archetype() {
        return SulfurCubeArchetype.of(getSwallowed());
    }

    private void ejectBlock() {
        ItemStack block = getSwallowed();
        if (block != null) entityDropItem(block, this.height);
        setSwallowed(null);
    }

    private static ItemStack single(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.stackSize = 1;
        return copy;
    }

    private boolean swallow(ItemStack held) {
        if (isChild() || isPrimed()) return false;
        ItemStack old = getSwallowed();
        if (old != null && old.isItemEqual(held)) return false;
        if (!this.worldObj.isRemote) {
            if (old != null) ejectBlock();
            setSwallowed(single(held));
            playSound("oceansandcaves:entity.sulfur_cube.absorb", getSoundVolume(), getSoundPitch());
        }
        return true;
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack held = player.getCurrentEquippedItem();
        if (held == null || !isEntityAlive()) return false;
        if (isChild()) {
            if (held.getItem() != Items.slime_ball) return super.interact(player);
            useUp(player, held);
            // A tenth of the time that is left, as for every young animal of 26.4.
            addGrowth(-getGrowingAge() / 20 / 10);
            playSound("oceansandcaves:entity.small_sulfur_cube.eat", getSoundVolume(), getSoundPitch());
            return true;
        }
        if (isPrimed()) return false;
        Item item = held.getItem();
        if (canExplode() && (item == Items.flint_and_steel || item == Items.fire_charge)) {
            if (!this.worldObj.isRemote) {
                prime(false);
                this.worldObj.playSoundAtEntity(
                    this,
                    item == Items.fire_charge ? "mob.ghast.fireball" : "fire.ignite",
                    1.0F,
                    this.rand.nextFloat() * 0.4F + 0.8F);
            }
            if (item == Items.fire_charge) useUp(player, held);
            else held.damageItem(1, player);
            return true;
        }
        if (item == Items.shears && hasBlock()) {
            if (!this.worldObj.isRemote) {
                ejectBlock();
                this.pickupTimer = PICKUP_PAUSE;
                playSound("oceansandcaves:entity.sulfur_cube.eject", getSoundVolume(), getSoundPitch());
            }
            held.damageItem(1, player);
            return true;
        }
        if (SulfurCubeArchetype.of(held) != null) {
            if (!swallow(held)) return false;
            useUp(player, held);
            return true;
        }
        if (item == Items.bucket) {
            if (!this.worldObj.isRemote) {
                playSound("oceansandcaves:item.bucket.fill_sulfur_cube", 1.0F, 1.0F);
                ItemFishBucket.giveFilled(player, held, ItemSulfurCubeBucket.fill(this));
                setDead();
            }
            return true;
        }
        return super.interact(player);
    }

    private static void useUp(EntityPlayer player, ItemStack held) {
        if (player.capabilities.isCreativeMode || --held.stackSize > 0) return;
        player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
    }

    @Override
    public boolean allowLeashing() {
        return hasBlock() && super.allowLeashing();
    }

    // --- explosion ---------------------------------------------------------------------------------------------------

    public boolean isPrimed() {
        return getFuse() >= 0;
    }

    /** Ticks until the explosion, or -1. */
    public int getFuse() {
        return this.fuse;
    }

    private boolean canExplode() {
        return archetype() == SulfurCubeArchetype.EXPLOSIVE && isEntityAlive() && !isPrimed();
    }

    private void prime(boolean soon) {
        if (!canExplode()) return;
        int time = SulfurCubeArchetype.FUSE;
        // Same as for TNT that is hit by another explosion.
        if (soon) time = this.rand.nextInt(time / 4) + time / 8;
        setFuse(time);
        playSound("game.tnt.primed", 1.0F, 1.0F);
    }

    private void setFuse(int time) {
        this.fuse = time;
        this.dataWatcher.updateObject(DATA_FUSE, time);
    }

    private void tickFuse() {
        int maxFuse = this.dataWatcher.getWatchableObjectInt(DATA_FUSE);
        if (this.worldObj.isRemote && maxFuse != this.lastMaxFuse) this.fuse = maxFuse;
        this.lastMaxFuse = maxFuse;
        if (this.fuse > 0) this.fuse--;
        if (this.worldObj.isRemote) return;
        if (this.fuse == 0) {
            clearLeashed(true, true);
            setSwallowed(null);
            this.isDead = true;
            boolean grief = this.worldObj.getGameRules()
                .getGameRuleBooleanValue("mobGriefing");
            this.worldObj.newExplosion(
                this,
                this.posX,
                this.posY + this.height * 0.0625D,
                this.posZ,
                SulfurCubeArchetype.EXPLOSION_POWER,
                false,
                grief);
        } else if (canExplode() && this.worldObj.isBlockIndirectlyGettingPowered(
            MathHelper.floor_double(this.posX),
            MathHelper.floor_double(this.posY),
            MathHelper.floor_double(this.posZ))) {
                prime(false);
            }
    }

    // --- ticks -------------------------------------------------------------------------------------------------------

    @Override
    public void onUpdate() {
        tickFuse();
        if (this.isDead) return;
        this.oldSquish = this.squish;
        this.squish += (this.targetSquish - this.squish) * 0.5F;
        super.onUpdate();
        if (this.worldObj.isRemote) this.onGround = isOnFloor();
        if (this.onGround && !this.wasOnGround) land();
        else if (!this.onGround && this.wasOnGround) this.targetSquish = 1.0F;
        this.wasOnGround = this.onGround;
        this.targetSquish *= 0.6F;
        if (this.worldObj.isRemote) return;
        if (this.pickupTimer > 0) this.pickupTimer--;
        if (this.pushSoundCooldown > 0) this.pushSoundCooldown--;
        if (this.onGround && hasBlock()) freezeWater();
        if (!hasBlock() && !isChild() && isEntityAlive()) pickUpBlock();
    }

    /** The client only moves the cube between the positions sent by the server and has to look for the floor itself. */
    private boolean isOnFloor() {
        return !this.worldObj.getCollidingBoundingBoxes(this, this.boundingBox.getOffsetBoundingBox(0.0D, -0.05D, 0.0D))
            .isEmpty();
    }

    private void land() {
        this.targetSquish = -0.5F;
        if (!this.worldObj.isRemote) {
            playSound(
                "oceansandcaves:entity." + (isChild() ? "small_sulfur_cube.squish"
                    : hasBlock() ? "sulfur_cube.bounce" : "sulfur_cube.squish"),
                getSoundVolume(),
                ((this.rand.nextFloat() - this.rand.nextFloat()) * 0.2F + 1.0F) / 0.8F);
            return;
        }
        for (int i = 0; i < this.width * 32.0F; i++) {
            float angle = this.rand.nextFloat() * (float) Math.PI * 2.0F;
            float distance = (this.rand.nextFloat() * 0.5F + 0.5F) * this.width;
            OceansAndCaves.proxy.spawnSulfurGoo(
                this.worldObj,
                this.posX + MathHelper.sin(angle) * distance,
                this.boundingBox.minY,
                this.posZ + MathHelper.cos(angle) * distance);
        }
    }

    /** Blue ice inside turns the water below into frosted ice each time the cube reaches another block. */
    private void freezeWater() {
        int x = MathHelper.floor_double(this.posX);
        int y = MathHelper.floor_double(this.boundingBox.minY + 0.001D);
        int z = MathHelper.floor_double(this.posZ);
        if (x == this.frozenX && y == this.frozenY && z == this.frozenZ) return;
        this.frozenX = x;
        this.frozenY = y;
        this.frozenZ = z;
        if (archetype() != SulfurCubeArchetype.COLD) return;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int px = x + dx;
                int pz = z + dz;
                double cx = px + 0.5D - this.posX;
                double cz = pz + 0.5D - this.posZ;
                if (cx * cx + cz * cz >= 9.0D || !this.worldObj.blockExists(px, y - 1, pz)) continue;
                Block block = this.worldObj.getBlock(px, y - 1, pz);
                if (block != Blocks.water && block != Blocks.flowing_water) continue;
                if (this.worldObj.getBlockMetadata(px, y - 1, pz) != 0 || !this.worldObj.isAirBlock(px, y, pz))
                    continue;
                if (this.worldObj.canPlaceEntityOnSide(CaveBlocks.frostedIce, px, y - 1, pz, false, 1, null, null)) {
                    this.worldObj.setBlock(px, y - 1, pz, CaveBlocks.frostedIce, 0, 3);
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void pickUpBlock() {
        if (this.pickupTimer > 0 || !this.worldObj.getGameRules()
            .getGameRuleBooleanValue("mobGriefing")) return;
        for (EntityItem item : (List<EntityItem>) this.worldObj
            .getEntitiesWithinAABB(EntityItem.class, this.boundingBox.expand(1.0D, 0.0D, 1.0D))) {
            if (!isWanted(item)) continue;
            ItemStack stack = item.getEntityItem();
            onItemPickup(item, 1);
            setSwallowed(single(stack));
            playSound("oceansandcaves:entity.sulfur_cube.absorb", getSoundVolume(), getSoundPitch());
            func_110163_bv();
            if (stack.stackSize <= 1) {
                item.setDead();
            } else {
                ItemStack rest = stack.copy();
                rest.stackSize--;
                item.setEntityItemStack(rest);
            }
            return;
        }
    }

    private static boolean isWanted(EntityItem item) {
        return item.isEntityAlive() && item.delayBeforeCanPickup <= 0
            && SulfurCubeArchetype.of(item.getEntityItem()) != null;
    }

    // --- brain -------------------------------------------------------------------------------------------------------

    /** 26.4 {@code CubeMobMoveControl} with the goals of the cube in the order of their priority. */
    @Override
    protected void updateEntityActionState() {
        this.entityAge++;
        despawnEntity();
        if (hasBlock()) {
            this.isJumping = false;
            this.moveForward = 0.0F;
            this.rotationYaw -= wrapTo90(this.rotationYaw);
            return;
        }
        boolean hurry = false;
        Entity goal = findGoal();
        if (goal != null) {
            faceEntity(goal, 10.0F, 10.0F);
            this.wantedYaw = this.rotationYaw;
            hurry = true;
        } else if (this.onGround || isInWater() || handleLavaMovement()) {
            if (--this.nextDirectionTime <= 0) {
                this.nextDirectionTime = 40 + this.rand.nextInt(60);
                this.wantedYaw = this.rand.nextInt(360);
            }
        }
        float turn = MathHelper.wrapAngleTo180_float(this.wantedYaw - this.rotationYaw);
        this.rotationYaw += MathHelper.clamp_float(turn, -90.0F, 90.0F);
        this.rotationPitch = 0.0F;

        boolean swims = isInWater() || handleLavaMovement();
        float speed = (swims ? 1.2F : 1.0F) * (0.2F + 0.1F * getSize());
        this.isJumping = swims && this.rand.nextFloat() < 0.8F;
        if (this.onGround) {
            if (this.jumpDelay-- <= 0) {
                this.jumpDelay = this.rand.nextInt(20) + 10;
                if (hurry) this.jumpDelay /= 3;
                this.isJumping = true;
                playSound(
                    "oceansandcaves:entity." + (isChild() ? "small_" : "") + "sulfur_cube.jump",
                    getSoundVolume(),
                    getSoundPitch());
            } else {
                speed = 0.0F;
            }
        }
        this.moveSpeed = speed;
        this.moveForward = speed;
    }

    private static float wrapTo90(float angle) {
        float wrapped = angle % 90.0F;
        if (wrapped >= 45.0F) wrapped -= 90.0F;
        if (wrapped < -45.0F) wrapped += 90.0F;
        return wrapped;
    }

    /** A player who holds food out, or the nearest block on the ground. */
    @SuppressWarnings("unchecked")
    private Entity findGoal() {
        EntityPlayer player = this.worldObj.getClosestPlayerToEntity(this, SEARCH_RANGE);
        if (player != null) {
            ItemStack held = player.getCurrentEquippedItem();
            boolean tempts = held != null
                && (isChild() ? held.getItem() == Items.slime_ball : SulfurCubeArchetype.of(held) != null);
            // It stops right in front of the player.
            if (tempts) return player.getDistanceSqToEntity(this) < 1.0D ? null : player;
        }
        if (isChild() || this.pickupTimer > 0) return null;
        EntityItem nearest = null;
        double best = Double.MAX_VALUE;
        for (EntityItem item : (List<EntityItem>) this.worldObj.getEntitiesWithinAABB(
            EntityItem.class,
            this.boundingBox.expand(SEARCH_RANGE, SEARCH_RANGE, SEARCH_RANGE))) {
            double distance = getDistanceSqToEntity(item);
            if (distance < best && isWanted(item)) {
                best = distance;
                nearest = item;
            }
        }
        return nearest;
    }

    @Override
    public float getAIMoveSpeed() {
        return this.moveSpeed;
    }

    @Override
    protected void jump() {
        this.motionY = 0.42D;
        this.isAirBorne = true;
    }

    // --- movement of the ball ----------------------------------------------------------------------------------------

    /** 26.4 {@code LivingEntity.computeModifiedFriction}. */
    private static float modified(float friction, float modifier) {
        return MathHelper.clamp_float(1.0F - (1.0F - friction) * modifier, 0.0F, 1.0F);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        SulfurCubeArchetype type = archetype();
        if (type == null || this.worldObj.isRemote) {
            super.moveEntityWithHeading(strafe, forward);
            return;
        }
        double water = fluidHeight(Material.water);
        double lava = fluidHeight(Material.lava);
        if (water > 0.0D || lava > 0.0D) {
            moveInFluid(type, water, lava);
        } else {
            float slipperiness = 1.0F;
            if (this.onGround) {
                Block floor = this.worldObj.getBlock(
                    MathHelper.floor_double(this.posX),
                    MathHelper.floor_double(this.boundingBox.minY) - 1,
                    MathHelper.floor_double(this.posZ));
                slipperiness = modified(floor.slipperiness, type.friction);
            }
            float drag = modified(0.91F, type.airDrag);
            moveAndBounce(type, drag);
            this.motionX *= slipperiness * drag;
            this.motionY = (this.motionY - GRAVITY) * drag;
            this.motionZ *= slipperiness * drag;
        }
        this.prevLimbSwingAmount = this.limbSwingAmount = 0.0F;
    }

    private void moveInFluid(SulfurCubeArchetype type, double water, double lava) {
        double startY = this.posY;
        moveAndBounce(type, modified(0.91F, type.airDrag));
        double drag = water > 0.0D ? 0.8D : 0.5D;
        this.motionX *= drag;
        this.motionY = this.motionY * drag - (water > 0.0D ? GRAVITY / 16.0D : GRAVITY / 4.0D);
        this.motionZ *= drag;
        if (this.isCollidedHorizontally
            && isOffsetPositionInLiquid(this.motionX, this.motionY + 0.6D - this.posY + startY, this.motionZ)) {
            this.motionY = 0.3D;
        }
        if (!type.buoyant) return;
        double immersion = Math.max(water, lava) - this.height * 0.2D + 0.2D * MathHelper.sin(this.ticksExisted * 0.4F);
        if (immersion > 0.0D) this.motionY += Math.min(1.0D, immersion) * 0.04D;
    }

    /** 26.4 {@code Entity.restituteMovementAfterCollisions}. */
    private void moveAndBounce(SulfurCubeArchetype type, float airDrag) {
        double x = this.motionX;
        double y = this.motionY;
        double z = this.motionZ;
        double startY = this.boundingBox.minY;
        moveEntity(x, y, z);
        boolean bounced = false;
        if (x != 0.0D && this.motionX == 0.0D) {
            this.motionX = -x * type.bounciness;
            bounced = true;
        }
        if (z != 0.0D && this.motionZ == 0.0D) {
            this.motionZ = -z * type.bounciness;
            bounced = true;
        }
        if (this.isCollidedVertically && y != 0.0D && !(y < 0.0D && -y <= GRAVITY)) {
            double moved = (this.boundingBox.minY - startY) / y;
            double effectiveDrag = 1.0D + moved * (airDrag - 1.0D);
            this.motionY = (moved * GRAVITY - y) * effectiveDrag * type.bounciness;
            bounced = true;
        }
        if (bounced) this.velocityChanged = true;
    }

    /** Height of the liquid above the bottom of the cube. */
    private double fluidHeight(Material material) {
        int x = MathHelper.floor_double(this.posX);
        int z = MathHelper.floor_double(this.posZ);
        double bottom = this.boundingBox.minY;
        double top = -1.0D;
        for (int y = MathHelper.floor_double(bottom); y < this.boundingBox.maxY; y++) {
            if (this.worldObj.getBlock(x, y, z)
                .getMaterial() != material) continue;
            boolean covered = this.worldObj.getBlock(x, y + 1, z)
                .getMaterial() == material;
            top = y
                + (covered ? 1.0D : 1.0D - BlockLiquid.getLiquidHeightPercent(this.worldObj.getBlockMetadata(x, y, z)));
        }
        return Math.max(0.0D, top - bottom);
    }

    @Override
    protected void fall(float distance) {
        if (!hasBlock()) super.fall(distance);
    }

    @Override
    public boolean canBreatheUnderwater() {
        return hasBlock();
    }

    @Override
    protected boolean canTriggerWalking() {
        return !hasBlock();
    }

    // --- pushing and hitting -----------------------------------------------------------------------------------------

    @Override
    public void onCollideWithPlayer(EntityPlayer player) {
        if (this.worldObj.isRemote || !isEntityAlive()) return;
        SulfurCubeArchetype type = archetype();
        if (type == null) return;
        Entity pusher = player.ridingEntity != null ? player.ridingEntity : player;
        double speed = pusherSpeed(player, pusher);
        double dx = this.posX - pusher.posX;
        double dz = this.posZ - pusher.posZ;
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (distance >= PUSH_DISTANCE || distance < 1.0E-4D
            || pusher.boundingBox.minY > this.boundingBox.maxY
            || pusher.boundingBox.maxY <= this.boundingBox.minY) return;
        double knockback = Math.max(0.0D, 1.0D - type.knockbackResistance);
        speed = MathHelper.clamp_double(speed * 2.0D * (player.ridingEntity != null ? 0.16D : 0.3D), 0.0D, 0.5D);
        double px = dx / distance * knockback * speed;
        double py = this.onGround ? knockback * 0.3D * speed : 0.0D;
        double pz = dz / distance * knockback * speed;
        float threshold = type.pushSoundThreshold;
        if (px * px + py * py + pz * pz > threshold * threshold && this.pushSoundCooldown <= 0) {
            this.pushSoundCooldown = type.pushSoundCooldown;
            playSound(type.sound("push"), getSoundVolume(), getSoundPitch());
        }
        addVelocity(px, py, pz);
        this.velocityChanged = true;
        touch(player, type);
    }

    private double pusherSpeed(EntityPlayer player, Entity pusher) {
        long now = this.worldObj.getTotalWorldTime();
        double[] last = this.pushers.get(player);
        if (last != null && last[3] == now) return last[4];
        double speed = 0.0D;
        if (last != null && now - last[3] <= 5.0D) {
            double dx = pusher.posX - last[0];
            double dy = pusher.posY - last[1];
            double dz = pusher.posZ - last[2];
            speed = Math.sqrt(dx * dx + dy * dy + dz * dz) / (now - last[3]);
        }
        this.pushers.put(player, new double[] { pusher.posX, pusher.posY, pusher.posZ, now, speed });
        return speed;
    }

    private void touch(Entity entity, SulfurCubeArchetype type) {
        if (type != SulfurCubeArchetype.HOT || !(entity instanceof EntityLivingBase)) return;
        entity.attackEntityFrom(CaveDamage.SULFUR_CUBE_HOT, 1.0F);
    }

    @Override
    protected void collideWithEntity(Entity entity) {
        super.collideWithEntity(entity);
        SulfurCubeArchetype type = archetype();
        if (type != null) touch(entity, type);
    }

    /** Damage that only moves a cube with a block, 26.4 tag {@code sulfur_cube_with_block_immune_to}. */
    private static boolean onlyMoves(DamageSource source) {
        if (source.isExplosion() || source == CaveDamage.STALAGMITE
            || source == CaveDamage.FALLING_STALACTITE
            || source == CaveDamage.SULFUR_CUBE_HOT) return true;
        if (source.isFireDamage() || source.isMagicDamage()) return false;
        return source instanceof EntityDamageSource || source == DamageSource.cactus
            || source == DamageSource.fall
            || source == DamageSource.anvil
            || source == DamageSource.fallingBlock;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float damage) {
        if (this.worldObj.isRemote || !hasBlock() || !isEntityAlive()) return super.attackEntityFrom(source, damage);
        if (canExplode()) {
            Entity direct = source.getSourceOfDamage();
            if (source.isFireDamage() || direct instanceof EntityArrow && direct.isBurning()) prime(false);
            else if (source.isExplosion()) prime(true);
        }
        if (onlyMoves(source)) {
            if (source.getEntity() != null && !source.isExplosion()) kick(source, damage);
            return true;
        }
        if (isPrimed() && source != DamageSource.outOfWorld) return false;
        return super.attackEntityFrom(source, damage);
    }

    /** 26.4 {@code SulfurCube.knockback}: the ball flies where the attacker aims at it. */
    private void kick(DamageSource source, float damage) {
        SulfurCubeArchetype type = archetype();
        Entity attacker = source.getEntity();
        Entity direct = source.getSourceOfDamage();
        double dx = attacker.posX - this.posX;
        double dz = attacker.posZ - this.posZ;
        if (direct != null && direct != attacker) {
            dx = -direct.motionX;
            dz = -direct.motionZ;
        }
        if (type == null || dx * dx + dz * dz < 1.0E-8D) {
            dx = (Math.random() - Math.random()) * 0.01D;
            dz = (Math.random() - Math.random()) * 0.01D;
        }
        if (type == null) return;

        double eyeX = attacker.posX;
        double eyeY = attacker.boundingBox.minY + attacker.getEyeHeight();
        double eyeZ = attacker.posZ;
        Vec3 look = attacker.getLookVec();
        if (look == null) look = Vec3.createVectorHelper(-dx, 0.0D, -dz);
        look = look.normalize();
        double middleY = this.boundingBox.minY + this.height * 0.5D;
        Vec3 aim = Vec3.createVectorHelper(this.posX - eyeX, middleY - eyeY, this.posZ - eyeZ)
            .normalize();
        double angle = 1.6D * Math.atan2(
            look.xCoord * aim.zCoord - look.zCoord * aim.xCoord,
            look.xCoord * aim.xCoord + look.zCoord * aim.zCoord);
        double kickX = dx * Math.cos(angle) - dz * Math.sin(angle);
        double kickZ = dz * Math.cos(angle) + dx * Math.sin(angle);
        double length = Math.sqrt(kickX * kickX + kickZ * kickZ);
        kickX /= length;
        kickZ /= length;

        // Hitting the lower half lifts the ball, hitting the upper half drives it forward.
        double topY = Vec3.createVectorHelper(this.posX - eyeX, this.boundingBox.maxY - eyeY, this.posZ - eyeZ)
            .normalize().yCoord;
        double bottomY = Vec3.createVectorHelper(this.posX - eyeX, this.boundingBox.minY - eyeY, this.posZ - eyeZ)
            .normalize().yCoord;
        double height = MathHelper.clamp_double((look.yCoord - topY) / (bottomY - topY), 0.0D, 1.0D) * 2.0D - 1.0D;
        double transferred = height * 0.5D;
        double horizontal = type.horizontalPower * (1.0D - transferred);
        double vertical = type.verticalPower * (1.0D + transferred);

        double feetX = this.posX - attacker.posX;
        double feetZ = this.posZ - attacker.posZ;
        double slope = 0.8D
            * Math.atan2(attacker.boundingBox.minY - this.boundingBox.minY, Math.sqrt(feetX * feetX + feetZ * feetZ));
        double turnedHorizontal = horizontal * Math.cos(slope) + vertical * Math.sin(slope);
        double turnedVertical = vertical * Math.cos(slope) - horizontal * Math.sin(slope);
        double ratio = Math
            .max(Math.abs(turnedHorizontal) / type.horizontalPower, Math.abs(turnedVertical) / type.verticalPower);
        if (ratio > 1.0D) {
            turnedHorizontal /= ratio;
            turnedVertical /= ratio;
        }

        double power = Math.sqrt(damage);
        if (attacker instanceof EntityLivingBase && direct == attacker) {
            // Sprinting and the Knockback enchantment add a quarter of the kick for each half level.
            int level = EnchantmentHelper.getKnockbackModifier((EntityLivingBase) attacker, this)
                + (attacker.isSprinting() ? 1 : 0);
            power += power * level * 0.5D * 0.25D;
        }
        power *= 1.0D - type.knockbackResistance;
        this.motionX -= kickX * turnedHorizontal * power * 0.4D;
        this.motionY += turnedVertical * power * 1.2D;
        this.motionZ -= kickZ * turnedHorizontal * power * 0.4D;
        this.velocityChanged = true;
        this.kickedAt = this.ticksExisted;
        playSound(type.sound("hit"), getSoundVolume(), getSoundPitch());
    }

    /** A sprinting player of 1.7.10 pushes the target once more after the hit; the kick already contains that. */
    @Override
    public void addVelocity(double x, double y, double z) {
        if (this.kickedAt == this.ticksExisted && y == 0.1D) return;
        super.addVelocity(x, y, z);
    }

    // --- death, despawning -------------------------------------------------------------------------------------------

    @Override
    public void onDeath(DamageSource source) {
        super.onDeath(source);
        if (!this.worldObj.isRemote && hasBlock()) ejectBlock();
    }

    @Override
    public void setDead() {
        if (!this.worldObj.isRemote && !this.isDead && !isChild() && getHealth() <= 0.0F && !isPrimed()) {
            for (int i = 0; i < 2; i++) {
                EntitySulfurCube child = new EntitySulfurCube(this.worldObj);
                child.setGrowingAge(-24000);
                if (hasCustomNameTag()) child.setCustomNameTag(getCustomNameTag());
                child.setLocationAndAngles(
                    this.posX + (i - 0.5D) * this.width * 0.5D,
                    this.posY + 0.5D,
                    this.posZ - 0.25D * this.width,
                    this.rand.nextFloat() * 360.0F,
                    0.0F);
                this.worldObj.spawnEntityInWorld(child);
            }
        }
        super.setDead();
    }

    @Override
    protected int getExperiencePoints(EntityPlayer player) {
        return 1 + this.rand.nextInt(2);
    }

    @Override
    protected Item getDropItem() {
        return null;
    }

    @Override
    public boolean canDespawn() {
        return !hasBlock() && !this.fromBucket && !hasCustomNameTag() && !getLeashed();
    }

    // --- saved data --------------------------------------------------------------------------------------------------

    public void setFromBucket(boolean fromBucket) {
        this.fromBucket = fromBucket;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("FromBucket", this.fromBucket);
        tag.setInteger("PickupTimer", this.pickupTimer);
        tag.setInteger("Fuse", this.fuse);
        writeBlock(tag);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        if (tag.hasKey("HealF")) setHealth(tag.getFloat("HealF"));
        this.fromBucket = tag.getBoolean("FromBucket");
        this.pickupTimer = tag.getInteger("PickupTimer");
        readBlock(tag);
        setFuse(tag.hasKey("Fuse") ? tag.getInteger("Fuse") : -1);
    }

    private void writeBlock(NBTTagCompound tag) {
        if (hasBlock()) tag.setTag("Swallowed", getSwallowed().writeToNBT(new NBTTagCompound()));
    }

    private void readBlock(NBTTagCompound tag) {
        ItemStack stack = tag.hasKey("Swallowed") ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Swallowed"))
            : null;
        setSwallowed(SulfurCubeArchetype.of(stack) == null ? null : stack);
    }

    public void writeBucketData(NBTTagCompound tag) {
        writeBlock(tag);
        tag.setInteger("Age", getGrowingAge());
        tag.setFloat("Health", getHealth());
        if (hasCustomNameTag()) tag.setString("CustomName", getCustomNameTag());
    }

    public void readBucketData(NBTTagCompound tag) {
        setGrowingAge(tag.getInteger("Age"));
        if (tag.hasKey("Health")) setHealth(tag.getFloat("Health"));
        if (tag.hasKey("CustomName")) setCustomNameTag(tag.getString("CustomName"));
        readBlock(tag);
    }

    // --- sounds ------------------------------------------------------------------------------------------------------

    @Override
    protected float getSoundVolume() {
        return 0.4F * getSize();
    }

    @Override
    protected float getSoundPitch() {
        return ((this.rand.nextFloat() - this.rand.nextFloat()) * 0.2F + 1.0F) * (isChild() ? 1.4F : 0.8F);
    }

    @Override
    protected String getHurtSound() {
        return "oceansandcaves:entity." + (isChild() ? "small_" : "") + "sulfur_cube.hurt";
    }

    @Override
    protected String getDeathSound() {
        return "oceansandcaves:entity." + (isChild() ? "small_" : "") + "sulfur_cube.death";
    }

    @Override
    protected void func_145780_a(int x, int y, int z, Block block) {
        if (!hasBlock()) super.func_145780_a(x, y, z, block);
    }

    @Override
    public net.minecraft.item.ItemStack getPickedResult(net.minecraft.util.MovingObjectPosition target) {
        return com.marrybye.oceansandcaves.common.item.ItemSpawnEgg.of(this);
    }
}
