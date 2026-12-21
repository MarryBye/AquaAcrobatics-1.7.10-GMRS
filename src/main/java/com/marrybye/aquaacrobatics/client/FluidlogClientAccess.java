package com.marrybye.aquaacrobatics.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.marrybye.aquaacrobatics.common.fluid.FluidlogManager;

/**
 * Client-only lookup kept out of the common fluid manager so dedicated servers never load client classes. It refuses
 * to read the client world unless called from the Minecraft client thread, so an integrated server thread can never
 * pick up the wrong world.
 */
public final class FluidlogClientAccess {

    private FluidlogClientAccess() {}

    public static int getWaterLevel(IBlockAccess access, int x, int y, int z) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft == null || !minecraft.func_152345_ab()) return -1;
        World world = minecraft.theWorld;
        return world == null ? -1 : FluidlogManager.getWaterLevel(world, x, y, z);
    }
}
