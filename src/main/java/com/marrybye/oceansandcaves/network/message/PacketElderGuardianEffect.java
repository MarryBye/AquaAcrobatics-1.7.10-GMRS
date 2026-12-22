package com.marrybye.oceansandcaves.network.message;

import com.marrybye.oceansandcaves.OceansAndCaves;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/**
 * 1.7.10 equivalent of 26.4 {@code ClientboundGameEventPacket.GUARDIAN_ELDER_EFFECT}. The server sends it to every
 * survival player affected by an Elder Guardian's Mining Fatigue curse; the client spawns the translucent elder
 * guardian ghost and plays the curse sound.
 */
public class PacketElderGuardianEffect implements IMessage {

    private boolean playSound;

    public PacketElderGuardianEffect() {}

    public PacketElderGuardianEffect(boolean playSound) {
        this.playSound = playSound;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        playSound = buf.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeBoolean(playSound);
    }

    public static class Handler implements IMessageHandler<PacketElderGuardianEffect, IMessage> {

        @Override
        public IMessage onMessage(PacketElderGuardianEffect message, MessageContext ctx) {
            if (ctx.side.isClient()) {
                OceansAndCaves.proxy.onElderGuardianCurse(message.playSound);
            }
            return null;
        }
    }
}
