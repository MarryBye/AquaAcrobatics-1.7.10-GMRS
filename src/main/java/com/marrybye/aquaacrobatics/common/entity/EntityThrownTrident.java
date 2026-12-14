package com.marrybye.aquaacrobatics.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import com.marrybye.aquaacrobatics.common.enchantment.ModEnchantments;
import com.marrybye.aquaacrobatics.common.item.ModItems;

/**
 * Direct port of Minecraft 26.4 {@code ThrownTrident}: syncs stuck/returning/loyalty/owner via {@code DataWatcher} so
 * client and server both run smooth per-tick Loyalty return interpolation; only player-thrown tridents can be picked
 * up (Drowned-thrown tridents vanish cleanly without dropping).
 */
public class EntityThrownTrident extends EntityThrowable {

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

    private ItemStack trident = new ItemStack(ModItems.trident);
    private boolean returning;
    private boolean stuck;
    private boolean dealtDamage;
    private boolean creative;
    private boolean playerOwned;
    private int stuckTicks;
    private boolean playedReturnSound;
    private boolean snappedToImpact;
    private double impactX;
    private double impactY;
    private double impactZ;
    private float impactYaw;
    private float impactPitch;

    public EntityThrownTrident(World world) {
        super(world);
    }

    public EntityThrownTrident(World world, EntityLivingBase thrower, ItemStack stack) {
        super(world, thrower);
        if (stack != null) trident = stack.copy();
        trident.stackSize = 1;
        if (thrower instanceof EntityPlayer) {
            playerOwned = true;
            creative = ((EntityPlayer) thrower).capabilities.isCreativeMode;
        }
        if (thrower != null) {
            dataWatcher.updateObject(DATA_OWNER_ID, thrower.getEntityId());
        }
        dataWatcher.updateObject(DATA_LOYALTY, (byte) ModEnchantments.loyalty(trident));
        syncFlags();
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(DATA_FLAGS, (byte) 0);
        dataWatcher.addObject(DATA_LOYALTY, (byte) 0);
        dataWatcher.addObject(DATA_OWNER_ID, -1);
        dataWatcher.addObject(DATA_IMPACT_X, 0.0F);
        dataWatcher.addObject(DATA_IMPACT_Y, 0.0F);
        dataWatcher.addObject(DATA_IMPACT_Z, 0.0F);
        dataWatcher.addObject(DATA_IMPACT_YAW, 0.0F);
        dataWatcher.addObject(DATA_IMPACT_PITCH, 0.0F);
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

    private void restoreImpactRotation() {
        if (!stuck || returning || !hasImpactSynced()) {
            return;
        }
        rotationYaw = prevRotationYaw = impactYaw;
        rotationPitch = prevRotationPitch = impactPitch;
    }

    private boolean isStuckSynced() {
        return worldObj.isRemote ? (dataWatcher.getWatchableObjectByte(DATA_FLAGS) & FLAG_STUCK) != 0 : stuck;
    }

    private boolean isReturningSynced() {
        return worldObj.isRemote ? (dataWatcher.getWatchableObjectByte(DATA_FLAGS) & FLAG_RETURNING) != 0 : returning;
    }

    private int getLoyaltySynced() {
        return worldObj.isRemote ? (dataWatcher.getWatchableObjectByte(DATA_LOYALTY) & 0xFF)
            : ModEnchantments.loyalty(trident);
    }

    private EntityLivingBase resolveOwner() {
        EntityLivingBase thrower = getThrower();
        if (thrower != null) return thrower;
        int ownerId = dataWatcher.getWatchableObjectInt(DATA_OWNER_ID);
        if (ownerId >= 0) {
            Entity e = worldObj.getEntityByID(ownerId);
            if (e instanceof EntityLivingBase) return (EntityLivingBase) e;
        }
        return null;
    }

    @Override
    protected float getGravityVelocity() {
        return 0.035F;
    }

    @Override
    public void onUpdate() {
        if (isReturningSynced()) {
            updateReturning();
            return;
        }
        if (isStuckSynced()) {
            if (worldObj.isRemote) {
                snapToImpact();
            }
            lastTickPosX = posX;
            lastTickPosY = posY;
            lastTickPosZ = posZ;
            motionX = motionY = motionZ = 0.0D;
            if (!worldObj.isRemote) {
                stuckTicks++;
                int loyalty = ModEnchantments.loyalty(trident);
                if (playerOwned && loyalty > 0 && stuckTicks > 4) {
                    startReturning();
                } else if (stuckTicks > 1200 || (!playerOwned && stuckTicks > 120)) {
                    dropAndDie();
                }
            }
            return;
        }
        super.onUpdate();
        if (stuck) {
            // EntityThrowable recomputes yaw and pitch from the zeroed motion after onImpact, which would rotate the
            // trident upright in the ground. Keep the flight orientation of the impact instead.
            restoreImpactRotation();
        }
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
                dropAndDie();
            }
            return;
        }
        int loyalty = Math.max(1, getLoyaltySynced());
        double ownerEyeY = owner.boundingBox.minY + owner.getEyeHeight();
        double dx = owner.posX - posX;
        double dy = ownerEyeY - posY;
        double dz = owner.posZ - posZ;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (!worldObj.isRemote && distance < owner.width + 1.0D) {
            if (!playerOwned || creative) {
                setDead();
                return;
            }
            if (owner instanceof EntityPlayer player) {
                if (!player.inventory.addItemStackToInventory(trident.copy())) {
                    player.dropPlayerItemWithRandomChoice(trident.copy(), false);
                }
                worldObj.playSoundAtEntity(player, "random.pop", 0.2F, 1.5F);
            }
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
        if (worldObj.isRemote || !stuck || !playerOwned) return;
        EntityLivingBase owner = resolveOwner();
        // Match 26.4 ThrownTrident: only the throwing player can pick up their own trident.
        if (owner != null && owner != player) return;
        if (creative) {
            setDead();
            return;
        }
        if (player.inventory.addItemStackToInventory(trident.copy())) {
            worldObj.playSoundAtEntity(player, "random.pop", 0.2F, 1.5F);
            setDead();
        }
    }

    @Override
    protected void onImpact(MovingObjectPosition result) {
        if (worldObj.isRemote) return;
        if (result.entityHit != null) {
            if (dealtDamage) return;
            dealtDamage = true;
            float damage = 8.0F;
            if (ModEnchantments.isAquatic(result.entityHit)) {
                damage += 2.5F * ModEnchantments.impaling(trident);
            }
            result.entityHit.attackEntityFrom(DamageSource.causeThrownDamage(this, getThrower()), damage);
            worldObj.playSoundAtEntity(this, "aquaacrobatics:item.trident.hit", 1.0F, 1.0F);
            strikeLightning(result.entityHit.posX, result.entityHit.posY, result.entityHit.posZ);
            if (playerOwned && ModEnchantments.loyalty(trident) > 0) {
                startReturning();
            } else {
                dropAndDie();
            }
            return;
        }

        // Block impact. EntityThrowable has no public ground state for a custom projectile, so keep our own.
        // Match 26.4 AbstractArrow: stop just before the surface and keep the incoming flight orientation.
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
        posX = impactX;
        posY = impactY;
        posZ = impactZ;
        rotationYaw = prevRotationYaw = impactYaw;
        rotationPitch = prevRotationPitch = impactPitch;
        setPosition(posX, posY, posZ);
        worldObj.playSoundAtEntity(this, "aquaacrobatics:item.trident.hit_ground", 1.0F, 1.0F);
        syncImpact();
        syncFlags();
    }

    private void strikeLightning(double x, double y, double z) {
        if (ModEnchantments.channeling(trident) <= 0) return;
        if (!worldObj.isThundering()) return;
        int bx = MathHelper.floor_double(x);
        int by = MathHelper.floor_double(y);
        int bz = MathHelper.floor_double(z);
        if (!worldObj.canBlockSeeTheSky(bx, by, bz)) return;
        worldObj.addWeatherEffect(new EntityLightningBolt(worldObj, x, y, z));
        worldObj.playSoundEffect(x, y, z, "aquaacrobatics:item.trident.thunder", 5.0F, 1.0F);
    }

    private void dropAndDie() {
        // Only player-thrown tridents can drop as an item; Drowned-thrown tridents must never be pickable.
        if (!worldObj.isRemote && playerOwned && !creative) {
            entityDropItem(trident.copy(), 0.0F);
        }
        setDead();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        if (trident != null) {
            NBTTagCompound item = new NBTTagCompound();
            trident.writeToNBT(item);
            tag.setTag("Trident", item);
        }
        tag.setBoolean("Returning", returning);
        tag.setBoolean("Stuck", stuck);
        tag.setBoolean("DealtDamage", dealtDamage);
        tag.setBoolean("Creative", creative);
        tag.setBoolean("PlayerOwned", playerOwned);
        tag.setInteger("StuckTicks", stuckTicks);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        if (tag.hasKey("Trident")) {
            ItemStack loaded = ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Trident"));
            if (loaded != null) trident = loaded;
        }
        if (trident == null) trident = new ItemStack(ModItems.trident);
        returning = tag.getBoolean("Returning");
        stuck = tag.getBoolean("Stuck");
        dealtDamage = tag.getBoolean("DealtDamage");
        creative = tag.getBoolean("Creative");
        playerOwned = tag.getBoolean("PlayerOwned");
        stuckTicks = tag.getInteger("StuckTicks");
        impactX = posX;
        impactY = posY;
        impactZ = posZ;
        impactYaw = rotationYaw;
        impactPitch = rotationPitch;
        snappedToImpact = false;
        noClip = returning;
        dataWatcher.updateObject(DATA_LOYALTY, (byte) ModEnchantments.loyalty(trident));
        if (stuck) {
            syncImpact();
        }
        syncFlags();
    }
}
