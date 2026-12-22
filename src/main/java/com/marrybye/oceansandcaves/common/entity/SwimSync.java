package com.marrybye.oceansandcaves.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;

import com.marrybye.oceansandcaves.network.NetworkHandler;
import com.marrybye.oceansandcaves.network.message.PacketSwimSync;

/**
 * Smooth movement of water mobs on the client. The entity tracker of 1.7.10 sends a position only after an eighth of a
 * block and an angle only after 5.6 degrees, and it turns the head at once, so slow swimmers move in jerks. 26.4 sends
 * exact values every three ticks and blends both the body and the head. The same is done here with an own packet, and
 * the updates of the tracker are ignored once it has arrived.
 */
public final class SwimSync {

    /** An entity that is moved by this class. */
    public interface Swimmer {

        SwimSync aqua$getSwimSync();
    }

    private static final int INTERVAL = 3;
    /** One more than the interval: the speed stays even, and a packet that is one tick late does not stop the mob. */
    private static final int STEPS = INTERVAL + 1;
    private static final int REPEAT = 60;
    private static final double WATCH_DISTANCE = 128.0D;

    private final EntityLivingBase entity;
    private double sentX;
    private double sentY;
    private double sentZ;
    private float sentYaw;
    private float sentHead;
    private float sentPitch;
    private int sinceSent = REPEAT;

    private boolean received;
    private boolean applying;
    private float headTarget;
    private int headSteps;

    public SwimSync(EntityLivingBase entity) {
        this.entity = entity;
    }

    /** Call at the end of {@code onUpdate}. */
    public void tick() {
        if (this.entity.worldObj.isRemote) return;
        this.sinceSent++;
        if ((this.entity.ticksExisted + this.entity.getEntityId()) % INTERVAL != 0) return;
        if (this.entity.ridingEntity != null || !hasChanged() && this.sinceSent < REPEAT) return;
        if (this.entity.worldObj.getClosestPlayerToEntity(this.entity, WATCH_DISTANCE) == null) return;
        this.sinceSent = 0;
        this.sentX = this.entity.posX;
        this.sentY = this.entity.posY;
        this.sentZ = this.entity.posZ;
        this.sentYaw = this.entity.rotationYaw;
        this.sentHead = this.entity.rotationYawHead;
        this.sentPitch = this.entity.rotationPitch;
        ((WorldServer) this.entity.worldObj).getEntityTracker()
            .func_151247_a(this.entity, NetworkHandler.INSTANCE.getPacketFrom(new PacketSwimSync(this.entity)));
    }

    private boolean hasChanged() {
        double dx = this.entity.posX - this.sentX;
        double dy = this.entity.posY - this.sentY;
        double dz = this.entity.posZ - this.sentZ;
        return dx * dx + dy * dy + dz * dz > 1.0E-6D || Math.abs(this.entity.rotationYaw - this.sentYaw) > 0.1F
            || Math.abs(this.entity.rotationYawHead - this.sentHead) > 0.1F
            || Math.abs(this.entity.rotationPitch - this.sentPitch) > 0.1F;
    }

    /** Client: takes over an exact position. */
    public void receive(double x, double y, double z, float yaw, float head, float pitch) {
        this.received = true;
        this.applying = true;
        this.entity.setPositionAndRotation2(x, y, z, yaw, pitch, STEPS);
        this.applying = false;
        this.headTarget = head;
        this.headSteps = STEPS;
    }

    /** True while the updates of the entity tracker have to be ignored. */
    public boolean ignoresTracker() {
        return this.received && !this.applying && this.entity.worldObj.isRemote && this.entity.ridingEntity == null;
    }

    /** Client: turns the head a step further. */
    public void tickHead() {
        if (this.headSteps <= 0 || !this.entity.worldObj.isRemote) return;
        this.entity.rotationYawHead += MathHelper.wrapAngleTo180_float(this.headTarget - this.entity.rotationYawHead)
            / this.headSteps--;
    }

    /** Client: leaves the head to the entity itself. */
    public void stopHead() {
        this.headSteps = 0;
    }

    /**
     * 1.7.10 stops every motion below 0.005 per axis before the brain runs, so a slow swimmer only got going along an
     * axis of the world. 26.4 stops at 0.003.
     */
    public static double keepSlow(double now, double before) {
        return now == 0.0D && Math.abs(before) >= 0.003D ? before : now;
    }
}
