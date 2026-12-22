package com.marrybye.oceansandcaves.client.render;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;

import org.lwjgl.opengl.GL11;

import com.marrybye.oceansandcaves.common.block.cave.ICaveModel;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Draws the blocks that use a model of {@link CaveModels}. */
@SideOnly(Side.CLIENT)
public class RenderCaveModel implements ISimpleBlockRenderingHandler {

    private final int renderId;
    private final boolean modelItem;

    public RenderCaveModel(int renderId, boolean modelItem) {
        this.renderId = renderId;
        this.modelItem = modelItem;
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId,
        RenderBlocks renderer) {
        if (!(block instanceof ICaveModel model)) return false;
        int meta = world.getBlockMetadata(x, y, z);
        CaveModels.Quad[] quads = CaveModels.get(model.getModel(world, x, y, z, meta), model.getModelRotation(meta));
        if (quads == null) return false;
        Tessellator tessellator = TessellatorAccess.current();
        double left = x + model.getOffsetX(x, z);
        double front = z + model.getOffsetZ(x, z);
        int brightness = block.getMixedBrightnessForBlock(world, x, y, z);
        boolean rendered = false;
        for (CaveModels.Quad quad : quads) {
            int light = brightness;
            if (quad.cull >= 0) {
                ForgeDirection side = ForgeDirection.getOrientation(quad.cull);
                int nx = x + side.offsetX;
                int ny = y + side.offsetY;
                int nz = z + side.offsetZ;
                if (!renderer.renderAllFaces && world.getBlock(nx, ny, nz)
                    .isOpaqueCube()) continue;
                light = block.getMixedBrightnessForBlock(world, nx, ny, nz);
            }
            tessellator.setBrightness(light);
            tessellator.setColorOpaque_F(quad.shade, quad.shade, quad.shade);
            draw(tessellator, quad, left, y, front, renderer.overrideBlockTexture);
            rendered = true;
        }
        return rendered;
    }

    private static void draw(Tessellator tessellator, CaveModels.Quad quad, double x, double y, double z,
        IIcon override) {
        IIcon icon = override != null ? override : quad.icon;
        for (int i = 0; i < 4; i++) {
            tessellator.addVertexWithUV(
                x + quad.x[i],
                y + quad.y[i],
                z + quad.z[i],
                icon.getInterpolatedU(quad.u[i]),
                icon.getInterpolatedV(quad.v[i]));
        }
    }

    @Override
    public void renderInventoryBlock(Block block, int metadata, int modelId, RenderBlocks renderer) {
        if (!(block instanceof ICaveModel model)) return;
        drawAlone(model.getModel(null, 0, 0, 0, metadata), 0, renderer.overrideBlockTexture);
    }

    /** Draws a model around the current origin, for items and falling blocks. */
    static void drawAlone(String name, int rotation, IIcon override) {
        CaveModels.Quad[] quads = CaveModels.get(name, rotation);
        if (quads == null) return;
        GL11.glPushMatrix();
        GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        for (CaveModels.Quad quad : quads) {
            tessellator.setNormal(quad.normalX, quad.normalY, quad.normalZ);
            draw(tessellator, quad, 0.0D, 0.0D, 0.0D, override);
        }
        tessellator.draw();
        GL11.glPopMatrix();
    }

    @Override
    public boolean shouldRender3DInInventory(int modelId) {
        return modelItem;
    }

    @Override
    public int getRenderId() {
        return renderId;
    }
}
