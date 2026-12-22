package com.marrybye.oceansandcaves.handler;

import net.minecraft.entity.item.EntityBoat;
import net.minecraftforge.event.entity.EntityEvent;

import com.marrybye.oceansandcaves.entity.IRockableBoat;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public class CommonHandler {

    @SubscribeEvent
    public void onEntityConstructing(EntityEvent.EntityConstructing event) {
        if (event.entity instanceof EntityBoat) {
            ((IRockableBoat) event.entity).aqua$doRegisterData();
        }
    }
}
