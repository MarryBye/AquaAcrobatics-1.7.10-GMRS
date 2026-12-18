package com.marrybye.aquaacrobatics.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.marrybye.aquaacrobatics.common.fluid.FluidlogManager;

/**
 * Client-only lookup kept out of the common fluid manager so dedicated servers never load client classes.
 */
public final class FluidlogClientAccess {

    private FluidlogClientAccess() {}

    public static int getWaterLevel(IBlockAccess access, int x, int y, int z) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft == null ? null : minecraft.theWorld;
        return world == null ? -1 : FluidlogManager.getWaterLevel(world, x, y, z);
    }
}
