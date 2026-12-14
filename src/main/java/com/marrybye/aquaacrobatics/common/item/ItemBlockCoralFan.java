package com.marrybye.aquaacrobatics.common.item;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.marrybye.aquaacrobatics.common.block.IWaterCellBlock;
import com.marrybye.aquaacrobatics.common.block.ModBlocks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Places a floor coral fan or wall coral fan from a single item, matching Minecraft 26.4
 * {@code StandingAndWallBlockItem}.
 */
public class ItemBlockCoralFan extends ItemBlockCoral {

    public ItemBlockCoralFan(Block block) {
        super(block);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public boolean func_150936_a(World world, int x, int y, int z, int side, EntityPlayer player, ItemStack stack) {
        int[] target = resolveTarget(world, x, y, z, side);
        if (!isReplaceableForCoral(world, target[0], target[1], target[2])) {
            return false;
        }
        return choosePlacementBlock(world, player, target[0], target[1], target[2], side) != null;
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (stack.stackSize <= 0) {
            return false;
        }

        int[] target = resolveTarget(world, x, y, z, side);
        int targetX = target[0];
        int targetY = target[1];
        int targetZ = target[2];

        if (!player.canPlayerEdit(targetX, targetY, targetZ, side, stack)) {
            return false;
        }

        if (!isReplaceableForCoral(world, targetX, targetY, targetZ)) {
            return false;
        }

        Block chosen = choosePlacementBlock(world, player, targetX, targetY, targetZ, side);
        if (chosen == null) {
            return false;
        }

        int meta = stack.getItemDamage() & 15;
        if (!world.setBlock(targetX, targetY, targetZ, chosen, meta, 3)) {
            return false;
        }

        world.playSoundEffect(
            targetX + 0.5D,
            targetY + 0.5D,
            targetZ + 0.5D,
            chosen.stepSound.func_150496_b(),
            (chosen.stepSound.getVolume() + 1.0F) / 2.0F,
            chosen.stepSound.getPitch() * 0.8F);
        if (!player.capabilities.isCreativeMode) {
            stack.stackSize--;
        }
        return true;
    }

    private static int[] resolveTarget(World world, int x, int y, int z, int side) {
        Block clicked = world.getBlock(x, y, z);
        if (!clicked.isReplaceable(world, x, y, z) || clicked.getMaterial() == Material.water) {
            ForgeDirection offset = ForgeDirection.getOrientation(side);
            return new int[] { x + offset.offsetX, y + offset.offsetY, z + offset.offsetZ };
        }
        return new int[] { x, y, z };
    }

    private static boolean isReplaceableForCoral(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        if (block instanceof IWaterCellBlock) {
            return false;
        }
        return block.getMaterial() == Material.water || block.isReplaceable(world, x, y, z);
    }

    /**
     * Picks the floor fan or a wall fan matching the clicked face, falling back to nearest valid support like 26.4
     * {@code StandingAndWallBlockItem.getPlacementState}.
     */
    private static Block choosePlacementBlock(World world, EntityPlayer player, int x, int y, int z, int side) {
        if (side == 1 && ModBlocks.coralFan.canBlockStay(world, x, y, z)) {
            return ModBlocks.coralFan;
        }
        if (side >= 2 && side <= 5) {
            Block wall = ModBlocks.coralWallFan(ForgeDirection.getOrientation(side));
            if (wall != null && wall.canBlockStay(world, x, y, z)) {
                return wall;
            }
        }
        if (ModBlocks.coralFan.canBlockStay(world, x, y, z)) {
            return ModBlocks.coralFan;
        }
        for (ForgeDirection facing : horizontalOrderFromPlayer(player)) {
            Block wall = ModBlocks.coralWallFan(facing);
            if (wall != null && wall.canBlockStay(world, x, y, z)) {
                return wall;
            }
        }
        return null;
    }

    private static ForgeDirection[] horizontalOrderFromPlayer(EntityPlayer player) {
        int dir = MathHelper.floor_double(player.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
        // Player looks toward dir; a wall fan facing the player points opposite to player look.
        switch (dir) {
            case 0: // looking south -> prefer north-facing fan (on south wall)
                return new ForgeDirection[] { ForgeDirection.NORTH, ForgeDirection.WEST, ForgeDirection.EAST,
                    ForgeDirection.SOUTH };
            case 1: // looking west -> prefer east-facing fan (on west wall)
                return new ForgeDirection[] { ForgeDirection.EAST, ForgeDirection.NORTH, ForgeDirection.SOUTH,
                    ForgeDirection.WEST };
            case 2: // looking north -> prefer south-facing fan (on north wall)
                return new ForgeDirection[] { ForgeDirection.SOUTH, ForgeDirection.EAST, ForgeDirection.WEST,
                    ForgeDirection.NORTH };
            default: // looking east -> prefer west-facing fan (on east wall)
                return new ForgeDirection[] { ForgeDirection.WEST, ForgeDirection.SOUTH, ForgeDirection.NORTH,
                    ForgeDirection.EAST };
        }
    }
}
