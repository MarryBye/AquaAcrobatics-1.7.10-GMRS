package com.marrybye.aquaacrobatics.network.message;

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

    private static int pendingClient = 0;

    public PacketElderGuardianEffect() {}

    public PacketElderGuardianEffect(boolean playSound) {
        this.playSound = playSound;
    }

    public boolean isPlaySound() {
        return playSound;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        playSound = buf.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeBoolean(playSound);
    }

    public static synchronized void queueClient(boolean playSound) {
        pendingClient = playSound ? 2 : 1;
    }

    public static synchronized void clearClient() {
        pendingClient = 0;
    }

    /** Returns {@code null} when nothing is pending, otherwise whether the curse sound should play. */
    public static synchronized Boolean consumeClient() {
        int value = pendingClient;
        pendingClient = 0;
        if (value == 0) return null;
        return Boolean.valueOf(value == 2);
    }

    public static class Handler implements IMessageHandler<PacketElderGuardianEffect, IMessage> {

        @Override
        public IMessage onMessage(PacketElderGuardianEffect message, MessageContext ctx) {
            if (ctx.side.isClient()) {
                queueClient(message.playSound);
            }
            return null;
        }
    }
}
