package com.marrybye.oceansandcaves.integration;

import net.minecraft.block.Block;
import net.minecraft.item.Item;

import com.marrybye.oceansandcaves.config.ConfigHandler;

import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Finds the blocks and items of Et Futurum Requiem that take the place of the same ones of this mod. That mod registers
 * them earlier, and leaves out the ones its own config turns off.
 */
public final class EtFuturumItems {

    private static final String MOD_ID = "etfuturum";

    private EtFuturumItems() {}

    /** @return null when this mod has to register its own block */
    public static Block block(String name) {
        return isPreferred() ? GameRegistry.findBlock(MOD_ID, name) : null;
    }

    /** @return null when this mod has to register its own item */
    public static Item item(String name) {
        return isPreferred() ? GameRegistry.findItem(MOD_ID, name) : null;
    }

    private static boolean isPreferred() {
        return IntegrationManager.isEFREnabled() && ConfigHandler.IntegrationConfig.preferEtFuturumItems;
    }
}
