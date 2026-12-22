package com.marrybye.oceansandcaves.client.render;

import java.lang.reflect.Method;

import net.minecraft.client.renderer.Tessellator;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Returns the tessellator of the current thread. On GTNH the vanilla Tesellator.instance field is redirected to the
 * thread-local tessellator through GTNHLib's TessellatorManager (used by Angelica's threaded chunk meshing); falling
 * back to the vanilla singleton keeps standalone development clients working.
 */
@SideOnly(Side.CLIENT)
public final class TessellatorAccess {

    private static volatile Method managerGet;
    private static volatile Method isOnMainThread;
    private static volatile boolean resolved;

    private TessellatorAccess() {}

    private static void resolve() {
        if (resolved) return;
        synchronized (TessellatorAccess.class) {
            if (resolved) return;
            try {
                Class<?> manager = Class.forName("com.gtnewhorizon.gtnhlib.client.renderer.TessellatorManager");
                managerGet = manager.getMethod("get");
                isOnMainThread = manager.getMethod("isOnMainThread");
            } catch (Throwable ignored) {
                managerGet = null;
                isOnMainThread = null;
            }
            resolved = true;
        }
    }

    public static Tessellator current() {
        resolve();
        Method method = managerGet;
        if (method != null) {
            try {
                // On the main thread WorldRenderer keeps using the vanilla singleton; only worker threads get a
                // thread-local tessellator from GTNHLib/Angelica. Returning the manager result on the main thread can
                // hand back a nested DirectTessellator while the chunk renderer reads Tessellator.instance, leaving
                // the renderer with an empty buffer.
                Method mainThread = isOnMainThread;
                if (mainThread != null && Boolean.TRUE.equals(mainThread.invoke(null))) {
                    return Tessellator.instance;
                }
                Object result = method.invoke(null);
                if (result instanceof Tessellator) return (Tessellator) result;
            } catch (Throwable ignored) {
                // Fall back to the vanilla singleton.
            }
        }
        return Tessellator.instance;
    }
}
