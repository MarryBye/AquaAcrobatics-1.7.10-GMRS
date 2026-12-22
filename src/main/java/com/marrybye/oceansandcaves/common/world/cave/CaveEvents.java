package com.marrybye.oceansandcaves.common.world.cave;

import net.minecraftforge.event.terraingen.InitMapGenEvent;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Adds the noise caves to every generator that lets Forge choose its cave carver. */
public class CaveEvents {

    /** The lowest priority keeps the carver that another mod may have put here. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onInitCaves(InitMapGenEvent event) {
        if (event.type == InitMapGenEvent.EventType.CAVE) event.newGen = new MapGenNoiseCaves(event.newGen);
    }
}
