package com.marrybye.aquaacrobatics.mixins.early.minecraft;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockMycelium;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.marrybye.aquaacrobatics.core.UnderwaterGrassLikeHandler;

/* MC-130137 */
@Mixin(BlockMycelium.class)
public abstract class BlockMyceliumMixin {

    @Unique
    @Inject(method = "updateTick", at = @At("HEAD"), cancellable = true)
    private void aqua$updateUnderwaterToDirt(World worldIn, int x, int y, int z, Random random, CallbackInfo ci) {
        UnderwaterGrassLikeHandler.handleUnderwaterGrassLikeBlock(worldIn, x, y, z, random, ci);
    }

    @Unique
    @WrapOperation(
        method = "updateTick",
        at = @At(
            value = "INVOKE",
            target = "net/minecraft/world/World.setBlock(IIILnet/minecraft/block/Block;)Z",
            ordinal = 1))
    public boolean aqua$avoidSettingGrass(World world, int x, int y, int z, Block blockType,
        Operation<Boolean> original) {
        if (world.getBlock(x, y + 1, z)
            .getMaterial()
            .isLiquid()) {
            return false;
        }
        return original.call(world, x, y, z, blockType);
    }
}
