package com.marrybye.oceansandcaves.mixins.early.minecraft.accessor;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Timer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Minecraft.class)
public interface MinecraftAccessor {

    @Accessor("timer")
    Timer aqua$getTimer();
}
