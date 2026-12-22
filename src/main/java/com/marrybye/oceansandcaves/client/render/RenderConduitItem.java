package com.marrybye.oceansandcaves.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.marrybye.oceansandcaves.client.model.ModelConduit;

/**
 * Renders the conduit item as its closed nautilus shell cube ({@code base.png}, matching Minecraft 26.4
 * {@code ConduitSpecialRenderer}) across inventory, first-person, third-person, and dropped entity views.
 */
public class RenderConduitItem implements IItemRenderer {

    private static final ResourceLocation SHELL = new ResourceLocation(
        "oceansandcaves:textures/entity/conduit/base.png");
    private final ModelConduit model = new ModelConduit();

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return type == ItemRenderType.INVENTORY || type == ItemRenderType.EQUIPPED
            || type == ItemRenderType.EQUIPPED_FIRST_PERSON
            || type == ItemRenderType.ENTITY;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        if (type == ItemRenderType.ENTITY) {
            return helper == ItemRendererHelper.ENTITY_ROTATION || helper == ItemRendererHelper.ENTITY_BOBBING;
        }
        if (type == ItemRenderType.EQUIPPED || type == ItemRenderType.EQUIPPED_FIRST_PERSON) {
            return helper == ItemRendererHelper.EQUIPPED_BLOCK;
        }
        return false;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(SHELL);
        // Inventory block icons rely on GL_RESCALE_NORMAL staying enabled across slots. Restore the caller's GL state
        // so rendering the conduit in the creative tab cannot break lighting of the blocks drawn after it.
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);

        if (type == ItemRenderType.INVENTORY) {
            GL11.glTranslatef(8.0F, 8.0F, 0.0F);
            GL11.glScalef(22.0F, 22.0F, 22.0F);
            GL11.glRotatef(30.0F, 1.0F, 0.0F, 0.0F);
            GL11.glRotatef(225.0F, 0.0F, 1.0F, 0.0F);
        } else if (type == ItemRenderType.EQUIPPED || type == ItemRenderType.EQUIPPED_FIRST_PERSON) {
            GL11.glTranslatef(0.5F, 0.5F, 0.5F);
            GL11.glScalef(1.0F, -1.0F, -1.0F);
        } else if (type == ItemRenderType.ENTITY) {
            GL11.glScalef(0.8F, -0.8F, -0.8F);
        }

        model.renderShell(0.0625F);
        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }
}
