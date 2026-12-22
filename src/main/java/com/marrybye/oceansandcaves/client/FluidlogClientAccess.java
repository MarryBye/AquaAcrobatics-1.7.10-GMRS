package com.marrybye.oceansandcaves.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.World;

/** Kept out of the common fluid manager so dedicated servers never load client classes. */
public final class FluidlogClientAccess {

    private FluidlogClientAccess() {}

    /** Safe to call from chunk meshing threads: it only reads the current client world. */
    public static World getWorld() {
        return Minecraft.getMinecraft().theWorld;
    }
}
