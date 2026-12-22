package com.marrybye.oceansandcaves.common.item;

import net.minecraft.block.BlockDispenser;
import net.minecraft.dispenser.BehaviorProjectileDispense;
import net.minecraft.dispenser.IPosition;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.entity.mob.EntityIceBall;

/** 26.4 {@code IceBallItem}. */
public class ItemIceBall extends ItemAqua {

    public ItemIceBall() {
        super("ice_ball");
        setMaxStackSize(16);
        BlockDispenser.dispenseBehaviorRegistry.putObject(this, new BehaviorProjectileDispense() {

            @Override
            protected IProjectile getProjectileEntity(World world, IPosition position) {
                return new EntityIceBall(world, position.getX(), position.getY(), position.getZ());
            }
        });
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!player.capabilities.isCreativeMode) stack.stackSize--;
        world.playSoundAtEntity(
            player,
            "oceansandcaves:entity.ice_ball.throw",
            0.5F,
            0.4F / (itemRand.nextFloat() * 0.4F + 0.8F));
        if (!world.isRemote) world.spawnEntityInWorld(new EntityIceBall(world, player));
        return stack;
    }
}
