package com.marrybye.oceansandcaves.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.world.World;

/** Spores of the spore blossom: drops that fall out of the flower and dust that hangs in the air. */
public class ParticleSpore extends EntityFX {

    /** 26.4 limits the spores in the air to a thousand. */
    private static final int MAX_FLOATING = 1000;
    private static int floating;
    private static World floatingWorld;

    private final boolean falling;
    private final double gravity;

    public ParticleSpore(World world, double x, double y, double z, boolean falling) {
        super(world, x, falling ? y : y - 0.125D, z, 0.0D, -0.8D, 0.0D);
        this.falling = falling;
        this.particleRed = 0.32F;
        this.particleGreen = 0.5F;
        this.particleBlue = 0.22F;
        setSize(0.01F, 0.01F);
        // The falling drop of the vanilla particle sheet.
        setParticleTextureIndex(112);
        if (falling) {
            this.motionX = 0.0D;
            this.motionY = 0.0D;
            this.motionZ = 0.0D;
            this.gravity = 0.005D;
            this.particleMaxAge = (int) (64.0F / (0.1F + rand.nextFloat() * 0.8F));
        } else {
            this.particleScale *= rand.nextFloat() * 0.6F + 0.6F;
            this.gravity = 0.04D * 0.01D;
            this.particleMaxAge = 500 + rand.nextInt(501);
            this.noClip = true;
            floating++;
        }
    }

    public static boolean canAddFloating(World world) {
        if (floatingWorld != world) {
            floatingWorld = world;
            floating = 0;
        }
        return floating < MAX_FLOATING;
    }

    @Override
    public void setDead() {
        if (!falling && !isDead && worldObj == floatingWorld) floating--;
        super.setDead();
    }

    @Override
    public void onUpdate() {
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        if (particleAge++ >= particleMaxAge) {
            setDead();
            return;
        }
        motionY -= gravity;
        moveEntity(motionX, motionY, motionZ);
        if (falling) {
            motionX *= 0.98D;
            motionY *= 0.98D;
            motionZ *= 0.98D;
            if (onGround) setDead();
        }
    }
}
