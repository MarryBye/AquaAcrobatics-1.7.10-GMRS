package com.marrybye.aquaacrobatics.mixins.early.minecraft.client;

import net.minecraft.block.Block;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.marrybye.aquaacrobatics.common.fluid.FluidlogManager;

/**
 * Lets waterloggable solid blocks participate in chunk render pass 1 (translucent) so their contained water volume is
 * baked into the terrain water mesh instead of drawn in {@code RenderWorldLastEvent}. Non-waterlogged positions return
 * immediately in {@link RenderBlocksMixin} with zero geometry emitted.
 */
@Mixin(Block.class)
public abstract class BlockFluidlogRenderMixin {

    @Inject(method = "canRenderInPass", at = @At("HEAD"), cancellable = true, remap = false)
    private void aqua$allowFluidlogTranslucentPass(int pass, CallbackInfoReturnable<Boolean> cir) {
        if (pass == 1 && FluidlogManager.enabled() && FluidlogManager.isFluidloggable((Block) (Object) this)) {
            cir.setReturnValue(true);
        }
    }
}
