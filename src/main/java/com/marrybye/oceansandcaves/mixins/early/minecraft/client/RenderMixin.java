package com.marrybye.oceansandcaves.mixins.early.minecraft.client;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.marrybye.oceansandcaves.client.render.EntityTextures;

/** Textures of the animals by place. */
@Mixin(Render.class)
public abstract class RenderMixin {

    @ModifyExpressionValue(
        method = "bindEntityTexture",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/Render;getEntityTexture(Lnet/minecraft/entity/Entity;)Lnet/minecraft/util/ResourceLocation;"))
    private ResourceLocation aqua$lookTexture(ResourceLocation texture, @Local(argsOnly = true) Entity entity) {
        return EntityTextures.replace(entity, texture);
    }
}
