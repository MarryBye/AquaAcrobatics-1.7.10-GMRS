package com.marrybye.oceansandcaves.common.enchantment;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.item.ItemStack;

import com.marrybye.oceansandcaves.OceansAndCaves;
import com.marrybye.oceansandcaves.common.entity.EntityAquaFish;
import com.marrybye.oceansandcaves.common.entity.EntityGuardian;
import com.marrybye.oceansandcaves.config.ConfigHandler;

public final class ModEnchantments {

    public static Enchantment loyalty;
    public static Enchantment impaling;
    public static Enchantment riptide;
    public static Enchantment channeling;

    private static boolean initialised;

    private ModEnchantments() {}

    public static void init() {
        if (initialised) return;
        int[] requested = { ConfigHandler.IdConfig.loyaltyId, ConfigHandler.IdConfig.impalingId,
            ConfigHandler.IdConfig.riptideId, ConfigHandler.IdConfig.channelingId };
        int[] ids = allocateIds(requested);
        if (ids == null) {
            OceansAndCaves.LOGGER.error("Not enough free enchantment ids for the trident enchantments.");
            return;
        }
        ConfigHandler.IdConfig.loyaltyId = ids[0];
        ConfigHandler.IdConfig.impalingId = ids[1];
        ConfigHandler.IdConfig.riptideId = ids[2];
        ConfigHandler.IdConfig.channelingId = ids[3];
        ConfigHandler.save();

        // Costs and weights match the modern enchantment data files.
        loyalty = new EnchantmentTrident(ids[0], 5, "oceansandcaves.loyalty", 3, 12, 7, 50, 0);
        impaling = new EnchantmentTrident(ids[1], 2, "oceansandcaves.impaling", 5, 1, 8, 21, 8);
        riptide = new EnchantmentTrident(ids[2], 2, "oceansandcaves.riptide", 3, 17, 7, 50, 0);
        channeling = new EnchantmentTrident(ids[3], 1, "oceansandcaves.channeling", 1, 25, 0, 50, 0);

        Enchantment.addToBookList(loyalty);
        Enchantment.addToBookList(impaling);
        Enchantment.addToBookList(riptide);
        Enchantment.addToBookList(channeling);
        OceansAndCaves.LOGGER.info(
            "Registered trident enchantments: loyalty={}, impaling={}, riptide={}, channeling={}",
            ids[0],
            ids[1],
            ids[2],
            ids[3]);
        initialised = true;
    }

    private static int[] allocateIds(int[] requested) {
        int count = requested.length;
        int[] ids = new int[count];
        boolean[] used = new boolean[Enchantment.enchantmentsList.length];
        for (int i = 0; i < count; i++) {
            ids[i] = -1;
            int candidate = requested[i];
            if (candidate >= 0) {
                if (candidate < Enchantment.enchantmentsList.length && Enchantment.enchantmentsList[candidate] == null
                    && !used[candidate]) {
                    ids[i] = candidate;
                    used[candidate] = true;
                } else {
                    OceansAndCaves.LOGGER.warn(
                        "Configured enchantment id {} is invalid or already used; allocating a free id instead.",
                        candidate);
                }
            }
        }
        for (int i = 0; i < count; i++) {
            if (ids[i] >= 0) continue;
            int free = findFreeId(used);
            if (free < 0) return null;
            ids[i] = free;
            used[free] = true;
        }
        return ids;
    }

    private static int findFreeId(boolean[] used) {
        int[][] ranges = { { 128, Enchantment.enchantmentsList.length }, { 63, 128 } };
        for (int[] range : ranges) {
            for (int id = range[0]; id < range[1]; id++) {
                if (id >= 0 && id < Enchantment.enchantmentsList.length
                    && !used[id]
                    && Enchantment.enchantmentsList[id] == null) {
                    return id;
                }
            }
        }
        return -1;
    }

    public static int level(Enchantment enchantment, ItemStack stack) {
        if (enchantment == null || stack == null) return 0;
        return EnchantmentHelper.getEnchantmentLevel(enchantment.effectId, stack);
    }

    public static int loyalty(ItemStack stack) {
        return level(loyalty, stack);
    }

    public static int impaling(ItemStack stack) {
        return level(impaling, stack);
    }

    public static int riptide(ItemStack stack) {
        return level(riptide, stack);
    }

    public static int channeling(ItemStack stack) {
        return level(channeling, stack);
    }

    /**
     * 26.4's {@code #minecraft:aquatic} (the only entry in {@code #minecraft:sensitive_to_impaling}) covers water
     * mobs, fish and guardians, but not drowned. 1.7.10 has no entity tags, so the matching mod and vanilla classes
     * stand in for the tag.
     */
    public static boolean isAquatic(Entity entity) {
        return entity instanceof EntityWaterMob || entity instanceof EntityAquaFish || entity instanceof EntityGuardian;
    }

}
