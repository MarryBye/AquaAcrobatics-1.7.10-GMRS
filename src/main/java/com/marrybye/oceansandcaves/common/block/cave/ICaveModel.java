package com.marrybye.oceansandcaves.common.block.cave;

import net.minecraft.world.IBlockAccess;

/** A block drawn from a 26.4 JSON model in {@code assets/oceansandcaves/models/block}. */
public interface ICaveModel {

    /**
     * Model name, or null to draw nothing.
     *
     * @param world null when the block is drawn as an item
     */
    String getModel(IBlockAccess world, int x, int y, int z, int meta);

    /** Quarter turns around X in the low two bits and around Y in the next two, like a blockstate variant. */
    default int getModelRotation(int meta) {
        return 0;
    }

    /** Largest horizontal shift of a randomly placed model, 26.4 {@code OffsetType.XZ}; 0 keeps it centred. */
    default double getMaxOffset() {
        return 0.0D;
    }

    /** 26.4 {@code Mth.getSeed}, the source of the model shift. */
    static long offsetSeed(int x, int z) {
        long seed = (long) (x * 3129871) ^ z * 116129781L;
        seed = seed * seed * 42317861L + seed * 11L;
        return seed >> 16;
    }

    default double getOffsetX(int x, int z) {
        double max = getMaxOffset();
        return Math.max(-max, Math.min(max, ((offsetSeed(x, z) & 15L) / 15.0D - 0.5D) * 0.5D));
    }

    default double getOffsetZ(int x, int z) {
        double max = getMaxOffset();
        return Math.max(-max, Math.min(max, ((offsetSeed(x, z) >> 8 & 15L) / 15.0D - 0.5D) * 0.5D));
    }
}
