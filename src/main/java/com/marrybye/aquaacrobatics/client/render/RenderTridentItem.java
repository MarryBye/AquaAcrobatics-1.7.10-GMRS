package com.marrybye.aquaacrobatics.client.render;

import java.lang.reflect.Field;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Timer;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;

import com.marrybye.aquaacrobatics.client.model.ModelTrident;
import com.marrybye.aquaacrobatics.common.entity.EntityDrowned;

/**
 * Exact port of Minecraft 26.4 trident held rendering: {@code FirstPersonHandsAndItemsRenderer} (case {@code TRIDENT}),
 * {@code ItemInHandLayer}, {@code ItemTransform.apply}, {@code TridentSpecialRenderer.DEFAULT_TRANSFORMATION}, and the
 * exact display transforms from {@code trident_in_hand.json} and {@code trident_throwing.json}.
 */
public class RenderTridentItem implements IItemRenderer {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "aquaacrobatics:textures/entity/trident/trident.png");
    private static final Field MC_TIMER_FIELD = resolveTimerField();
    private final ModelTrident model = new ModelTrident();

    private static Field resolveTimerField() {
        for (String name : new String[] { "timer", "field_71428_T" }) {
            try {
                Field f = Minecraft.class.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {}
        }
        return null;
    }

    private static float getPartialTicks() {
        if (MC_TIMER_FIELD == null) return 0.0F;
        try {
            Object t = MC_TIMER_FIELD.get(Minecraft.getMinecraft());
            if (t instanceof Timer) {
                return ((Timer) t).renderPartialTicks;
            }
        } catch (IllegalAccessException ignored) {}
        return 0.0F;
    }

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return type == ItemRenderType.EQUIPPED || type == ItemRenderType.EQUIPPED_FIRST_PERSON
            || type == ItemRenderType.ENTITY;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        if (type == ItemRenderType.ENTITY) {
            return helper == ItemRendererHelper.ENTITY_ROTATION || helper == ItemRendererHelper.ENTITY_BOBBING;
        }
        if (type == ItemRenderType.EQUIPPED || type == ItemRenderType.EQUIPPED_FIRST_PERSON) {
            // Returning true for EQUIPPED_BLOCK skips ForgeHooksClient.renderEquippedItem's 2D-sprite pre-transforms
            // (translate(0,-0.3,0), scale(1.5), rotY(50), rotZ(335), translate(-0.9375,-0.0625,0)) and only applies
            // translate(-0.5, -0.5, -0.5), which we cancel cleanly with translate(0.5, 0.5, 0.5).
            return helper == ItemRendererHelper.EQUIPPED_BLOCK;
        }
        return false;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(TEXTURE);
        GL11.glPushMatrix();
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);

        EntityLivingBase holder = data != null && data.length > 1 && data[1] instanceof EntityLivingBase
            ? (EntityLivingBase) data[1]
            : null;
        boolean playerCharging = holder instanceof EntityPlayer && ((EntityPlayer) holder).getItemInUseCount() > 0;
        boolean drownedCharging = holder instanceof EntityDrowned && ((EntityDrowned) holder).isChargingTrident();
        boolean charging = playerCharging || drownedCharging;

        if (type == ItemRenderType.EQUIPPED_FIRST_PERSON) {
            // Cancel ForgeHooksClient's EQUIPPED_BLOCK translate(-0.5, -0.5, -0.5).
            GL11.glTranslatef(0.5F, 0.5F, 0.5F);
            // 1.7.10 ItemRenderer already applied:
            // translate(0.56F, -0.52F - (1 - equipProgress) * 0.6F, -0.72F) -> rotateY(45) -> swing -> scale(0.4F).
            // Notice translate(0.56, -0.52 - ..., -0.72) is identical to 26.4 applyItemArmTransform!
            // Undo scale(0.4F) and rotateY(45) to land directly in 26.4 post-applyItemArmTransform space.
            GL11.glScalef(2.5F, 2.5F, 2.5F);
            GL11.glRotatef(-45.0F, 0.0F, 1.0F, 0.0F);

            if (playerCharging) {
                EntityPlayer player = (EntityPlayer) holder;
                float partialTicks = getPartialTicks();
                // Exact 26.4 FirstPersonHandsAndItemsRenderer case TRIDENT:
                GL11.glTranslatef(-0.5F, 0.7F, 0.1F);
                GL11.glRotatef(-55.0F, 1.0F, 0.0F, 0.0F);
                GL11.glRotatef(35.3F, 0.0F, 1.0F, 0.0F);
                GL11.glRotatef(-9.785F, 0.0F, 0.0F, 1.0F);
                float timeHeld = (float) item.getMaxItemUseDuration()
                    - ((float) player.getItemInUseCount() - partialTicks + 1.0F);
                float power = timeHeld / 10.0F;
                if (power > 1.0F) power = 1.0F;
                if (power > 0.1F) {
                    float shake = MathHelper.sin((timeHeld - 0.1F) * 1.3F) * (power - 0.1F);
                    GL11.glTranslatef(0.0F, shake * 0.004F, 0.0F);
                }
                GL11.glTranslatef(0.0F, 0.0F, power * 0.2F);
                GL11.glScalef(1.0F, 1.0F, 1.0F + power * 0.2F);
                GL11.glRotatef(-45.0F, 0.0F, 1.0F, 0.0F);
            }

            // Exact 26.4 trident_in_hand.json / trident_throwing.json firstperson_righthand:
            // rotation [0, -90, 25], translation [-3, 17, 1], scale [1, 1, 1] + translate(-0.5) + scale(1, -1, -1).
            applyItemTransform(-3.0F, 17.0F, 1.0F, 0.0F, -90.0F, 25.0F, 1.0F);
            model.render(null, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0625F);
        } else if (type == ItemRenderType.EQUIPPED) {
            // Cancel ForgeHooksClient's EQUIPPED_BLOCK translate(-0.5, -0.5, -0.5).
            GL11.glTranslatef(0.5F, 0.5F, 0.5F);
            // 1.7.10 RenderPlayer & RenderBiped already applied:
            // bipedRightArm.postRender(0.0625F) -> translate(-0.0625, 0.4375, 0.0625)
            // -> translate(0, 0.1875, 0) -> scale(0.625, -0.625, 0.625) -> rotX(-100) -> rotY(45).
            // Undo back to pure bipedRightArm.postRender(0.0625F) (= 26.4 HumanoidModel.translateToHand):
            GL11.glRotatef(-45.0F, 0.0F, 1.0F, 0.0F);
            GL11.glRotatef(100.0F, 1.0F, 0.0F, 0.0F);
            GL11.glScalef(1.6F, -1.6F, 1.6F);
            GL11.glTranslatef(0.0F, -0.1875F, 0.0F);
            GL11.glTranslatef(0.0625F, -0.4375F, -0.0625F);

            // Exact 26.4 ItemInHandLayer.submitArmWithItem for right hand:
            GL11.glRotatef(-90.0F, 1.0F, 0.0F, 0.0F);
            GL11.glRotatef(180.0F, 0.0F, 1.0F, 0.0F);
            GL11.glTranslatef(1.0F / 16.0F, 2.0F / 16.0F, -10.0F / 16.0F);

            if (charging) {
                // Exact 26.4 trident_throwing.json thirdperson_righthand:
                // rotation [0, 90, 180], translation [8, -17, 9], scale [1, 1, 1].
                applyItemTransform(8.0F, -17.0F, 9.0F, 0.0F, 90.0F, 180.0F, 1.0F);
            } else {
                // Exact 26.4 trident_in_hand.json thirdperson_righthand:
                // rotation [0, 60, 0], translation [11, 17, -2], scale [1, 1, 1].
                applyItemTransform(11.0F, 17.0F, -2.0F, 0.0F, 60.0F, 0.0F, 1.0F);
            }
            model.render(null, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0625F);
        } else if (type == ItemRenderType.ENTITY) {
            // Exact 26.4 trident_in_hand.json ground: translation [4, 4, 2], scale [0.25, 0.25, 0.25].
            applyItemTransform(4.0F, 4.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.25F);
            model.render(null, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0625F);
        }
        GL11.glPopMatrix();
    }

    /**
     * Exact equivalent of 26.4 {@code ItemTransform.apply(false)} followed by
     * {@code TridentSpecialRenderer.DEFAULT_TRANSFORMATION} ({@code scale(1, -1, -1)}).
     */
    private static void applyItemTransform(float tx, float ty, float tz, float rx, float ry, float rz, float scale) {
        GL11.glTranslatef(tx / 16.0F, ty / 16.0F, tz / 16.0F);
        if (rx != 0.0F) GL11.glRotatef(rx, 1.0F, 0.0F, 0.0F);
        if (ry != 0.0F) GL11.glRotatef(ry, 0.0F, 1.0F, 0.0F);
        if (rz != 0.0F) GL11.glRotatef(rz, 0.0F, 0.0F, 1.0F);
        if (scale != 1.0F) GL11.glScalef(scale, scale, scale);
        GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
        GL11.glScalef(1.0F, -1.0F, -1.0F);
    }
}
