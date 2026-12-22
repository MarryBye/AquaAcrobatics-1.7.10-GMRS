package com.marrybye.oceansandcaves.mixins.early.minecraft.client;

import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.marrybye.oceansandcaves.client.SulfurWater;
import com.marrybye.oceansandcaves.common.world.ChunkBlockLight;

/** Joins the block light of a received chunk with the chunks that arrived before it, and watches where sulfur is. */
@Mixin(Chunk.class)
public abstract class ChunkClientMixin {

    @Shadow
    public World worldObj;

    @Shadow
    public abstract Block getBlock(int x, int y, int z);

    @Inject(method = "fillChunk", at = @At("RETURN"))
    private void aqua$joinLight(byte[] data, int sections, int extraSections, boolean complete, CallbackInfo ci) {
        if (this.worldObj.isRemote && !this.worldObj.provider.hasNoSky) ChunkBlockLight.join((Chunk) (Object) this);
        if (this.worldObj.isRemote) SulfurWater.onChunkFilled((Chunk) (Object) this);
    }

    @Inject(method = "func_150807_a", at = @At("HEAD"))
    private void aqua$watchSulfur(int x, int y, int z, Block block, int meta, CallbackInfoReturnable<Boolean> cir) {
        if (this.worldObj.isRemote) SulfurWater.onBlockChange((Chunk) (Object) this, this.getBlock(x, y, z), block);
    }
}
