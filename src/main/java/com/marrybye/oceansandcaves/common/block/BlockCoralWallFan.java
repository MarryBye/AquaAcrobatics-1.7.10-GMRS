package com.marrybye.oceansandcaves.common.block;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Wall-mounted coral fan ({@code CoralWallFanBlock} / {@code BaseCoralWallFanBlock} in Minecraft 26.4).
 *
 * <p>
 * Registered once per horizontal direction so all ten colour/dead variants fit in 4-bit metadata without losing facing.
 * Shares its item form with {@link ModBlocks#coralFan} via {@code ItemBlockCoralFan}.
 */
public class BlockCoralWallFan extends BlockCoralFan {

    /**
     * Direction the fan faces outward from its supporting wall (matches 26.4
     * {@code HorizontalDirectionalBlock.FACING}).
     */
    private final ForgeDirection facing;

    public BlockCoralWallFan(ForgeDirection facing) {
        super();
        this.facing = facing;
        // Matches Minecraft 26.4 BaseCoralWallFanBlock.SHAPES = Shapes.rotateHorizontal(Block.boxZ(16.0, 8.0, 5.0,
        // 16.0)).
        switch (facing) {
            case NORTH:
                setBlockBounds(0.0F, 4.0F / 16.0F, 5.0F / 16.0F, 1.0F, 12.0F / 16.0F, 1.0F);
                break;
            case SOUTH:
                setBlockBounds(0.0F, 4.0F / 16.0F, 0.0F, 1.0F, 12.0F / 16.0F, 11.0F / 16.0F);
                break;
            case WEST:
                setBlockBounds(5.0F / 16.0F, 4.0F / 16.0F, 0.0F, 1.0F, 12.0F / 16.0F, 1.0F);
                break;
            case EAST:
            default:
                setBlockBounds(0.0F, 4.0F / 16.0F, 0.0F, 11.0F / 16.0F, 12.0F / 16.0F, 1.0F);
                break;
        }
    }

    public ForgeDirection getFacing() {
        return facing;
    }

    @Override
    public boolean canBlockStay(World world, int x, int y, int z) {
        ForgeDirection wallDir = facing.getOpposite();
        int wx = x + wallDir.offsetX;
        int wz = z + wallDir.offsetZ;
        return world.getBlock(wx, y, wz)
            .isSideSolid(world, wx, y, wz, facing);
    }

    @Override
    protected ItemStack createStackedBlock(int meta) {
        return new ItemStack(ModBlocks.coralFan, 1, meta & 15);
    }

    @Override
    public ItemStack getPickBlock(MovingObjectPosition target, World world, int x, int y, int z, EntityPlayer player) {
        return new ItemStack(ModBlocks.coralFan, 1, world.getBlockMetadata(x, y, z) & 15);
    }

    @SuppressWarnings("rawtypes")
    @Override
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        // Wall fans share the coralFan item; they have no separate creative entries.
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        // Reuse ModBlocks.coralFan icons.
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        return ModBlocks.coralFan.getIcon(side, meta);
    }
}
