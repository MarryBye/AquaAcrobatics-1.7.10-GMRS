package com.marrybye.oceansandcaves.network.message;

import com.marrybye.oceansandcaves.OceansAndCaves;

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

    public PacketSpinAttack() {}

    public PacketSpinAttack(boolean active) {
        this.active = active;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        active = buf.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeBoolean(active);
    }

    public static class Handler implements IMessageHandler<PacketSpinAttack, IMessage> {

        @Override
        public IMessage onMessage(PacketSpinAttack message, MessageContext ctx) {
            if (ctx.side.isClient()) {
                OceansAndCaves.proxy.onSpinAttack(message.active);
            }
            return null;
        }
    }
}
