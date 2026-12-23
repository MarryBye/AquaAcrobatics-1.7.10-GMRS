package com.marrybye.oceansandcaves.network;

import com.marrybye.oceansandcaves.network.message.PacketElderGuardianEffect;
import com.marrybye.oceansandcaves.network.message.PacketEntityLook;
import com.marrybye.oceansandcaves.network.message.PacketFluidlog;
import com.marrybye.oceansandcaves.network.message.PacketSendKey;
import com.marrybye.oceansandcaves.network.message.PacketSpinAttack;
import com.marrybye.oceansandcaves.network.message.PacketSwimSync;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;

public class NetworkHandler {

    private static int packetId = 0;

    public static SimpleNetworkWrapper INSTANCE = null;

    private NetworkHandler() {}

    public static int nextID() {
        return packetId++;
    }

    public static void registerMessages(String channelName) {
        INSTANCE = NetworkRegistry.INSTANCE.newSimpleChannel(channelName);
        INSTANCE.registerMessage(PacketSendKey.Handler.class, PacketSendKey.class, nextID(), Side.SERVER);
        INSTANCE.registerMessage(PacketFluidlog.Handler.class, PacketFluidlog.class, nextID(), Side.CLIENT);
        INSTANCE.registerMessage(PacketSpinAttack.Handler.class, PacketSpinAttack.class, nextID(), Side.CLIENT);
        INSTANCE.registerMessage(
            PacketElderGuardianEffect.Handler.class,
            PacketElderGuardianEffect.class,
            nextID(),
            Side.CLIENT);
        INSTANCE.registerMessage(PacketSwimSync.Handler.class, PacketSwimSync.class, nextID(), Side.CLIENT);
        INSTANCE.registerMessage(PacketEntityLook.Handler.class, PacketEntityLook.class, nextID(), Side.CLIENT);
    }
}
