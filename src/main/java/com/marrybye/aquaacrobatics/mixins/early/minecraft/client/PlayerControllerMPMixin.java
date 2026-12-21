package com.marrybye.aquaacrobatics.mixins.early.minecraft.client;

import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.entity.player.EntityPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.marrybye.aquaacrobatics.entity.player.IPlayerResizeable;

@SuppressWarnings("unused")
@Mixin(PlayerControllerMP.class)
public abstract class PlayerControllerMPMixin {

    @Unique
    @WrapOperation(
        method = "onPlayerRightClick",
        at = @At(value = "INVOKE", target = "net/minecraft/entity/player/EntityPlayer.isSneaking()Z"))
    public boolean aqua$isSneaking(EntityPlayer playerIn, Operation<Boolean> original) {

        if (playerIn instanceof IPlayerResizeable resizeable) {
            return resizeable.isActuallySneaking();
        }
        return original.call(playerIn);
    }

}
