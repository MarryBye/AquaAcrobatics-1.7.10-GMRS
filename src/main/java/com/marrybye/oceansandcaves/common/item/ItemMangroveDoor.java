package com.marrybye.oceansandcaves.common.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemDoor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.AquaCreativeTab;
import com.marrybye.oceansandcaves.common.block.ModBlocks;

/** Mangrove door item, placing the mangrove door block like the vanilla wooden door item. */
public class ItemMangroveDoor extends Item {

    public ItemMangroveDoor() {
        setMaxStackSize(64);
        setCreativeTab(AquaCreativeTab.INSTANCE);
        setTextureName("oceansandcaves:mangrove_door");
        setUnlocalizedName("oceansandcaves.mangrove_door");
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (side != 1) return false;
        y++;
        if (!player.canPlayerEdit(x, y, z, side, stack) || !player.canPlayerEdit(x, y + 1, z, side, stack)) {
            return false;
        }
        if (!ModBlocks.mangroveDoor.canPlaceBlockAt(world, x, y, z)) return false;
        int direction = MathHelper.floor_double((double) ((player.rotationYaw + 180.0F) * 4.0F / 360.0F) - 0.5D) & 3;
        ItemDoor.placeDoorBlock(world, x, y, z, direction, ModBlocks.mangroveDoor);
        stack.stackSize--;
        return true;
    }
}
