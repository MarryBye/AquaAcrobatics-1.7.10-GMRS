package com.marrybye.aquaacrobatics.common.world;

import java.util.Random;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityChest;

import com.marrybye.aquaacrobatics.common.item.ModItems;

public final class OceanLoot {

    private OceanLoot() {}

    public static void fillRuinChest(TileEntityChest chest, Random random) {
        clear(chest);
        int rolls = 2 + random.nextInt(7);
        for (int i = 0; i < rolls; i++) {
            int roll = random.nextInt(100);
            if (roll < 24) put(chest, random, new ItemStack(Items.coal, 1 + random.nextInt(4)));
            else if (roll < 39) put(chest, random, new ItemStack(Items.gold_nugget, 1 + random.nextInt(3)));
            else if (roll < 51) put(chest, random, new ItemStack(Items.emerald));
            else if (roll < 63) put(chest, random, new ItemStack(Items.rotten_flesh, 1 + random.nextInt(3)));
            else if (roll < 75) put(chest, random, new ItemStack(Items.wheat, 2 + random.nextInt(2)));
            else if (roll < 83) put(chest, random, new ItemStack(Items.leather_chestplate));
            else if (roll < 91) put(chest, random, new ItemStack(Items.golden_helmet));
            else if (roll < 99) put(chest, random, new ItemStack(ModItems.nautilusShell));
            else put(chest, random, new ItemStack(ModItems.heartOfTheSea));
        }
    }

    /**
     * Fills a shipwreck chest. Only the treasure chest carries the heart of the sea; this keeps the Conduit
     * obtainable from ordinary shipwreck exploration without generating the removed buried-treasure structures.
     */
    public static void fillShipwreck(TileEntityChest chest, Random random, boolean treasure) {
        clear(chest);
        if (treasure) put(chest, random, new ItemStack(ModItems.heartOfTheSea));

        int rolls = 3 + random.nextInt(4);
        for (int i = 0; i < rolls; i++) {
            int roll = random.nextInt(100);
            if (roll < 42) put(chest, random, new ItemStack(Items.iron_ingot, 1 + random.nextInt(5)));
            else if (roll < 55) put(chest, random, new ItemStack(Items.gold_ingot, 1 + random.nextInt(5)));
            else if (roll < 69) put(chest, random, new ItemStack(Items.emerald, 1 + random.nextInt(5)));
            else if (roll < 77) put(chest, random, new ItemStack(Items.diamond));
            else if (roll < 85) put(chest, random, new ItemStack(Items.experience_bottle, 1 + random.nextInt(3)));
            else if (roll < 92) put(chest, random, new ItemStack(Items.gold_nugget, 1 + random.nextInt(10)));
            else put(chest, random, new ItemStack(Items.dye, 1 + random.nextInt(10), 4));
        }

        if (random.nextInt(4) == 0) {
            put(chest, random, new ItemStack(ModItems.nautilusShell, 1 + random.nextInt(3)));
        }
    }

    public static void fillShipwreckSupply(TileEntityChest chest, Random random) {
        clear(chest);
        int rolls = 3 + random.nextInt(8);
        for (int i = 0; i < rolls; i++) {
            int roll = random.nextInt(100);
            if (roll < 16) put(chest, random, new ItemStack(Items.paper, 1 + random.nextInt(12)));
            else if (roll < 32) put(chest, random, new ItemStack(Items.potato, 2 + random.nextInt(5)));
            else if (roll < 46) put(chest, random, new ItemStack(Items.coal, 2 + random.nextInt(7)));
            else if (roll < 60) put(chest, random, new ItemStack(Items.wheat, 8 + random.nextInt(14)));
            else if (roll < 72) put(chest, random, new ItemStack(Items.carrot, 4 + random.nextInt(5)));
            else if (roll < 82) put(chest, random, new ItemStack(Items.rotten_flesh, 5 + random.nextInt(20)));
            else if (roll < 90) put(chest, random, new ItemStack(Items.gunpowder, 1 + random.nextInt(5)));
            else if (roll < 96) put(chest, random, new ItemStack(Items.leather_helmet));
            else put(chest, random, new ItemStack(Items.leather_boots));
        }

        if (random.nextInt(10) == 0) {
            put(chest, random, new ItemStack(ModItems.nautilusShell));
        }
    }

    private static void clear(TileEntityChest chest) {
        for (int slot = 0; slot < chest.getSizeInventory(); slot++) chest.setInventorySlotContents(slot, null);
    }

    private static void put(TileEntityChest chest, Random random, ItemStack stack) {
        for (int attempt = 0; attempt < 20; attempt++) {
            int slot = random.nextInt(chest.getSizeInventory());
            if (chest.getStackInSlot(slot) == null) {
                chest.setInventorySlotContents(slot, stack);
                return;
            }
        }
    }
}
