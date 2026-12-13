package com.marrybye.aquaacrobatics.client.render;

import java.lang.reflect.Method;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.init.Blocks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Assigns the vanilla water shader material id to water geometry emitted for waterlogged blocks and underwater plants
 * during chunk meshing so Angelica/Iris shaders render their surface, waves and reflections identically to normal
 * water blocks. Uses cached reflection so Aqua Acrobatics has no hard compile dependency on Angelica internals.
 */
@SideOnly(Side.CLIENT)
public final class WaterShaderCompat {

    private static boolean initialized;
    private static boolean available;
    private static Class<?> stateAwareClass;
    private static Method getOverrideMethod;
    private static Method setOverrideMethod;
    private static short waterMaterialId = -1;

    private WaterShaderCompat() {}

    private static void init() {
        if (initialized) return;
        initialized = true;
        try {
            Class<?> matClass = Class.forName("com.gtnewhorizons.angelica.rendering.BlockMaterialAttribute");
            Method blockMatId = matClass.getMethod("blockMaterialId", Block.class, int.class);
            int id = ((Number) blockMatId.invoke(null, Blocks.water, 0)).intValue();
            if (id < 0) {
                id = ((Number) blockMatId.invoke(null, Blocks.flowing_water, 0)).intValue();
            }
            if (id < 0) return;

            stateAwareClass = Class.forName("com.gtnewhorizons.angelica.rendering.StateAwareTessellator");
            getOverrideMethod = stateAwareClass.getMethod("angelica$getShaderOverrideBlockId");
            setOverrideMethod = stateAwareClass.getMethod("angelica$setShaderOverrideBlockId", short.class);
            waterMaterialId = (short) id;
            available = true;
        } catch (Throwable ignored) {
            available = false;
        }
    }

    /** Returns the previous override which must be passed to {@link #end(short)}. */
    public static short begin() {
        if (!initialized) init();
        if (!available) return -1;
        try {
            Tessellator tessellator = Tessellator.instance;
            if (!stateAwareClass.isInstance(tessellator)) {
                return -1;
            }
            short previous = ((Number) getOverrideMethod.invoke(tessellator)).shortValue();
            setOverrideMethod.invoke(tessellator, waterMaterialId);
            return previous;
        } catch (Throwable ignored) {
            return -1;
        }
    }

    public static void end(short previous) {
        if (!available) return;
        try {
            Tessellator tessellator = Tessellator.instance;
            if (stateAwareClass.isInstance(tessellator)) {
                setOverrideMethod.invoke(tessellator, previous);
            }
        } catch (Throwable ignored) {
            // Angelica not present or incompatible.
        }
    }
}
