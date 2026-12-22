package com.marrybye.oceansandcaves.client.render;

import java.lang.reflect.Method;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.init.Blocks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Assigns the vanilla water shader material id to water geometry emitted for waterlogged blocks and underwater plants
 * during chunk meshing so Angelica/Iris shaders render their surface, waves and reflections identically to normal
 * water blocks. Uses cached reflection so Oceans And Caves has no hard compile dependency on Angelica internals.
 */
@SideOnly(Side.CLIENT)
public final class WaterShaderCompat {

    private static final long RETRY_INTERVAL_NANOS = 500_000_000L;
    private static volatile boolean initialized;
    private static volatile boolean available;
    private static volatile long lastCheckNanos;
    private static volatile Class<?> stateAwareClass;
    private static volatile Method getOverrideMethod;
    private static volatile Method setOverrideMethod;
    private static volatile short waterMaterialId = -1;

    private WaterShaderCompat() {}

    private static void refreshState() {
        long now = System.nanoTime();
        if (initialized && now - lastCheckNanos < RETRY_INTERVAL_NANOS) return;
        synchronized (WaterShaderCompat.class) {
            now = System.nanoTime();
            if (initialized && now - lastCheckNanos < RETRY_INTERVAL_NANOS) return;
            lastCheckNanos = now;
            initialized = true;
            try {
                Class<?> matClass = Class.forName("com.gtnewhorizons.angelica.rendering.BlockMaterialAttribute");
                Method blockMatId = matClass.getMethod("blockMaterialId", Block.class, int.class);
                int id = ((Number) blockMatId.invoke(null, Blocks.water, 0)).intValue();
                if (id < 0) {
                    id = ((Number) blockMatId.invoke(null, Blocks.flowing_water, 0)).intValue();
                }
                if (id < 0) {
                    available = false;
                    return;
                }
                Class<?> tessClass = Class.forName("com.gtnewhorizons.angelica.rendering.StateAwareTessellator");
                Method getter = tessClass.getMethod("angelica$getShaderOverrideBlockId");
                Method setter = tessClass.getMethod("angelica$setShaderOverrideBlockId", short.class);
                stateAwareClass = tessClass;
                getOverrideMethod = getter;
                setOverrideMethod = setter;
                waterMaterialId = (short) id;
                available = true;
            } catch (Throwable ignored) {
                available = false;
            }
        }
    }

    /** Returns the previous override which must be passed to {@link #end(Tessellator, short)}. */
    public static short begin(Tessellator tessellator) {
        refreshState();
        if (!available || tessellator == null) return -1;
        try {
            Class<?> tessClass = stateAwareClass;
            if (tessClass == null || !tessClass.isInstance(tessellator)) {
                return -1;
            }
            short previous = ((Number) getOverrideMethod.invoke(tessellator)).shortValue();
            setOverrideMethod.invoke(tessellator, waterMaterialId);
            return previous;
        } catch (Throwable ignored) {
            return -1;
        }
    }

    public static void end(Tessellator tessellator, short previous) {
        if (!available || tessellator == null) return;
        try {
            Class<?> tessClass = stateAwareClass;
            if (tessClass != null && tessClass.isInstance(tessellator)) {
                setOverrideMethod.invoke(tessellator, previous);
            }
        } catch (Throwable ignored) {
            // Angelica not present or incompatible.
        }
    }
}
