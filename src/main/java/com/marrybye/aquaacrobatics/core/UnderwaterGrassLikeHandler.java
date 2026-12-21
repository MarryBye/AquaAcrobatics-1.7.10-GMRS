package com.marrybye.aquaacrobatics.core;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public class UnderwaterGrassLikeHandler {

    public static void handleUnderwaterGrassLikeBlock(World world, int x, int y, int z, Random rand, CallbackInfo ci) {
        if (world.isRemote || !world.blockExists(x, y, z)) {
            ci.cancel();
            return;
        }
        Block above = world.getBlock(x, y + 1, z);
        if (above.getMaterial()
            .isLiquid()) {
            world.setBlock(x, y, z, Blocks.dirt);
            ci.cancel();
        }
    }
}
