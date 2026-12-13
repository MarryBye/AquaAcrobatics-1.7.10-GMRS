package com.marrybye.aquaacrobatics.mixins.early.minecraft.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.marrybye.aquaacrobatics.client.model.IModelBipedSwimming;
import com.marrybye.aquaacrobatics.client.model.ModelSpinAttack;
import com.marrybye.aquaacrobatics.entity.player.IPlayerResizeable;
import com.marrybye.aquaacrobatics.integration.efr.EFRIntegration;
import com.marrybye.aquaacrobatics.util.math.MathHelperNew;

@SuppressWarnings("unused")
@Mixin(RenderPlayer.class)
public abstract class RenderPlayerMixin extends RendererLivingEntity {

    @Unique
    private static final ResourceLocation AQUA$RIPTIDE_TEXTURE = new ResourceLocation(
        "aquaacrobatics:textures/entity/trident/trident_riptide.png");
    @Unique
    private final ModelSpinAttack aqua$spinAttackModel = new ModelSpinAttack();

    public RenderPlayerMixin(ModelBase modelBaseIn, float shadowSizeIn) {

        super(modelBaseIn, shadowSizeIn);
    }

    @Inject(method = "renderFirstPersonArm", at = @At("HEAD"))
    public void renderRightArm(EntityPlayer clientPlayer, CallbackInfo callbackInfo) {

        ModelBiped modelplayer = (ModelBiped) this.mainModel;
        ((IModelBipedSwimming) modelplayer).setSwimAnimation(0.0F);
    }

    @SuppressWarnings("ConstantConditions")
    @Inject(method = "rotateCorpse(Lnet/minecraft/client/entity/AbstractClientPlayer;FFF)V", at = @At("TAIL"))
    protected void applyRotations(AbstractClientPlayer entityLiving, float p_77043_2_, float rotationYaw,
        float partialTicks, CallbackInfo callbackInfo) {

        IPlayerResizeable resizeable = (IPlayerResizeable) entityLiving;
        if (resizeable.isSpinAttacking()) {
            // Exact Minecraft 26.4 AvatarRenderer.setupRotations for Riptide auto-spin attack:
            GL11.glRotatef(-90.0F - entityLiving.rotationPitch, 1.0F, 0.0F, 0.0F);
            GL11.glRotatef((entityLiving.ticksExisted + partialTicks) * -75.0F, 0.0F, 1.0F, 0.0F);
            return;
        }

        if (!EFRIntegration.isElytraFlying(entityLiving)) {

            float f = resizeable.getSwimAnimation(partialTicks);
            float f3 = entityLiving.isInWater() ? -90.0F - entityLiving.rotationPitch : -90.0F;
            float f4 = MathHelperNew.lerp(f, 0.0F, f3);
            GL11.glRotatef(f4, 1.0F, 0.0F, 0.0F);

            if (resizeable.isActuallySwimming()) {
                GL11.glTranslatef(0.0F, -1.0F, 0.3F);

            }
        }
    }

    @Inject(
        method = "renderEquippedItems(Lnet/minecraft/client/entity/AbstractClientPlayer;F)V",
        require = 0,
        at = @At("TAIL"))
    protected void aqua$renderRiptideVortex(AbstractClientPlayer player, float partialTicks, CallbackInfo ci) {
        if (!((IPlayerResizeable) player).isSpinAttacking()) return;
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(AQUA$RIPTIDE_TEXTURE);
        GL11.glPushMatrix();
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        this.aqua$spinAttackModel.renderVortex(player.ticksExisted + partialTicks, 0.0625F);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glPopMatrix();
    }

}
