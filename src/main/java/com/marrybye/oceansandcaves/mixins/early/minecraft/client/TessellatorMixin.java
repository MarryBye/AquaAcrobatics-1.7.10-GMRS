package com.marrybye.oceansandcaves.mixins.early.minecraft.client;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.shader.TesselatorVertexState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vanilla {@code getVertexState} constructs a {@code PriorityQueue} whose initial capacity is {@code rawBufferIndex}.
 * If a chunk render pass produced no vertices at all, that value is zero and Java rejects the queue with an
 * {@code IllegalArgumentException}, crashing the client. Return null instead; {@code WorldRenderer} already treats a
 * null vertex state as "nothing to sort".
 */
@Mixin(Tessellator.class)
public abstract class TessellatorMixin {

    @Shadow
    private int rawBufferIndex;

    @Inject(method = "getVertexState", at = @At("HEAD"), cancellable = true)
    private void aqua$guardEmptyVertexState(float x, float y, float z,
        CallbackInfoReturnable<TesselatorVertexState> cir) {
        if (this.rawBufferIndex <= 0) {
            cir.setReturnValue(null);
        }
    }
}
