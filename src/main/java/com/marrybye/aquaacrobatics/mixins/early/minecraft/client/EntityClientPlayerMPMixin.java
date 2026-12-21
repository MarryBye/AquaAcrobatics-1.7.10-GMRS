package com.marrybye.aquaacrobatics.mixins.early.minecraft.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.stats.StatFileWriter;
import net.minecraft.util.Session;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.marrybye.aquaacrobatics.entity.player.IPlayerResizeable;

// Unlike 1.12 where everything is in EntityPlayerSP, 1.7.10 has EntityPlayerSP and EntityClientPlayerMP for some reason
@Mixin(EntityClientPlayerMP.class)
public class EntityClientPlayerMPMixin extends EntityPlayerSP {

    public EntityClientPlayerMPMixin(Minecraft mc, World world, Session session, NetHandlerPlayClient client,
        StatFileWriter statFileWriter) {

        super(mc, world, session, 0);
    }

    @Redirect(
        method = "sendMotionUpdates",
        at = @At(value = "INVOKE", target = "net/minecraft/client/entity/EntityClientPlayerMP.isSneaking()Z"))
    private boolean aqua$onUpdateWalkingPlayerIsSneaking(EntityClientPlayerMP playerIn) {

        // send actual sneak state to server
        return ((IPlayerResizeable) playerIn).isActuallySneaking();
    }
}
