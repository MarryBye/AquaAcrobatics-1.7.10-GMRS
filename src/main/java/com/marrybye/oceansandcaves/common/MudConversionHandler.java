package com.marrybye.oceansandcaves.common;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import com.marrybye.oceansandcaves.common.block.ModBlocks;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Minecraft 26.4 {@code PotionItem.useOn}: using a water bottle on dirt or coarse dirt (any clicked face except the
 * bottom face) splashes, turns the block into mud and leaves an empty glass bottle in survival.
 */
public class MudConversionHandler {

    @SubscribeEvent
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK || event.face == 0) return;
        World world = event.world;
        EntityPlayer player = event.entityPlayer;
        if (world == null || player == null) return;
        ItemStack held = player.getCurrentEquippedItem();
        if (held == null || held.getItem() != Items.potionitem || held.getItemDamage() != 0) return;
        Block block = world.getBlock(event.x, event.y, event.z);
        if (block != Blocks.dirt) return;
        int meta = world.getBlockMetadata(event.x, event.y, event.z);
        if (meta != 0 && meta != 1) return;
        if (!player.canPlayerEdit(event.x, event.y, event.z, event.face, held)) return;

        event.setCanceled(true);
        if (world.isRemote) {
            for (int i = 0; i < 5; i++) {
                world.spawnParticle(
                    "splash",
                    event.x + world.rand.nextDouble(),
                    event.y + 1.0D,
                    event.z + world.rand.nextDouble(),
                    0.0D,
                    0.0D,
                    0.0D);
            }
            return;
        }

        world.playSoundEffect(event.x + 0.5D, event.y + 0.5D, event.z + 0.5D, "random.splash", 1.0F, 1.0F);
        world.setBlock(event.x, event.y, event.z, ModBlocks.mud, 0, 3);
        if (!player.capabilities.isCreativeMode) {
            if (held.stackSize == 1) {
                player.inventory
                    .setInventorySlotContents(player.inventory.currentItem, new ItemStack(Items.glass_bottle));
            } else {
                held.stackSize--;
                if (!player.inventory.addItemStackToInventory(new ItemStack(Items.glass_bottle))) {
                    player.dropPlayerItemWithRandomChoice(new ItemStack(Items.glass_bottle), false);
                }
            }
            player.inventory.markDirty();
        }
    }
}
