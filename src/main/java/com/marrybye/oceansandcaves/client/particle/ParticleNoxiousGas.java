package com.marrybye.oceansandcaves.client.particle;

import net.minecraft.world.World;

/** Gas above the water of potent sulfur, 26.4 {@code NoxiousGasParticle}. */
public class ParticleNoxiousGas extends ParticleSprite {

    private static final float SCALE = 3.0F;

    public ParticleNoxiousGas(World world, double x, double y, double z) {
        super(world, x, y, z, ParticleSprites.NOXIOUS_GAS);
        motionX *= 0.1D;
        motionY *= 0.1D;
        motionZ *= 0.1D;
        size *= 0.75F * SCALE;
        grows = true;
        friction = 0.96F;
        gravity = -0.02F;
        particleMaxAge = (int) (6.0D / (rand.nextFloat() * 0.5D + 0.5D) * SCALE);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        float fading = particleAge - particleMaxAge / 2.0F;
        if (fading > 0.0F) setAlphaF((particleMaxAge - fading) / particleMaxAge);
    }
}
