package com.marrybye.aquaacrobatics.network.message;

import com.marrybye.aquaacrobatics.common.fluid.FluidlogManager;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class PacketFluidlog implements IMessage {

    public static final int MAX_ENTRIES = 4096;

    private int dimensionId;
    private int chunkX;
    private int chunkZ;
    private int[] positions = new int[0];
    private byte[] levels = new byte[0];

    public PacketFluidlog() {}

    public PacketFluidlog(int dimensionId, int chunkX, int chunkZ, int[] positions, byte[] levels) {
        this.dimensionId = dimensionId;
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
        this.positions = positions == null ? new int[0] : positions;
        this.levels = levels == null ? new byte[0] : levels;
    }

    public int getDimensionId() {
        return dimensionId;
    }

    public int getChunkX() {
        return chunkX;
    }

    public int getChunkZ() {
        return chunkZ;
    }

    public int[] getPositions() {
        return positions;
    }

    public byte[] getLevels() {
        return levels;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        dimensionId = buf.readInt();
        chunkX = buf.readInt();
        chunkZ = buf.readInt();
        int count = buf.readInt();
        if (count < 0 || count > MAX_ENTRIES) {
            positions = new int[0];
            levels = new byte[0];
            return;
        }
        positions = new int[count];
        levels = new byte[count];
        for (int i = 0; i < count; i++) {
            positions[i] = buf.readInt();
            levels[i] = buf.readByte();
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        int count = Math.min(positions.length, levels.length);
        if (count > MAX_ENTRIES) count = MAX_ENTRIES;
        buf.writeInt(dimensionId);
        buf.writeInt(chunkX);
        buf.writeInt(chunkZ);
        buf.writeInt(count);
        for (int i = 0; i < count; i++) {
            buf.writeInt(positions[i]);
            buf.writeByte(levels[i]);
        }
    }

    /**
     * The packet is delivered on the network thread. The update is queued and applied from the client tick, where
     * touching the world and the chunk renderer is safe.
     */
    public static class Handler implements IMessageHandler<PacketFluidlog, IMessage> {

        @Override
        public IMessage onMessage(PacketFluidlog message, MessageContext ctx) {
            if (ctx.side.isClient()) {
                FluidlogManager.queueClientUpdate(
                    message.dimensionId,
                    message.chunkX,
                    message.chunkZ,
                    message.positions,
                    message.levels);
            }
            return null;
        }
    }
}
