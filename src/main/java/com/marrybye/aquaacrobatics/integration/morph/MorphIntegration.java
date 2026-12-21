package com.marrybye.aquaacrobatics.integration.morph;

import net.minecraft.entity.player.EntityPlayer;

import morph.api.Api;

public class MorphIntegration {

    public static boolean isMorphing(EntityPlayer player) {

        return Api.morphProgress(player.getCommandSenderName(), player.worldObj.isRemote) < 1.0F;

    }

}
