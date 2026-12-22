package com.marrybye.oceansandcaves.network.message;

import com.marrybye.oceansandcaves.entity.player.IPlayerResizeable;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class PacketSendKey implements IMessage {

    public enum KeybindPacket {
        UNKNOWN,
        TOGGLE_CRAWLING,
        START_CRAWLING,
        STOP_CRAWLING
    }

    private KeybindPacket keybind = KeybindPacket.UNKNOWN;

    @Override
    public void fromBytes(ByteBuf buf) {
        int idx = buf.readInt();
        if (idx < 0 || idx >= KeybindPacket.values().length) keybind = KeybindPacket.UNKNOWN;
        else keybind = KeybindPacket.values()[idx];
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(keybind.ordinal());
    }

    public PacketSendKey() {

    }

    public PacketSendKey(KeybindPacket keybind) {
        this.keybind = keybind;
    }

    /** FML processes mod packets in the network tick of the server, so the player can be changed right here. */
    public static class Handler implements IMessageHandler<PacketSendKey, IMessage> {

        @Override
        public IMessage onMessage(PacketSendKey message, MessageContext ctx) {
            IPlayerResizeable player = (IPlayerResizeable) ctx.getServerHandler().playerEntity;
            switch (message.keybind) {
                case TOGGLE_CRAWLING:
                    player.setForcingCrawling(!player.isForcingCrawling());
                    break;
                case START_CRAWLING:
                    player.setForcingCrawling(true);
                    break;
                case STOP_CRAWLING:
                    player.setForcingCrawling(false);
                    break;
                default:
                    break;
            }
            return null;
        }
    }
}
