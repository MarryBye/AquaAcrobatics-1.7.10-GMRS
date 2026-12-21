package com.marrybye.aquaacrobatics.common.entity;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.marrybye.aquaacrobatics.common.enchantment.ModEnchantments;
import com.marrybye.aquaacrobatics.common.item.ModItems;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import cpw.mods.fml.common.registry.IThrowableEntity;
import io.netty.buffer.ByteBuf;

/**
 * Direct port of Minecraft 26.4 {@code ThrownTrident} on top of the 1.7.10 entity API: trident-specific water inertia
 * (0.99), 0.05 gravity, 0.5x0.5 hitbox, reverse deflection on entity hits, stuck block support tracking and Loyalty
 * return interpolation. Stuck/returning/owner state is synced through {@code DataWatcher} so both sides run the same
 * smooth return animation and client pick-up boxes sit on the impact point.
 */
public class EntityThrownTrident extends Entity implements IProjectile, IThrowableEntity, IEntityAdditionalSpawnData {

    private static final int DATA_FLAGS = 20;
    private static final int DATA_LOYALTY = 21;
    private static final int DATA_OWNER_ID = 22;
    private static final int DATA_IMPACT_X = 23;
    private static final int DATA_IMPACT_Y = 24;
    private static final int DATA_IMPACT_Z = 25;
    private static final int DATA_IMPACT_YAW = 26;
    private static final int DATA_IMPACT_PITCH = 27;

    private static final int FLAG_STUCK = 1;
    private static final int FLAG_RETURNING = 2;
    private static final int FLAG_PLAYER_OWNED = 4;
    private static final int FLAG_HAS_IMPACT = 8;

    private static final double WATER_INERTIA = 0.99D;
    private static final double AIR_INERTIA = 0.99D;
    private static final double GRAVITY = 0.05D;

    private ItemStack trident = new ItemStack(ModItems.trident);
    private EntityLivingBase thrower;
    private String throwerName;
    private boolean returning;
    private boolean stuck;
    private boolean dealtDamage;
    private boolean creative;
    private boolean playerOwned;
    private int stuckTicks;
    private int ticksInAir;
    private boolean playedReturnSound;
    private boolean snappedToImpact;
    private boolean clientPredictedImpact;
    private double impactX;
    private double impactY;
    private double impactZ;
    private float impactYaw;
    private float impactPitch;
    private int stuckBlockX;
    private int stuckBlockY;
    private int stuckBlockZ;
    private Block stuckBlock;

    public ItemStack getTridentStack() {
        return this.trident;
    }

    public EntityThrownTrident(World world) {
        super(world);
        this.isImmuneToFire = true;
        this.renderDistanceWeight = 10.0D;
        this.setSize(0.5F, 0.5F);
    }

    public EntityThrownTrident(World world, EntityLivingBase thrower, ItemStack stack) {
        super(world);
        this.isImmuneToFire = true;
        this.renderDistanceWeight = 10.0D;
        this.setSize(0.5F, 0.5F);
        this.thrower = thrower;
        if (stack != null) trident = stack.copy();
        trident.stackSize = 1;
        if (thrower != null) {
            if (thrower instanceof EntityPlayer) {
                playerOwned = true;
                creative = ((EntityPlayer) thrower).capabilities.isCreativeMode;
                throwerName = thrower.getCommandSenderName();
            }
            dataWatcher.updateObject(DATA_OWNER_ID, thrower.getEntityId());
            this.setLocationAndAngles(
                thrower.posX,
                thrower.posY + (double) thrower.getEyeHeight(),
                thrower.posZ,
                thrower.rotationYaw,
                thrower.rotationPitch);
            this.posX -= MathHelper.cos(this.rotationYaw / 180.0F * (float) Math.PI) * 0.16F;
            this.posY -= 0.10000000149011612D;
            this.posZ -= MathHelper.sin(this.rotationYaw / 180.0F * (float) Math.PI) * 0.16F;
            this.setPosition(this.posX, this.posY, this.posZ);
            this.yOffset = 0.0F;
        }
        dataWatcher.updateObject(DATA_LOYALTY, (byte) ModEnchantments.loyalty(trident));
        syncFlags();
    }

    @Override
    protected void entityInit() {
        dataWatcher.addObject(DATA_FLAGS, (byte) 0);
        dataWatcher.addObject(DATA_LOYALTY, (byte) 0);
        dataWatcher.addObject(DATA_OWNER_ID, -1);
        dataWatcher.addObject(DATA_IMPACT_X, 0.0F);
        dataWatcher.addObject(DATA_IMPACT_Y, 0.0F);
        dataWatcher.addObject(DATA_IMPACT_Z, 0.0F);
        dataWatcher.addObject(DATA_IMPACT_YAW, 0.0F);
        dataWatcher.addObject(DATA_IMPACT_PITCH, 0.0F);
    }

    @Override
    public void setThrowableHeading(double x, double y, double z, float velocity, float inaccuracy) {
        float len = MathHelper.sqrt_double(x * x + y * y + z * z);
        if (len == 0.0F) return;
        x /= len;
        y /= len;
        z /= len;
        x += rand.nextGaussian() * 0.007499999832361937D * inaccuracy;
        y += rand.nextGaussian() * 0.007499999832361937D * inaccuracy;
        z += rand.nextGaussian() * 0.007499999832361937D * inaccuracy;
        x *= velocity;
        y *= velocity;
        z *= velocity;
        motionX = x;
        motionY = y;
        motionZ = z;
        float horiz = MathHelper.sqrt_double(x * x + z * z);
        prevRotationYaw = rotationYaw = (float) (Math.atan2(x, z) * 180.0D / Math.PI);
        prevRotationPitch = rotationPitch = (float) (Math.atan2(y, horiz) * 180.0D / Math.PI);
        ticksInAir = 0;
    }

    private void syncFlags() {
        int flags = 0;
        if (stuck) flags |= FLAG_STUCK;
        if (returning) flags |= FLAG_RETURNING;
        if (playerOwned) flags |= FLAG_PLAYER_OWNED;
        if (stuck) flags |= FLAG_HAS_IMPACT;
        dataWatcher.updateObject(DATA_FLAGS, (byte) flags);
    }

    private void syncImpact() {
        dataWatcher.updateObject(DATA_IMPACT_X, (float) impactX);
        dataWatcher.updateObject(DATA_IMPACT_Y, (float) impactY);
        dataWatcher.updateObject(DATA_IMPACT_Z, (float) impactZ);
        dataWatcher.updateObject(DATA_IMPACT_YAW, impactYaw);
        dataWatcher.updateObject(DATA_IMPACT_PITCH, impactPitch);
    }

    private boolean hasImpactSynced() {
        return (dataWatcher.getWatchableObjectByte(DATA_FLAGS) & FLAG_HAS_IMPACT) != 0;
    }

    /**
     * The client simulates the throwable one or more ticks ahead of the server. Once the stuck flag arrives, a plain
     * relative position update can leave the model embedded in the block while the server pick-up box stays on the
     * surface. Snapping to the exact impact point keeps the visible trident where it can actually be picked up.
     */
    private void snapToImpact() {
        if (snappedToImpact || !hasImpactSynced()) {
            return;
        }
        snappedToImpact = true;
        impactX = dataWatcher.getWatchableObjectFloat(DATA_IMPACT_X);
        impactY = dataWatcher.getWatchableObjectFloat(DATA_IMPACT_Y);
        impactZ = dataWatcher.getWatchableObjectFloat(DATA_IMPACT_Z);
        impactYaw = dataWatcher.getWatchableObjectFloat(DATA_IMPACT_YAW);
        impactPitch = dataWatcher.getWatchableObjectFloat(DATA_IMPACT_PITCH);
        posX = lastTickPosX = prevPosX = impactX;
        posY = lastTickPosY = prevPosY = impactY;
        posZ = lastTickPosZ = prevPosZ = impactZ;
        rotationYaw = prevRotationYaw = impactYaw;
        rotationPitch = prevRotationPitch = impactPitch;
        setPosition(posX, posY, posZ);
    }

    private boolean isStuckSynced() {
        return worldObj.isRemote ? (dataWatcher.getWatchableObjectByte(DATA_FLAGS) & FLAG_STUCK) != 0 : stuck;
    }

    private boolean isReturningSynced() {
        return worldObj.isRemote ? (dataWatcher.getWatchableObjectByte(DATA_FLAGS) & FLAG_RETURNING) != 0 : returning;
    }

    private boolean isPlayerOwnedSynced() {
        return worldObj.isRemote ? (dataWatcher.getWatchableObjectByte(DATA_FLAGS) & FLAG_PLAYER_OWNED) != 0
            : playerOwned;
    }

    private int getLoyaltySynced() {
        return worldObj.isRemote ? (dataWatcher.getWatchableObjectByte(DATA_LOYALTY) & 0xFF)
            : ModEnchantments.loyalty(trident);
    }

    public EntityLivingBase getThrower() {
        if (this.thrower == null && this.throwerName != null && this.throwerName.length() > 0) {
            this.thrower = this.worldObj.getPlayerEntityByName(this.throwerName);
            if (this.thrower != null) {
                dataWatcher.updateObject(DATA_OWNER_ID, this.thrower.getEntityId());
            }
        }
        if (this.thrower == null) {
            int ownerId = dataWatcher.getWatchableObjectInt(DATA_OWNER_ID);
            if (ownerId >= 0) {
                Entity e = worldObj.getEntityByID(ownerId);
                if (e instanceof EntityLivingBase) this.thrower = (EntityLivingBase) e;
            }
        }
        return this.thrower;
    }

    @Override
    public void setThrower(Entity entity) {
        if (entity instanceof EntityLivingBase) {
            this.thrower = (EntityLivingBase) entity;
            if (entity instanceof EntityPlayer) {
                playerOwned = true;
                creative = ((EntityPlayer) entity).capabilities.isCreativeMode;
                throwerName = entity.getCommandSenderName();
            }
            dataWatcher.updateObject(DATA_OWNER_ID, entity.getEntityId());
        } else if (entity == null) {
            this.thrower = null;
        }
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeDouble(posX);
        buffer.writeDouble(posY);
        buffer.writeDouble(posZ);
        buffer.writeDouble(motionX);
        buffer.writeDouble(motionY);
        buffer.writeDouble(motionZ);
        buffer.writeFloat(rotationYaw);
        buffer.writeFloat(rotationPitch);
        ByteBufUtils.writeItemStack(buffer, trident);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        double x = buffer.readDouble();
        double y = buffer.readDouble();
        double z = buffer.readDouble();
        motionX = buffer.readDouble();
        motionY = buffer.readDouble();
        motionZ = buffer.readDouble();
        float yaw = buffer.readFloat();
        float pitch = buffer.readFloat();
        ItemStack loaded = ByteBufUtils.readItemStack(buffer);
        if (loaded != null) {
            trident = loaded.copy();
            trident.stackSize = 1;
        }
        setPosition(x, y, z);
        lastTickPosX = prevPosX = x;
        lastTickPosY = prevPosY = y;
        lastTickPosZ = prevPosZ = z;
        rotationYaw = prevRotationYaw = yaw;
        rotationPitch = prevRotationPitch = pitch;
        serverPosX = MathHelper.floor_double(x * 32.0D);
        serverPosY = MathHelper.floor_double(y * 32.0D);
        serverPosZ = MathHelper.floor_double(z * 32.0D);
        if (isStuckSynced()) {
            clientPredictedImpact = true;
        }
    }

    /**
     * The trident is simulated locally from the exact spawn state, and the server's periodic position updates are
     * both quantized and collision-adjusted. Vanilla {@code setPositionAndRotation2} pushes the 0.5-block hitbox out
     * of the struck wall on every correction, which made a stuck trident back away and hang in the air. Keep the
     * locally simulated position instead; the authoritative stuck state still snaps to the exact synced impact.
     */
    @Override
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int rotationIncrements) {}

    private EntityLivingBase resolveOwner() {
        return getThrower();
    }

    @Override
    public void onUpdate() {
        if (isReturningSynced()) {
            clientPredictedImpact = false;
            updateReturning();
            return;
        }
        if (worldObj.isRemote) {
            if (isStuckSynced()) {
                if (clientPredictedImpact || (motionX == 0.0D && motionY == 0.0D && motionZ == 0.0D)) {
                    clientPredictedImpact = false;
                    tickStuck();
                    return;
                }
                // The server has already stopped, but this client is a tick behind. Keep simulating the remaining
                // local ticks until the matching block hit is reached instead of teleporting the last step.
            } else if (clientPredictedImpact) {
                if (motionX != 0.0D || motionY != 0.0D || motionZ != 0.0D) {
                    // A deflected trident got a fresh velocity from the server; resume flight.
                    clientPredictedImpact = false;
                } else {
                    lastTickPosX = posX;
                    lastTickPosY = posY;
                    lastTickPosZ = posZ;
                    return;
                }
            }
        } else if (isStuckSynced()) {
            tickStuck();
            return;
        }

        this.lastTickPosX = this.posX;
        this.lastTickPosY = this.posY;
        this.lastTickPosZ = this.posZ;
        super.onUpdate();
        if (this.isDead) return;

        // Loyalty rescues a trident that fell below the world before the void kills the entity base tick.
        if (!worldObj.isRemote) {
            int loyalty = ModEnchantments.loyalty(trident);
            if (loyalty > 0 && this.posY < 0.0D && resolveOwner() != null) {
                startReturning();
                return;
            }
        }

        this.ticksInAir++;
        Vec3 start = Vec3.createVectorHelper(this.posX, this.posY, this.posZ);
        Vec3 end = Vec3
            .createVectorHelper(this.posX + this.motionX, this.posY + this.motionY, this.posZ + this.motionZ);
        MovingObjectPosition hit = this.worldObj.rayTraceBlocks(start, end);
        Vec3 traceStart = Vec3.createVectorHelper(this.posX, this.posY, this.posZ);
        Vec3 traceEnd = Vec3
            .createVectorHelper(this.posX + this.motionX, this.posY + this.motionY, this.posZ + this.motionZ);
        if (hit != null) {
            traceEnd = Vec3.createVectorHelper(hit.hitVec.xCoord, hit.hitVec.yCoord, hit.hitVec.zCoord);
        }
        Entity hitEntity = aqua$findHitEntity(traceStart, traceEnd);

        if (!worldObj.isRemote) {
            if (hitEntity != null) {
                hit = new MovingObjectPosition(hitEntity);
            }
            if (hit != null) {
                handleImpact(hit);
                if (this.isDead) return;
                if (isReturningSynced()) return;
                if (isStuckSynced()) return;
            }
        } else if (hit != null && hitEntity == null) {
            // Client prediction keeps the flight smooth up to the exact block impact point. The server's stuck
            // flag later confirms this same point through DataWatcher.
            aqua$applyBlockImpact(hit);
            clientPredictedImpact = true;
            return;
        }

        this.posX += this.motionX;
        this.posY += this.motionY;
        this.posZ += this.motionZ;

        float f1 = MathHelper.sqrt_double(this.motionX * this.motionX + this.motionZ * this.motionZ);
        this.rotationYaw = (float) (Math.atan2(this.motionX, this.motionZ) * 180.0D / Math.PI);
        this.rotationPitch = (float) (Math.atan2(this.motionY, (double) f1) * 180.0D / Math.PI);
        while (this.rotationPitch - this.prevRotationPitch < -180.0F) this.prevRotationPitch -= 360.0F;
        while (this.rotationPitch - this.prevRotationPitch >= 180.0F) this.prevRotationPitch += 360.0F;
        while (this.rotationYaw - this.prevRotationYaw < -180.0F) this.prevRotationYaw -= 360.0F;
        while (this.rotationYaw - this.prevRotationYaw >= 180.0F) this.prevRotationYaw += 360.0F;
        this.rotationPitch = this.prevRotationPitch + (this.rotationPitch - this.prevRotationPitch) * 0.2F;
        this.rotationYaw = this.prevRotationYaw + (this.rotationYaw - this.prevRotationYaw) * 0.2F;

        if (this.isInWater()) {
            spawnBubbles();
            this.motionX *= WATER_INERTIA;
            this.motionY *= WATER_INERTIA;
            this.motionZ *= WATER_INERTIA;
        } else {
            this.motionX *= AIR_INERTIA;
            this.motionY *= AIR_INERTIA;
            this.motionZ *= AIR_INERTIA;
        }
        this.motionY -= GRAVITY;
        this.setPosition(this.posX, this.posY, this.posZ);
    }

    private Entity aqua$findHitEntity(Vec3 start, Vec3 end) {
        if (dealtDamage) return null;
        Entity hitEntity = null;
        double closest = 0.0D;
        EntityLivingBase owner = resolveOwner();
        @SuppressWarnings("unchecked")
        List<Entity> list = this.worldObj.getEntitiesWithinAABBExcludingEntity(
            this,
            this.boundingBox.addCoord(this.motionX, this.motionY, this.motionZ)
                .expand(1.0D, 1.0D, 1.0D));
        for (Entity candidate : list) {
            if (!candidate.canBeCollidedWith() || candidate == this) continue;
            if (candidate == owner && this.ticksInAir < 5) continue;
            float f = 0.3F;
            AxisAlignedBB aabb = candidate.boundingBox.expand(f, f, f);
            MovingObjectPosition intercept = aabb.calculateIntercept(start, end);
            if (intercept != null) {
                double dist = start.distanceTo(intercept.hitVec);
                if (dist < closest || closest == 0.0D) {
                    hitEntity = candidate;
                    closest = dist;
                }
            }
        }
        return hitEntity;
    }

    private void spawnBubbles() {
        for (int i = 0; i < 4; ++i) {
            float f4 = 0.25F;
            this.worldObj.spawnParticle(
                "bubble",
                this.posX - this.motionX * (double) f4,
                this.posY - this.motionY * (double) f4,
                this.posZ - this.motionZ * (double) f4,
                this.motionX,
                this.motionY,
                this.motionZ);
        }
    }

    private void tickStuck() {
        if (worldObj.isRemote) snapToImpact();
        lastTickPosX = posX;
        lastTickPosY = posY;
        lastTickPosZ = posZ;
        motionX = motionY = motionZ = 0.0D;
        if (worldObj.isRemote) return;

        if (stuckBlock != null && worldObj.getBlock(stuckBlockX, stuckBlockY, stuckBlockZ) != stuckBlock) {
            Block support = worldObj.getBlock(stuckBlockX, stuckBlockY, stuckBlockZ);
            if (support.getCollisionBoundingBoxFromPool(worldObj, stuckBlockX, stuckBlockY, stuckBlockZ) == null) {
                startFalling();
                return;
            }
            stuckBlock = support;
        }

        stuckTicks++;
        int loyalty = ModEnchantments.loyalty(trident);
        if (playerOwned && loyalty > 0 && stuckTicks > 4) {
            startReturning();
            return;
        }
        if (stuckTicks > 1200 && !(playerOwned && loyalty > 0)) {
            setDead();
        }
    }

    private void startFalling() {
        stuck = false;
        stuckTicks = 0;
        snappedToImpact = false;
        noClip = false;
        motionX = motionY = motionZ = 0.0D;
        syncFlags();
    }

    private void startReturning() {
        returning = true;
        stuck = false;
        stuckTicks = 0;
        snappedToImpact = false;
        noClip = true;
        motionX = motionY = motionZ = 0.0D;
        syncFlags();
    }

    private void updateReturning() {
        EntityLivingBase owner = resolveOwner();
        if (owner == null || !owner.isEntityAlive()) {
            if (!worldObj.isRemote) {
                // Keep the trident around instead of dropping an item entity that other players could take.
                returning = false;
                stuck = true;
                noClip = false;
                stuckTicks = 0;
                motionX = motionY = motionZ = 0.0D;
                impactX = posX;
                impactY = posY;
                impactZ = posZ;
                impactYaw = rotationYaw;
                impactPitch = rotationPitch;
                stuckBlockX = MathHelper.floor_double(posX);
                stuckBlockY = MathHelper.floor_double(posY);
                stuckBlockZ = MathHelper.floor_double(posZ);
                stuckBlock = worldObj.getBlock(stuckBlockX, stuckBlockY, stuckBlockZ);
                syncImpact();
                syncFlags();
            }
            return;
        }
        int loyalty = Math.max(1, getLoyaltySynced());
        double ownerEyeY = aqua$getOwnerEyeY(owner);
        double dx = owner.posX - posX;
        double dy = ownerEyeY - posY;
        double dz = owner.posZ - posZ;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);

        // Player owners pick the returning trident up through onCollideWithPlayer when it reaches them (with a free
        // inventory slot); non-player owners discard it as soon as it reaches their hitbox like 26.4 does.
        if (!worldObj.isRemote && !(owner instanceof EntityPlayer) && distance < (double) owner.width + 1.0D) {
            setDead();
            return;
        }

        if (worldObj.isRemote && !playedReturnSound) {
            playedReturnSound = true;
            worldObj.playSound(posX, posY, posZ, "aquaacrobatics:item.trident.return", 1.0F, 1.0F, false);
        }

        noClip = true;
        lastTickPosX = posX;
        lastTickPosY = posY;
        lastTickPosZ = posZ;
        prevRotationYaw = rotationYaw;
        prevRotationPitch = rotationPitch;

        if (distance > 1.0E-4D) {
            posY += dy * 0.015D * loyalty;
            double acceleration = 0.05D * loyalty;
            motionX = motionX * 0.95D + (dx / distance) * acceleration;
            motionY = motionY * 0.95D + (dy / distance) * acceleration;
            motionZ = motionZ * 0.95D + (dz / distance) * acceleration;
            rotationYaw = (float) (Math.atan2(motionX, motionZ) * 180.0D / Math.PI);
            rotationPitch = (float) (Math.atan2(motionY, Math.sqrt(motionX * motionX + motionZ * motionZ)) * 180.0D
                / Math.PI);
            setPosition(posX + motionX, posY + motionY, posZ + motionZ);
        }
    }

    @Override
    public void onCollideWithPlayer(EntityPlayer player) {
        if (worldObj.isRemote) return;
        if (!stuck && !returning) return;
        if (!isPlayerOwnedSynced()) return;
        EntityLivingBase owner = resolveOwner();
        if (owner != null && owner != player) return;
        if (owner == null) {
            // Owner is offline or not loaded yet: preserve the saved owner name so only the thrower can take it.
            if (throwerName != null && throwerName.length() > 0 && !throwerName.equals(player.getCommandSenderName())) {
                return;
            }
        }
        if (creative) {
            setDead();
            return;
        }
        if (player.inventory.addItemStackToInventory(trident.copy())) {
            worldObj.playSoundAtEntity(player, "random.pop", 0.2F, 1.5F);
            setDead();
        }
    }

    private void handleImpact(MovingObjectPosition result) {
        if (worldObj.isRemote) return;
        if (result.entityHit != null) {
            if (dealtDamage) return;
            dealtDamage = true;
            float damage = 8.0F;
            if (ModEnchantments.isAquatic(result.entityHit)) {
                damage += 2.5F * ModEnchantments.impaling(trident);
            }
            boolean hurt = result.entityHit
                .attackEntityFrom(DamageSource.causeThrownDamage(this, getThrower()), damage);
            if (hurt) {
                worldObj.playSoundAtEntity(this, "aquaacrobatics:item.trident.hit", 1.0F, 1.0F);
                strikeLightning(result.entityHit.posX, result.entityHit.posY, result.entityHit.posZ);
            }
            if (playerOwned && ModEnchantments.loyalty(trident) > 0) {
                startReturning();
            } else {
                // 26.4 ProjectileDeflection.REVERSE with power (0.02, 0.2, 0.02), then it falls and sticks into the
                // ground as a normal ground trident.
                motionX *= -0.01D;
                motionY = motionY * -0.01D + 0.1D;
                motionZ *= -0.01D;
                ticksInAir = 0;
                velocityChanged = true;
            }
            return;
        }

        aqua$applyBlockImpact(result);
        worldObj.playSoundAtEntity(this, "aquaacrobatics:item.trident.hit_ground", 1.0F, 1.0F);
        syncImpact();
        syncFlags();
    }

    private void aqua$applyBlockImpact(MovingObjectPosition result) {
        // Block impact. Keep our own ground state and match 26.4 AbstractArrow: stop just before the surface and
        // keep the incoming flight orientation.
        double incomingX = motionX;
        double incomingY = motionY;
        double incomingZ = motionZ;
        float horizontal = MathHelper.sqrt_double(incomingX * incomingX + incomingZ * incomingZ);
        impactYaw = (float) (Math.atan2(incomingX, incomingZ) * 180.0D / Math.PI);
        impactPitch = (float) (Math.atan2(incomingY, horizontal) * 180.0D / Math.PI);
        impactX = result.hitVec.xCoord - Math.signum(incomingX) * 0.05D;
        impactY = result.hitVec.yCoord - Math.signum(incomingY) * 0.05D;
        impactZ = result.hitVec.zCoord - Math.signum(incomingZ) * 0.05D;

        stuck = true;
        stuckTicks = 0;
        snappedToImpact = false;
        motionX = motionY = motionZ = 0.0D;
        stuckBlockX = result.blockX;
        stuckBlockY = result.blockY;
        stuckBlockZ = result.blockZ;
        stuckBlock = worldObj.getBlock(stuckBlockX, stuckBlockY, stuckBlockZ);
        posX = impactX;
        posY = impactY;
        posZ = impactZ;
        rotationYaw = prevRotationYaw = impactYaw;
        rotationPitch = prevRotationPitch = impactPitch;
        setPosition(posX, posY, posZ);
    }

    private static double aqua$getOwnerEyeY(EntityLivingBase owner) {
        // In 1.7.10 the local EntityPlayerSP stores its eye position in posY and keeps yOffset as the camera
        // offset, while EntityPlayerMP stores the feet in posY. Use posY directly for the local player so the
        // client return path matches the server eye target.
        if (owner instanceof com.marrybye.aquaacrobatics.client.entity.IPlayerSPSwimming) {
            return owner.posY;
        }
        return owner.boundingBox.minY + (double) owner.getEyeHeight();
    }

    private void strikeLightning(double x, double y, double z) {
        if (ModEnchantments.channeling(trident) <= 0) {
            return;
        }
        if (!worldObj.isThundering()) return;
        int bx = MathHelper.floor_double(x);
        int by = MathHelper.floor_double(y);
        int bz = MathHelper.floor_double(z);
        if (!worldObj.canLightningStrikeAt(bx, by, bz)) return;
        worldObj.addWeatherEffect(new EntityLightningBolt(worldObj, x, y, z));
        worldObj.playSoundEffect(x, y, z, "aquaacrobatics:item.trident.thunder", 5.0F, 1.0F);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        if (trident != null) {
            NBTTagCompound item = new NBTTagCompound();
            trident.writeToNBT(item);
            tag.setTag("Trident", item);
        }
        if ((throwerName == null || throwerName.isEmpty()) && thrower instanceof EntityPlayer) {
            throwerName = thrower.getCommandSenderName();
        }
        tag.setString("OwnerName", throwerName == null ? "" : throwerName);
        tag.setBoolean("Returning", returning);
        tag.setBoolean("Stuck", stuck);
        tag.setBoolean("DealtDamage", dealtDamage);
        tag.setBoolean("Creative", creative);
        tag.setBoolean("PlayerOwned", playerOwned);
        tag.setInteger("StuckTicks", stuckTicks);
        tag.setInteger("TicksInAir", ticksInAir);
        tag.setInteger("StuckBlockX", stuckBlockX);
        tag.setInteger("StuckBlockY", stuckBlockY);
        tag.setInteger("StuckBlockZ", stuckBlockZ);
        tag.setInteger("StuckBlockId", stuckBlock == null ? -1 : Block.getIdFromBlock(stuckBlock));
        tag.setDouble("ImpactX", impactX);
        tag.setDouble("ImpactY", impactY);
        tag.setDouble("ImpactZ", impactZ);
        tag.setFloat("ImpactYaw", impactYaw);
        tag.setFloat("ImpactPitch", impactPitch);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        if (tag.hasKey("Trident")) {
            ItemStack loaded = ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Trident"));
            if (loaded != null) trident = loaded;
        }
        if (trident == null) trident = new ItemStack(ModItems.trident);
        throwerName = tag.getString("OwnerName");
        if (throwerName != null && throwerName.isEmpty()) throwerName = null;
        // Never restore a runtime entity id from NBT: entity ids are reassigned every session. The owner is resolved
        // by name on demand and DATA_OWNER_ID is refreshed from the resolved entity.
        dataWatcher.updateObject(DATA_OWNER_ID, -1);
        returning = tag.getBoolean("Returning");
        stuck = tag.getBoolean("Stuck");
        dealtDamage = tag.getBoolean("DealtDamage");
        creative = tag.getBoolean("Creative");
        playerOwned = tag.getBoolean("PlayerOwned");
        stuckTicks = tag.getInteger("StuckTicks");
        ticksInAir = tag.getInteger("TicksInAir");
        stuckBlockX = tag.getInteger("StuckBlockX");
        stuckBlockY = tag.getInteger("StuckBlockY");
        stuckBlockZ = tag.getInteger("StuckBlockZ");
        int blockId = tag.hasKey("StuckBlockId") ? tag.getInteger("StuckBlockId") : -1;
        stuckBlock = blockId >= 0 ? Block.getBlockById(blockId) : null;
        if (tag.hasKey("ImpactX")) {
            impactX = tag.getDouble("ImpactX");
            impactY = tag.getDouble("ImpactY");
            impactZ = tag.getDouble("ImpactZ");
            impactYaw = tag.getFloat("ImpactYaw");
            impactPitch = tag.getFloat("ImpactPitch");
        } else {
            impactX = posX;
            impactY = posY;
            impactZ = posZ;
            impactYaw = rotationYaw;
            impactPitch = rotationPitch;
            stuckBlockX = MathHelper.floor_double(posX);
            stuckBlockY = MathHelper.floor_double(posY);
            stuckBlockZ = MathHelper.floor_double(posZ);
            if (stuckBlock == null) stuckBlock = worldObj.getBlock(stuckBlockX, stuckBlockY, stuckBlockZ);
        }
        snappedToImpact = false;
        noClip = returning;
        dataWatcher.updateObject(DATA_LOYALTY, (byte) ModEnchantments.loyalty(trident));
        if (stuck) {
            syncImpact();
        }
        syncFlags();
    }
}
