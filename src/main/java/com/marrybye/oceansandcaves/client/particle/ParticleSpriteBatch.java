package com.marrybye.oceansandcaves.client.particle;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;

/**
 * Holds all particles with textures of their own and draws them at once. 1.7.10 draws particles before the water and
 * without depth, so the water behind a geyser would cover it. Here solid pixels write depth, as in 26.4.
 */
final class ParticleSpriteBatch extends EntityFX {

    private static final int MAX_PARTICLES = 4000;

    private static ParticleSpriteBatch current;

    private final List<ParticleSprite> sprites = new ArrayList<>();

    private ParticleSpriteBatch(World world) {
        super(world, 0.0D, 0.0D, 0.0D);
    }

    static void add(ParticleSprite sprite) {
        if (current == null || current.isDead || current.worldObj != sprite.worldObj) {
            current = new ParticleSpriteBatch(sprite.worldObj);
            Minecraft.getMinecraft().effectRenderer.addEffect(current);
        }
        if (current.sprites.size() >= MAX_PARTICLES) current.sprites.remove(0);
        current.sprites.add(sprite);
    }

    @Override
    public int getFXLayer() {
        return 3;
    }

    @Override
    public void onUpdate() {
        // Particles may add others while they tick.
        for (int i = 0; i < sprites.size(); i++) sprites.get(i)
            .onUpdate();
        sprites.removeIf(sprite -> sprite.isDead);
        if (sprites.isEmpty() || worldObj != Minecraft.getMinecraft().theWorld) setDead();
    }

    @Override
    public void renderParticle(Tessellator tessellator, float partialTicks, float rotationX, float rotationXZ,
        float rotationZ, float rotationYZ, float rotationXY) {
        EntityLivingBase viewer = Minecraft.getMinecraft().renderViewEntity;
        if (viewer == null || sprites.isEmpty()) return;
        interpPosX = viewer.lastTickPosX + (viewer.posX - viewer.lastTickPosX) * partialTicks;
        interpPosY = viewer.lastTickPosY + (viewer.posY - viewer.lastTickPosY) * partialTicks;
        interpPosZ = viewer.lastTickPosZ + (viewer.posZ - viewer.lastTickPosZ) * partialTicks;
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(TextureMap.locationBlocksTexture);
        RenderHelper.disableStandardItemLighting();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
        GL11.glDepthMask(true);
        draw(tessellator, partialTicks, true);
        GL11.glDepthMask(false);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.003921569F);
        draw(tessellator, partialTicks, false);
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
    }

    private void draw(Tessellator tessellator, float partialTicks, boolean solid) {
        tessellator.startDrawingQuads();
        for (ParticleSprite sprite : sprites) {
            if (sprite.isDead || sprite.isSolid() != solid) continue;
            tessellator.setBrightness(sprite.getBrightnessForRender(partialTicks));
            sprite.renderParticle(
                tessellator,
                partialTicks,
                ActiveRenderInfo.rotationX,
                ActiveRenderInfo.rotationXZ,
                ActiveRenderInfo.rotationZ,
                ActiveRenderInfo.rotationYZ,
                ActiveRenderInfo.rotationXY);
        }
        tessellator.draw();
    }
}
