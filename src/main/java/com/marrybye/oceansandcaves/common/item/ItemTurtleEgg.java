package com.marrybye.oceansandcaves.common.item;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.block.BlockTurtleEgg;

/** Up to four turtle eggs share a block. */
public class ItemTurtleEgg extends ItemBlock {

    public ItemTurtleEgg(Block block) {
        super(block);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        int meta = world.getBlockMetadata(x, y, z);
        if (world.getBlock(x, y, z) != this.field_150939_a || BlockTurtleEgg.eggs(meta) >= BlockTurtleEgg.MAX_EGGS
            || !player.canPlayerEdit(x, y, z, side, stack)) {
            return super.onItemUse(stack, player, world, x, y, z, side, hitX, hitY, hitZ);
        }
        world.setBlockMetadataWithNotify(x, y, z, meta + 1, 3);
        Block.SoundType sound = this.field_150939_a.stepSound;
        world.playSoundEffect(
            x + 0.5D,
            y + 0.5D,
            z + 0.5D,
            sound.func_150496_b(),
            (sound.getVolume() + 1.0F) / 2.0F,
            sound.getPitch() * 0.8F);
        stack.stackSize--;
        return true;
    }

    /** The client asks this first; the eggs themselves are in the way of a new block. */
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    @Override
    public boolean func_150936_a(World world, int x, int y, int z, int side, EntityPlayer player, ItemStack stack) {
        return world.getBlock(x, y, z) == this.field_150939_a
            || super.func_150936_a(world, x, y, z, side, player, stack);
    }
}
