package com.marrybye.aquaacrobatics.network.message;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/**
 * Server-to-owner sync for the 20-tick Riptide spin attack. The local client predicts the spin on item release, so
 * the server sends the authoritative start and, more importantly, an early stop when a spin attack ends on an entity
 * hit or wall collision before the 20 ticks are over.
 */
public class PacketSpinAttack implements IMessage {

    private boolean active;

    private static int pendingClient = 0;

    public PacketSpinAttack() {}

    public PacketSpinAttack(boolean active) {
        this.active = active;
    }

    public boolean isActive() {
        return active;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        active = buf.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeBoolean(active);
    }

    public static synchronized void queueClient(boolean active) {
        pendingClient = active ? 1 : 2;
    }

    public static synchronized void clearClient() {
        pendingClient = 0;
    }

    /** Returns {@code null} when nothing is pending, otherwise the requested spin state. */
    public static synchronized Boolean consumeClient() {
        int value = pendingClient;
        pendingClient = 0;
        if (value == 0) return null;
        return Boolean.valueOf(value == 1);
    }

    public static class Handler implements IMessageHandler<PacketSpinAttack, IMessage> {

        @Override
        public IMessage onMessage(PacketSpinAttack message, MessageContext ctx) {
            if (ctx.side.isClient()) {
                queueClient(message.active);
            }
            return null;
        }
    }
}
