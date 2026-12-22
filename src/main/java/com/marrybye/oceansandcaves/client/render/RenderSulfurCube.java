package com.marrybye.oceansandcaves.client.render;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.marrybye.oceansandcaves.client.model.ModelSulfurCube;
import com.marrybye.oceansandcaves.common.entity.EntitySulfurCube;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** 26.4 {@code SulfurCubeRenderer} with its inner layer: a see-through shell around a core or the swallowed block. */
@SideOnly(Side.CLIENT)
public class RenderSulfurCube extends RenderLiving {

    private static final String PATH = "oceansandcaves:textures/entity/sulfur_cube/sulfur_cube_";
    private static final ResourceLocation OUTER = new ResourceLocation(PATH + "outer.png");
    private static final ResourceLocation OUTER_SMALL = new ResourceLocation(PATH + "outer_small.png");
    private static final ResourceLocation INNER = new ResourceLocation(PATH + "inner.png");
    private static final ResourceLocation INNER_SMALL = new ResourceLocation(PATH + "inner_small.png");
    /** 1.7.10 lifts every model by a bit more than 26.4. */
    private static final float LIFT = 1.5078125F - 1.501F;

    private final ModelSulfurCube outer = new ModelSulfurCube(128, 0, 18);
    private final ModelSulfurCube inner = new ModelSulfurCube(128, 36, 16);
    private final ModelSulfurCube outerSmall = new ModelSulfurCube(64, 0, 10);
    private final ModelSulfurCube innerSmall = new ModelSulfurCube(64, 20, 8);
    private final RenderBlocks blocks = new RenderBlocks();
    private float partialTicks;

    public RenderSulfurCube() {
        super(new ModelSulfurCube(128, 0, 18), 0.5F);
    }

    @Override
    public void doRender(EntityLiving entity, double x, double y, double z, float yaw, float partialTicks) {
        this.mainModel = entity.isChild() ? this.outerSmall : this.outer;
        this.shadowSize = entity.isChild() ? 0.25F : 0.5F;
        this.partialTicks = partialTicks;
        super.doRender(entity, x, y, z, yaw, partialTicks);
    }

    private static float fuse(EntitySulfurCube cube, float partialTicks) {
        return cube.isPrimed() ? cube.getFuse() - partialTicks + 1.0F : 0.0F;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase entity, float partialTicks) {
        EntitySulfurCube cube = (EntitySulfurCube) entity;
        boolean child = cube.isChild();
        float size = cube.getSize() * 0.999F;
        float squish = cube.hasBlock() ? 0.0F
            : (cube.oldSquish + (cube.squish - cube.oldSquish) * partialTicks) / (cube.getSize() * 0.5F + 1.0F);
        float width = 1.0F / (squish + 1.0F);
        GL11.glScalef(width * size, size / width, width * size);
        float fuse = fuse(cube, partialTicks);
        if (fuse > 0.0F && fuse < 10.0F) {
            float swell = 1.0F - fuse / 10.0F;
            swell *= swell;
            float scale = 1.0F + swell * swell * 0.3F;
            GL11.glScalef(scale, scale, scale);
        }
        float scale = child ? 1.0F : 0.5F;
        GL11.glScalef(scale, scale, scale);
        GL11.glTranslatef(0.0F, (child ? 1.24F : 0.98F) - (cube.isInvisible() ? 0.0F : 0.0625F) + LIFT, 0.0F);
    }

    @Override
    protected void renderModel(EntityLivingBase entity, float limbSwing, float limbAmount, float age, float headYaw,
        float headPitch, float scale) {
        EntitySulfurCube cube = (EntitySulfurCube) entity;
        ItemStack block = cube.getSwallowed();
        if (block != null) {
            renderBlock(cube, block);
        } else if (!cube.isInvisible()) {
            bind(cube.isChild() ? INNER_SMALL : INNER);
            blend(true);
            (cube.isChild() ? this.innerSmall : this.inner)
                .render(entity, limbSwing, limbAmount, age, headYaw, headPitch, scale);
            blend(false);
        }
        if (cube.isInvisible()) {
            super.renderModel(entity, limbSwing, limbAmount, age, headYaw, headPitch, scale);
            return;
        }
        blend(true);
        super.renderModel(entity, limbSwing, limbAmount, age, headYaw, headPitch, scale);
        blend(false);
    }

    private static void blend(boolean on) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        if (on) {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        } else {
            GL11.glDisable(GL11.GL_BLEND);
        }
    }

    private void renderBlock(EntitySulfurCube cube, ItemStack stack) {
        Block block = Block.getBlockFromItem(stack.getItem());
        int meta = stack.getItem()
            .getMetadata(stack.getItemDamage());
        GL11.glPushMatrix();
        GL11.glRotatef(180.0F, 1.0F, 0.0F, 0.0F);
        GL11.glTranslatef(0.0F, -0.018F, 0.0F);
        bind(TextureMap.locationBlocksTexture);
        boolean seeThrough = block.getRenderBlockPass() != 0;
        blend(seeThrough);
        this.blocks.useInventoryTint = true;
        this.blocks.renderBlockAsItem(block, meta, 1.0F);
        blend(false);
        float fuse = fuse(cube, this.partialTicks);
        if (fuse > 0.0F && MathHelper.floor_float(fuse / 5.0F) % 2 == 0) {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_DST_ALPHA);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, (1.0F - Math.min(fuse, 100.0F) / 100.0F) * 0.8F);
            this.blocks.useInventoryTint = false;
            this.blocks.renderBlockAsItem(block, meta, 1.0F);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glEnable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
        }
        GL11.glPopMatrix();
    }

    private static void bind(ResourceLocation texture) {
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(texture);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return ((EntitySulfurCube) entity).isChild() ? OUTER_SMALL : OUTER;
    }
}
