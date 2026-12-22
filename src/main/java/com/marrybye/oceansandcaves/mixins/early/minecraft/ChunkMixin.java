package com.marrybye.oceansandcaves.mixins.early.minecraft;

import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.marrybye.oceansandcaves.common.world.ChunkBlockLight;

/** Block light of new chunks, see {@link ChunkBlockLight}. */
@Mixin(Chunk.class)
public class ChunkMixin {

    @Shadow
    public World worldObj;
    @Shadow
    public boolean isLightPopulated;

    /** The slow and incomplete update of every single lava block; the whole chunk is lit at once afterwards. */
    @WrapOperation(
        method = "func_150811_f",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/block/Block;getLightValue()I"),
        require = 0)
    private int aqua$skipSingleLights(Block block, Operation<Integer> original) {
        return this.worldObj.isRemote ? original.call(block) : 0;
    }

    @Inject(method = "func_150809_p", at = @At("RETURN"))
    private void aqua$lightChunk(CallbackInfo ci) {
        if (this.isLightPopulated && !this.worldObj.isRemote && !this.worldObj.provider.hasNoSky) {
            ChunkBlockLight.recompute((Chunk) (Object) this);
        }
    }
}
