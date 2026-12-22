package com.marrybye.oceansandcaves.client.particle;

import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.fluid.FluidlogManager;

/** Bubble that grows on its way up from potent sulfur, 26.4 {@code SulfurBubbleParticle}. */
public class ParticleSulfurBubble extends ParticleSprite {

    private static final double RISE = 3.0D;

    private final double startY;
    private final float startSize;

    public ParticleSulfurBubble(World world, double x, double y, double z) {
        super(world, x, y, z, ParticleSprites.BUBBLE);
        gravity = -0.04F;
        friction = 0.85F;
        setSize(0.02F, 0.02F);
        setPosition(x, y, z);
        motionX = (rand.nextFloat() * 2.0F - 1.0F) * 0.02F;
        motionY = 0.0D;
        motionZ = (rand.nextFloat() * 2.0F - 1.0F) * 0.02F;
        startSize = 0.02F + 0.02F * rand.nextFloat();
        size = startSize;
        startY = posY;
        particleMaxAge = Integer.MAX_VALUE;
    }

    private double wiggle() {
        return rand.nextFloat() * 0.003D * (rand.nextBoolean() ? 0.5D : -0.5D);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        boolean water = FluidlogManager.getLiquidLevel(
            worldObj,
            MathHelper.floor_double(posX),
            MathHelper.floor_double(posY),
            MathHelper.floor_double(posZ)) == 0;
        if (!water || posY >= startY + RISE || posY <= prevPosY) {
            setDead();
            return;
        }
        motionX += wiggle();
        motionZ += wiggle();
        size = startSize + (float) ((posY - startY) / RISE) * (0.15F - startSize);
    }
}
