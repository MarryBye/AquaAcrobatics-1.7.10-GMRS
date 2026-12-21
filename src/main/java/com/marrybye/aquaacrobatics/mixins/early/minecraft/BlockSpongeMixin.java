package com.marrybye.aquaacrobatics.mixins.early.minecraft;

import net.minecraft.block.Block;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Makes the vanilla {@code minecraft:sponge} block use the same 26.4 absorption and Nether drying behavior as Aqua
 * Acrobatics' sponge variant. 1.7.10 already ships the dry/wet sponge block and metadata states, so players who use
 * the vanilla block should not get an inert sponge. Vanilla BlockSponge does not override these methods, so they
 * resolve on the Block base class for it.
 */
@Mixin(Block.class)
public abstract class BlockSpongeMixin {

    @Inject(method = "onBlockAdded", at = @At("HEAD"))
    private void aqua$spongeOnBlockAdded(World world, int x, int y, int z, CallbackInfo ci) {
        if ((Object) this instanceof net.minecraft.block.BlockSponge) {
            com.marrybye.aquaacrobatics.common.block.BlockSponge.handleSpongeAdded(world, x, y, z);
        }
    }

    @Inject(method = "onNeighborBlockChange", at = @At("HEAD"))
    private void aqua$spongeOnNeighborBlockChange(World world, int x, int y, int z, Block neighbour, CallbackInfo ci) {
        if ((Object) this instanceof net.minecraft.block.BlockSponge) {
            com.marrybye.aquaacrobatics.common.block.BlockSponge.handleSpongeNeighborChange(world, x, y, z);
        }
    }
}
