package com.marrybye.oceansandcaves.util;

import net.minecraft.client.settings.KeyBinding;

import org.lwjgl.input.Keyboard;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class Keybindings {

    public static KeyBinding forceCrawling = null;

    public static void register() {
        forceCrawling = new KeyBinding(
            "key.oceansandcaves.toggle_crawling",
            Keyboard.KEY_C,
            "key.oceansandcaves.category");
        ClientRegistry.registerKeyBinding(forceCrawling);
    }
}
