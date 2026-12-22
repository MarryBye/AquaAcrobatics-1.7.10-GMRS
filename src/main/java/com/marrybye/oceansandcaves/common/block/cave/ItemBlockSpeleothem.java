package com.marrybye.oceansandcaves.common.block.cave;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** Chooses between stalactite and stalagmite by the direction the player looks in. */
public class ItemBlockSpeleothem extends ItemBlock {

    public ItemBlockSpeleothem(Block block) {
        super(block);
    }

    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ, int metadata) {
        int meta = ((BlockSpeleothem) field_150939_a).getPlacementMeta(world, x, y, z, player);
        return meta >= 0 && super.placeBlockAt(stack, player, world, x, y, z, side, hitX, hitY, hitZ, meta);
    }
}
