package com.marrybye.oceansandcaves.mixins.early.minecraft.client;

import net.minecraft.block.Block;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.marrybye.oceansandcaves.client.render.FluidlogRenderState;
import com.marrybye.oceansandcaves.common.fluid.FluidlogManager;

/**
 * Lets waterloggable solid blocks participate in chunk render pass 1 (translucent) so their contained water volume is
 * baked into the terrain water mesh instead of drawn in {@code RenderWorldLastEvent}. Blocks that already opt into
 * pass 1 through their own {@code canRenderInPass(1)} override keep their own geometry; the mixin records whether the
 * original answer was natural so {@code RenderBlocksMixin} can leave those blocks untouched.
 */
@Mixin(Block.class)
public abstract class BlockFluidlogRenderMixin {

    @Inject(method = "canRenderInPass", at = @At("RETURN"), cancellable = true, remap = false)
    private void aqua$allowFluidlogTranslucentPass(int pass, CallbackInfoReturnable<Boolean> cir) {
        if (pass != 1) return;
        Block self = (Block) (Object) this;
        boolean natural = Boolean.TRUE.equals(cir.getReturnValue());
        FluidlogRenderState.record(self, natural);
        if (!natural && FluidlogManager.enabled() && FluidlogManager.isFluidloggable(self)) {
            cir.setReturnValue(true);
        }
    }
}
