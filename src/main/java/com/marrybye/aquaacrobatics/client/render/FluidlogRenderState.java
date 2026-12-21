package com.marrybye.aquaacrobatics.client.render;

import net.minecraft.block.Block;

/**
 * Thread-local hand-off between {@code BlockFluidlogRenderMixin#canRenderInPass} and
 * {@code RenderBlocksMixin#renderBlockByRenderType}: records whether a block opted into pass 1 on its own or only
 * because it is waterloggable.
 */
public final class FluidlogRenderState {

    private static final ThreadLocal<Block> LAST_PASS1_BLOCK = new ThreadLocal<Block>();
    private static final ThreadLocal<Boolean> LAST_PASS1_NATURAL = new ThreadLocal<Boolean>();

    private FluidlogRenderState() {}

    public static void record(Block block, boolean natural) {
        LAST_PASS1_BLOCK.set(block);
        LAST_PASS1_NATURAL.set(Boolean.valueOf(natural));
    }

    public static boolean isNaturalPass1(Block block) {
        return LAST_PASS1_BLOCK.get() == block && Boolean.TRUE.equals(LAST_PASS1_NATURAL.get());
    }

    public static void clear() {
        LAST_PASS1_BLOCK.remove();
        LAST_PASS1_NATURAL.remove();
    }
}
