package com.marrybye.oceansandcaves.network.message;

import net.minecraft.entity.EntityLivingBase;

import com.marrybye.oceansandcaves.OceansAndCaves;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Exact position and angles of a water mob, see {@link com.marrybye.oceansandcaves.common.entity.SwimSync}. */
public class PacketSwimSync implements IMessage {

    public int entityId;
    public double x;
    public double y;
    public double z;
    public float yaw;
    public float head;
    public float pitch;

    public PacketSwimSync() {}

    public PacketSwimSync(EntityLivingBase entity) {
        this.entityId = entity.getEntityId();
        this.x = entity.posX;
        this.y = entity.posY;
        this.z = entity.posZ;
        this.yaw = entity.rotationYaw;
        this.head = entity.rotationYawHead;
        this.pitch = entity.rotationPitch;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.entityId = buf.readInt();
        this.x = buf.readDouble();
        this.y = buf.readDouble();
        this.z = buf.readDouble();
        this.yaw = buf.readFloat();
        this.head = buf.readFloat();
        this.pitch = buf.readFloat();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.entityId);
        buf.writeDouble(this.x);
        buf.writeDouble(this.y);
        buf.writeDouble(this.z);
        buf.writeFloat(this.yaw);
        buf.writeFloat(this.head);
        buf.writeFloat(this.pitch);
    }

    public static class Handler implements IMessageHandler<PacketSwimSync, IMessage> {

        @Override
        public IMessage onMessage(PacketSwimSync message, MessageContext ctx) {
            if (ctx.side.isClient()) OceansAndCaves.proxy.onSwimSync(message);
            return null;
        }
    }
}
