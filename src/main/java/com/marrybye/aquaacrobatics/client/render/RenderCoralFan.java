package com.marrybye.aquaacrobatics.client.render;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;

import com.marrybye.aquaacrobatics.common.block.AquaRenderTypes;
import com.marrybye.aquaacrobatics.common.block.BlockCoralWallFan;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;

/**
 * Coral fan renderer ported directly from Minecraft 26.4 {@code coral_fan.json} and {@code coral_wall_fan.json}.
 *
 * <p>
 * A floor fan is four 16x16 petals hinged on the block centre lines at y=0 and tilted 22.5 degrees upwards
 * ({@code rescale: false}). A wall fan is two 16x16 planes spanning the full cell from the supporting wall to the
 * opposite face, rotated +/-22.5 degrees around a pivot 2 pixels in front of the wall ({@code rescale: true}). Both
 * models place the bottom edge of the texture (the stem) at the hinge/wall and use {@code shade_direction_override: up}
 * shading. Inventory items use the flat 2D texture, matching {@code item/generated}.
 */
public class RenderCoralFan implements ISimpleBlockRenderingHandler {

    private static final double RAD_22_5 = Math.toRadians(22.5D);
    private static final double SIN = Math.sin(RAD_22_5);
    private static final double COS = Math.cos(RAD_22_5);
    private static final double TAN = Math.tan(RAD_22_5);

    /** Floor petals are 16 px long with rescale=false: reach cos(22.5), rise sin(22.5). */
    private static final double FLOOR_REACH = COS;
    private static final double FLOOR_RISE = SIN;

    /** Wall planes rotate around a pivot 2 px from the wall with rescale=true, spanning the full 16 px cell. */
    private static final double WALL_PIVOT = 2.0D / 16.0D;
    private static final double WALL_BACK_RISE = WALL_PIVOT * TAN;
    private static final double WALL_FRONT_RISE = (1.0D - WALL_PIVOT) * TAN;

    @Override
    public void renderInventoryBlock(Block block, int metadata, int modelId, RenderBlocks renderer) {
        // Rendered as a 2D flat sprite (shouldRender3DInInventory == false), matching 26.4 item/generated.
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId,
        RenderBlocks renderer) {
        int meta = world.getBlockMetadata(x, y, z);
        IIcon icon = renderer.hasOverrideBlockTexture() ? renderer.overrideBlockTexture : block.getIcon(0, meta);
        if (icon == null) {
            return true;
        }
        Tessellator tessellator = Tessellator.instance;
        tessellator.setBrightness(block.getMixedBrightnessForBlock(world, x, y, z));
        tessellator.setColorOpaque_F(1.0F, 1.0F, 1.0F);
        if (block instanceof BlockCoralWallFan) {
            drawWallFan(tessellator, icon, x, y, z, ((BlockCoralWallFan) block).getFacing());
        } else {
            drawFloorFan(tessellator, icon, x, y, z);
        }
        return true;
    }

    private static void drawFloorFan(Tessellator tessellator, IIcon icon, double x, double y, double z) {
        addFloorPetal(tessellator, icon, x, y, z, 1.0D, 0.0D);
        addFloorPetal(tessellator, icon, x, y, z, -1.0D, 0.0D);
        addFloorPetal(tessellator, icon, x, y, z, 0.0D, 1.0D);
        addFloorPetal(tessellator, icon, x, y, z, 0.0D, -1.0D);
    }

    /** One floor petal: hinged on the centre line across the block, rising outward along {@code (dx, dz)}. */
    private static void addFloorPetal(Tessellator tessellator, IIcon icon, double x, double y, double z, double dx,
        double dz) {
        double cx = x + 0.5D;
        double cz = z + 0.5D;
        double lx = dz;
        double lz = -dx;
        double tipX = cx + dx * FLOOR_REACH;
        double tipZ = cz + dz * FLOOR_REACH;
        double tipY = y + FLOOR_RISE;
        addDoubleSidedQuad(
            tessellator,
            icon,
            cx - lx * 0.5D,
            y,
            cz - lz * 0.5D,
            cx + lx * 0.5D,
            y,
            cz + lz * 0.5D,
            tipX + lx * 0.5D,
            tipY,
            tipZ + lz * 0.5D,
            tipX - lx * 0.5D,
            tipY,
            tipZ - lz * 0.5D);
    }

    /**
     * Draws a wall fan pointing outward in {@code facing} (matching 26.4 {@code BaseCoralWallFanBlock.FACING}).
     */
    private static void drawWallFan(Tessellator tessellator, IIcon icon, int x, int y, int z, ForgeDirection facing) {
        double outX = 0.0D;
        double outZ = 0.0D;
        double wallX = x + 0.5D;
        double wallZ = z + 0.5D;
        switch (facing) {
            case NORTH: // points -Z, attached to south wall (z + 1)
                outZ = -1.0D;
                wallZ = z + 1.0D;
                break;
            case SOUTH: // points +Z, attached to north wall (z)
                outZ = 1.0D;
                wallZ = z;
                break;
            case WEST: // points -X, attached to east wall (x + 1)
                outX = -1.0D;
                wallX = x + 1.0D;
                break;
            case EAST: // points +X, attached to west wall (x)
            default:
                outX = 1.0D;
                wallX = x;
                break;
        }
        double lx = -outZ;
        double lz = outX;
        double centerY = y + 0.5D;
        addWallPlane(tessellator, icon, wallX, centerY, wallZ, outX, outZ, lx, lz, 1.0D);
        addWallPlane(tessellator, icon, wallX, centerY, wallZ, outX, outZ, lx, lz, -1.0D);
    }

    private static void addWallPlane(Tessellator tessellator, IIcon icon, double wallX, double centerY, double wallZ,
        double outX, double outZ, double lx, double lz, double sign) {
        double wallY = centerY - sign * WALL_BACK_RISE;
        double tipX = wallX + outX;
        double tipY = centerY + sign * WALL_FRONT_RISE;
        double tipZ = wallZ + outZ;

        addDoubleSidedQuad(
            tessellator,
            icon,
            wallX - lx * 0.5D,
            wallY,
            wallZ - lz * 0.5D,
            wallX + lx * 0.5D,
            wallY,
            wallZ + lz * 0.5D,
            tipX + lx * 0.5D,
            tipY,
            tipZ + lz * 0.5D,
            tipX - lx * 0.5D,
            tipY,
            tipZ - lz * 0.5D);
    }

    /**
     * Adds one double-sided quad with upward normal (matching 26.4 {@code shade_direction_override: "up"}). The bottom
     * edge of the texture (stem) sits on the first two points, the top edge (outer rim) on the last two.
     */
    private static void addDoubleSidedQuad(Tessellator tessellator, IIcon icon, double x0, double y0, double z0,
        double x1, double y1, double z1, double x2, double y2, double z2, double x3, double y3, double z3) {
        double uMin = icon.getMinU();
        double uMax = icon.getMaxU();
        double vBottom = icon.getMaxV();
        double vTop = icon.getMinV();

        tessellator.setNormal(0.0F, 1.0F, 0.0F);
        tessellator.addVertexWithUV(x0, y0, z0, uMin, vBottom);
        tessellator.addVertexWithUV(x1, y1, z1, uMax, vBottom);
        tessellator.addVertexWithUV(x2, y2, z2, uMax, vTop);
        tessellator.addVertexWithUV(x3, y3, z3, uMin, vTop);

        tessellator.addVertexWithUV(x3, y3, z3, uMin, vTop);
        tessellator.addVertexWithUV(x2, y2, z2, uMax, vTop);
        tessellator.addVertexWithUV(x1, y1, z1, uMax, vBottom);
        tessellator.addVertexWithUV(x0, y0, z0, uMin, vBottom);
    }

    @Override
    public boolean shouldRender3DInInventory(int modelId) {
        return false;
    }

    @Override
    public int getRenderId() {
        return AquaRenderTypes.coralFan;
    }
}
