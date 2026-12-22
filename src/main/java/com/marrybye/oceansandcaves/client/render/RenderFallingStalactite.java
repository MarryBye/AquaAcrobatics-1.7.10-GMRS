package com.marrybye.oceansandcaves.client.render;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.marrybye.oceansandcaves.common.block.cave.ICaveModel;
import com.marrybye.oceansandcaves.common.entity.EntityFallingStalactite;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class RenderFallingStalactite extends Render {

    public RenderFallingStalactite() {
        shadowSize = 0.5F;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        EntityFallingStalactite piece = (EntityFallingStalactite) entity;
        if (!(piece.getBlock() instanceof ICaveModel model)) return;
        bindEntityTexture(entity);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glDisable(GL11.GL_LIGHTING);
        RenderCaveModel
            .drawAlone(model.getModel(null, 0, 0, 0, piece.getMeta()), model.getModelRotation(piece.getMeta()), null);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TextureMap.locationBlocksTexture;
    }
}
