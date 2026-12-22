package com.marrybye.oceansandcaves.client.particle;

import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Exact port of Minecraft 26.4 {@code BubbleColumnBlock.animateTick} particle spawning. */
@SideOnly(Side.CLIENT)
public final class BubbleColumnParticles {

    private BubbleColumnParticles() {}

    public static void spawn(World world, int x, int y, int z, boolean up, Random random) {
        if (up) {
            Minecraft.getMinecraft().effectRenderer
                .addEffect(new ParticleBubbleColumnUp(world, x + 0.5D, y, z + 0.5D, 0.0D, 0.04D, 0.0D));
            Minecraft.getMinecraft().effectRenderer.addEffect(
                new ParticleBubbleColumnUp(
                    world,
                    x + random.nextFloat(),
                    y + random.nextFloat(),
                    z + random.nextFloat(),
                    0.0D,
                    0.04D,
                    0.0D));
        } else {
            Minecraft.getMinecraft().effectRenderer
                .addEffect(new ParticleCurrentDown(world, x + 0.5D, y + 0.8D, z + 0.5D));
        }
    }
}
