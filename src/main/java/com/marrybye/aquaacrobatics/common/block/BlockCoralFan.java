package com.marrybye.aquaacrobatics.common.block;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Floor coral fan ({@code CoralFanBlock} / {@code BaseCoralFanBlock} in Minecraft 26.4).
 *
 * <p>
 * Renders as four tilted petals hinged on the block centre lines. Wall-mounted fans use {@link BlockCoralWallFan} so
 * their facing is stored in the block id instead of overflowing 1.7.10's 4-bit metadata.
 */
public class BlockCoralFan extends BlockCoralPlant {

    @SideOnly(Side.CLIENT)
    private IIcon[] fanIcons;

    public BlockCoralFan() {
        super();
        // Matches Minecraft 26.4 BaseCoralFanBlock.SHAPE = Block.column(12.0, 0.0, 4.0).
        setBlockBounds(2.0F / 16.0F, 0.0F, 2.0F / 16.0F, 14.0F / 16.0F, 4.0F / 16.0F, 14.0F / 16.0F);
    }

    @Override
    public int getRenderType() {
        return AquaRenderTypes.coralFan;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        fanIcons = new IIcon[VARIANTS];
        for (int i = 0; i < COLOURS; i++) {
            fanIcons[i] = register.registerIcon("aquaacrobatics:" + BlockCoral.COLOUR_NAMES[i] + "_coral_fan");
            fanIcons[i + COLOURS] = register
                .registerIcon("aquaacrobatics:dead_" + BlockCoral.COLOUR_NAMES[i] + "_coral_fan");
        }
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        int safe = meta & 15;
        if (safe >= fanIcons.length) safe = 0;
        return fanIcons[safe];
    }
}
