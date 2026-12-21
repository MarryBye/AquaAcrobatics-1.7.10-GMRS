package com.marrybye.aquaacrobatics.common.block;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.marrybye.aquaacrobatics.common.util.WaterHelper;
import com.marrybye.aquaacrobatics.config.ConfigHandler;

/**
 * Full port of Minecraft 26.4 {@code ConduitBlockEntity}: exact 3x3x3 water cube plus the 16..42 block 5x5 frame shell
 * of prismarine/sea lantern blocks, range scaling 32/48/64/80/96, Conduit Power style effects for wet players,
 * hostile target hunting/attack at 42+ frame blocks, ambient sounds, nautilus-style particles and description-packet
 * state sync.
 */
public class TileEntityConduit extends TileEntity {

    private static final int MIN_ACTIVE_SIZE = 16;
    private static final int MIN_KILL_SIZE = 42;
    private static final int EFFECT_DURATION = 260;
    private static final double KILL_RANGE = 8.0D;

    public int ticks;
    public boolean active;
    public boolean hunting;
    public int animationPhase;
    private int destroyTargetId = -1;
    private long nextAmbientSoundTick;

    private final List<int[]> effectBlocks = new ArrayList<>();

    public boolean isHunting() {
        return this.hunting;
    }

    public int getDestroyTargetId() {
        return this.destroyTargetId;
    }

    private static boolean isConduitFrame(Block block) {
        return block == ModBlocks.prismarine || block == ModBlocks.seaLantern;
    }

    /**
     * 26.4 {@code ConduitBlockEntity.updateShape}: all 27 cells of the 3x3x3 cube around the conduit (including the
     * waterlogged conduit itself) must contain water; the 5x5 shell positions are the face centres and corners with
     * exactly two coordinates at +/-2 and the third at 0. Returns the frame blocks (at least 16 activates it).
     */
    private static boolean validateFrame(World world, int x, int y, int z, List<int[]> out) {
        if (out != null) out.clear();
        if (world == null) return false;
        for (int ox = -1; ox <= 1; ox++) {
            for (int oy = -1; oy <= 1; oy++) {
                for (int oz = -1; oz <= 1; oz++) {
                    if (!WaterHelper.isWater(world, x + ox, y + oy, z + oz)) return false;
                }
            }
        }
        for (int ox = -2; ox <= 2; ox++) {
            for (int oy = -2; oy <= 2; oy++) {
                for (int oz = -2; oz <= 2; oz++) {
                    int ax = Math.abs(ox);
                    int ay = Math.abs(oy);
                    int az = Math.abs(oz);
                    boolean shell = (ax > 1 || ay > 1 || az > 1)
                        && ((ox == 0 && (ay == 2 || az == 2)) || (oy == 0 && (ax == 2 || az == 2))
                            || (oz == 0 && (ax == 2 || ay == 2)));
                    if (!shell) continue;
                    if (isConduitFrame(world.getBlock(x + ox, y + oy, z + oz))) {
                        if (out != null) out.add(new int[] { ox, oy, oz });
                    }
                }
            }
        }
        if (out != null) return out.size() >= MIN_ACTIVE_SIZE;
        // Count only when no output list was requested.
        int count = 0;
        for (int ox = -2; ox <= 2; ox++) {
            for (int oy = -2; oy <= 2; oy++) {
                for (int oz = -2; oz <= 2; oz++) {
                    int ax = Math.abs(ox);
                    int ay = Math.abs(oy);
                    int az = Math.abs(oz);
                    boolean shell = (ax > 1 || ay > 1 || az > 1)
                        && ((ox == 0 && (ay == 2 || az == 2)) || (oy == 0 && (ax == 2 || az == 2))
                            || (oz == 0 && (ax == 2 || ay == 2)));
                    if (shell && isConduitFrame(world.getBlock(x + ox, y + oy, z + oz))) count++;
                }
            }
        }
        return count >= MIN_ACTIVE_SIZE;
    }

    public static boolean isFrameComplete(World world, int x, int y, int z) {
        if (!ConfigHandler.OceanConfig.enableConduit) return false;
        return validateFrame(world, x, y, z, null);
    }

    private boolean refreshShape() {
        if (!ConfigHandler.OceanConfig.enableConduit) {
            this.effectBlocks.clear();
            return false;
        }
        return validateFrame(this.worldObj, this.xCoord, this.yCoord, this.zCoord, this.effectBlocks);
    }

    @Override
    public void updateEntity() {
        if (this.worldObj == null) return;
        this.ticks++;
        long gameTime = this.worldObj.getTotalWorldTime();
        boolean refresh = this.ticks == 1 || (gameTime % 40L == 0L);
        if (refresh) {
            if (this.worldObj.isRemote) {
                // Client keeps its own copy of the frame positions for particles; active/hunting come from the
                // server description packet.
                if (this.active) {
                    if (!this.refreshShape()) this.effectBlocks.clear();
                } else {
                    this.effectBlocks.clear();
                }
            } else {
                boolean wasActive = this.active;
                boolean wasHunting = this.hunting;
                this.active = this.refreshShape();
                this.hunting = this.active && this.effectBlocks.size() >= MIN_KILL_SIZE;
                int previousTarget = this.destroyTargetId;
                if (this.active) {
                    this.applyEffects();
                    this.updateAndAttackTarget();
                } else {
                    this.destroyTargetId = -1;
                }
                if (this.active != wasActive) {
                    this.worldObj.playSoundEffect(
                        this.xCoord + 0.5D,
                        this.yCoord + 0.5D,
                        this.zCoord + 0.5D,
                        this.active ? "aquaacrobatics:block.conduit.activate"
                            : "aquaacrobatics:block.conduit.deactivate",
                        1.0F,
                        1.0F);
                }
                if (this.active != wasActive || wasHunting != this.hunting || previousTarget != this.destroyTargetId) {
                    this.syncState();
                }
            }
        }

        if (this.active) {
            if (!this.worldObj.isRemote) {
                if (gameTime % 80L == 0L) {
                    this.worldObj.playSoundEffect(
                        this.xCoord + 0.5D,
                        this.yCoord + 0.5D,
                        this.zCoord + 0.5D,
                        "aquaacrobatics:block.conduit.ambient",
                        1.0F,
                        1.0F);
                }
                if (this.nextAmbientSoundTick == 0L) {
                    this.nextAmbientSoundTick = gameTime + 60L + this.worldObj.rand.nextInt(40);
                } else if (gameTime >= this.nextAmbientSoundTick) {
                    this.nextAmbientSoundTick = gameTime + 60L + this.worldObj.rand.nextInt(40);
                    this.worldObj.playSoundEffect(
                        this.xCoord + 0.5D,
                        this.yCoord + 0.5D,
                        this.zCoord + 0.5D,
                        "aquaacrobatics:block.conduit.ambient.short",
                        1.0F,
                        1.0F);
                }
            } else {
                this.animationTick();
            }
        }
        this.animationPhase = this.ticks / 66 % 3;
    }

    private void applyEffects() {
        int activeSize = this.effectBlocks.size();
        int range = activeSize / 7 * 16;
        if (range <= 0) return;
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(
            this.xCoord - range,
            this.yCoord - range,
            this.zCoord - range,
            this.xCoord + 1 + range,
            this.yCoord + 1 + range,
            this.zCoord + 1 + range);
        @SuppressWarnings("unchecked")
        List<EntityPlayer> players = this.worldObj.getEntitiesWithinAABB(EntityPlayer.class, box);
        double rangeSq = (double) range * range;
        for (EntityPlayer player : players) {
            if (!player.isEntityAlive()) continue;
            if (player.getDistanceSq(this.xCoord + 0.5D, this.yCoord + 0.5D, this.zCoord + 0.5D) > rangeSq) continue;
            if (!player.isWet()) continue;
            player.addPotionEffect(new PotionEffect(Potion.waterBreathing.id, EFFECT_DURATION, 0, true));
            player.addPotionEffect(new PotionEffect(Potion.nightVision.id, EFFECT_DURATION, 0, true));
            player.addPotionEffect(new PotionEffect(Potion.digSpeed.id, EFFECT_DURATION, 0, true));
        }
    }

    private EntityLivingBase getDestroyTarget() {
        if (this.destroyTargetId < 0) return null;
        Entity entity = this.worldObj.getEntityByID(this.destroyTargetId);
        return entity instanceof EntityLivingBase ? (EntityLivingBase) entity : null;
    }

    private void updateAndAttackTarget() {
        if (this.effectBlocks.size() < MIN_KILL_SIZE) {
            this.destroyTargetId = -1;
            return;
        }
        EntityLivingBase target = this.getDestroyTarget();
        if (target == null || !target.isEntityAlive()
            || !target.isWet()
            || target.getDistanceSq(this.xCoord + 0.5D, this.yCoord + 0.5D, this.zCoord + 0.5D)
                > KILL_RANGE * KILL_RANGE) {
            target = this.selectNewTarget();
        }
        if (target == null) {
            this.destroyTargetId = -1;
            return;
        }
        this.destroyTargetId = target.getEntityId();
        this.worldObj.playSoundEffect(
            target.posX,
            target.posY,
            target.posZ,
            "aquaacrobatics:block.conduit.attack.target",
            1.0F,
            1.0F);
        target.attackEntityFrom(DamageSource.magic, 4.0F);
    }

    @SuppressWarnings("unchecked")
    private EntityLivingBase selectNewTarget() {
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(
            this.xCoord - KILL_RANGE,
            this.yCoord - KILL_RANGE,
            this.zCoord - KILL_RANGE,
            this.xCoord + 1 + KILL_RANGE,
            this.yCoord + 1 + KILL_RANGE,
            this.zCoord + 1 + KILL_RANGE);
        List<EntityLivingBase> candidates = this.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, box);
        List<EntityLivingBase> valid = new ArrayList<>();
        double rangeSq = KILL_RANGE * KILL_RANGE;
        for (EntityLivingBase candidate : candidates) {
            if (!(candidate instanceof IMob) || !candidate.isEntityAlive() || !candidate.isWet()) continue;
            if (candidate.getDistanceSq(this.xCoord + 0.5D, this.yCoord + 0.5D, this.zCoord + 0.5D) > rangeSq) {
                continue;
            }
            valid.add(candidate);
        }
        if (valid.isEmpty()) return null;
        return valid.get(this.worldObj.rand.nextInt(valid.size()));
    }

    private void animationTick() {
        Random random = this.worldObj.rand;
        float hh = MathHelper.sin((this.ticks + 35) * 0.1F) / 2.0F + 0.5F;
        hh = (hh * hh + hh) * 0.3F;
        double endX = this.xCoord + 0.5D;
        double endY = this.yCoord + 1.5D + hh;
        double endZ = this.zCoord + 0.5D;
        for (int[] pos : this.effectBlocks) {
            if (random.nextInt(50) == 0) {
                double dx = -0.5D + random.nextFloat() + pos[0];
                double dy = -2.0D + random.nextFloat() + pos[1];
                double dz = -0.5D + random.nextFloat() + pos[2];
                this.worldObj.spawnParticle("bubble", endX, endY, endZ, dx, dy, dz);
            }
        }
        if (this.hunting) {
            EntityLivingBase target = this.getDestroyTarget();
            if (target != null) {
                double tx = target.posX;
                double ty = target.posY + target.getEyeHeight();
                double tz = target.posZ;
                double vx = (-0.5D + random.nextFloat()) * (3.0D + target.width);
                double vy = -1.0D + random.nextFloat() * target.height;
                double vz = (-0.5D + random.nextFloat()) * (3.0D + target.width);
                this.worldObj.spawnParticle("bubble", tx, ty, tz, vx, vy, vz);
            }
        }
    }

    private void writeState(NBTTagCompound tag) {
        tag.setBoolean("Active", this.active);
        tag.setBoolean("Hunting", this.hunting);
        tag.setInteger("Target", this.destroyTargetId);
    }

    private void readState(NBTTagCompound tag) {
        this.active = tag.getBoolean("Active");
        this.hunting = tag.getBoolean("Hunting");
        this.destroyTargetId = tag.getInteger("Target");
    }

    private void syncState() {
        if (this.worldObj != null && !this.worldObj.isRemote) {
            this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
        }
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        this.writeState(tag);
        return new S35PacketUpdateTileEntity(this.xCoord, this.yCoord, this.zCoord, 1, tag);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity packet) {
        if (packet != null) {
            this.readState(packet.func_148857_g());
            if (this.worldObj != null && this.worldObj.isRemote) {
                this.worldObj.markBlockRangeForRenderUpdate(
                    this.xCoord,
                    this.yCoord,
                    this.zCoord,
                    this.xCoord,
                    this.yCoord,
                    this.zCoord);
            }
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("Ticks", this.ticks);
        tag.setInteger("Target", this.destroyTargetId);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        this.ticks = tag.getInteger("Ticks");
        this.destroyTargetId = tag.getInteger("Target");
    }
}
