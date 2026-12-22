package com.marrybye.oceansandcaves.client.particle;

import net.minecraft.util.IIcon;
import net.minecraftforge.client.event.TextureStitchEvent;

import com.marrybye.oceansandcaves.OceansAndCaves;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Particle textures of 26.4, kept in the block texture map. */
public final class ParticleSprites {

    static final IIcon[] GEYSER_BASE = new IIcon[8];
    static final IIcon[] GEYSER_POOF = new IIcon[8];
    static final IIcon[] GEYSER_PLUME = new IIcon[8];
    static final IIcon[] NOXIOUS_GAS = new IIcon[8];
    static final IIcon[] BUBBLE = new IIcon[1];
    static final IIcon[] GOO = new IIcon[1];

    @SubscribeEvent
    public void onTextures(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() != 0) return;
        for (int i = 0; i < 8; i++) {
            String frame = "_0" + (i + 1);
            GEYSER_BASE[i] = register(event, "geyser_base" + frame);
            GEYSER_POOF[i] = register(event, "geyser_poof" + frame);
            GEYSER_PLUME[i] = register(event, "geyser_plume" + frame);
            NOXIOUS_GAS[i] = register(event, "noxious_gas" + frame);
        }
        BUBBLE[0] = register(event, "bubble_white");
        GOO[0] = register(event, "sulfur_cube_goo");
    }

    private static IIcon register(TextureStitchEvent.Pre event, String name) {
        return event.map.registerIcon(OceansAndCaves.MODID + ":particle/" + name);
    }
}
