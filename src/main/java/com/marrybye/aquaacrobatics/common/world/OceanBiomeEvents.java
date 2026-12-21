package com.marrybye.aquaacrobatics.common.world;

import net.minecraftforge.event.terraingen.WorldTypeEvent;

import com.marrybye.aquaacrobatics.config.ConfigHandler;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public class OceanBiomeEvents {

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onInitBiomeGens(WorldTypeEvent.InitBiomeGens event) {
        if (!AquaBiomes.isInitialised()
            || (!ConfigHandler.OceanConfig.generateOceans && !ConfigHandler.OceanConfig.generateMangroveSwamps)) return;
        event.newBiomeGens = GenLayerAquaOceans.apply(event.seed, event.newBiomeGens);
    }
}
