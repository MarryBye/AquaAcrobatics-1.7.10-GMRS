package com.marrybye.oceansandcaves.common.item;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.ForgeEventFactory;

import com.marrybye.oceansandcaves.common.block.BlockFrogspawn;

/** Is laid on water like a lily pad. */
public class ItemFrogspawn extends ItemBlock {

    public ItemFrogspawn(Block block) {
        super(block);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        return false;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        MovingObjectPosition hit = getMovingObjectPositionFromPlayer(world, player, true);
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return stack;
        int x = hit.blockX;
        int y = hit.blockY + 1;
        int z = hit.blockZ;
        if (!world.canMineBlock(player, x, y, z) || !player.canPlayerEdit(x, y, z, hit.sideHit, stack)
            || !BlockFrogspawn.canStayAt(world, x, y, z)
            || !world.isAirBlock(x, y, z)) return stack;
        BlockSnapshot before = BlockSnapshot.getBlockSnapshot(world, x, y, z);
        world.setBlock(x, y, z, this.field_150939_a);
        if (ForgeEventFactory.onPlayerBlockPlace(player, before, ForgeDirection.UP)
            .isCanceled()) {
            before.restore(true, false);
            return stack;
        }
        world.playSoundEffect(x + 0.5D, y, z + 0.5D, this.field_150939_a.stepSound.func_150496_b(), 1.0F, 1.0F);
        if (!player.capabilities.isCreativeMode) stack.stackSize--;
        return stack;
    }
}
