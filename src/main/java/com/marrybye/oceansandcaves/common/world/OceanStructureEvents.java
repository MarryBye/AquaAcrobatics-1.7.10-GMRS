package com.marrybye.oceansandcaves.common.world;

import net.minecraftforge.event.world.WorldEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public class OceanStructureEvents {

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        WorldGenMonument.clearCache();
    }
}
