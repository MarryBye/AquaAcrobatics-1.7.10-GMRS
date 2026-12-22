package com.marrybye.oceansandcaves.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/** 26.4 {@code GeyserEruptionParticle}: an invisible particle that throws out the visible parts of a geyser. */
public class ParticleGeyser extends EntityFX {

    private final int water;

    /** @param water blocks of water above the potent sulfur, one to four */
    public ParticleGeyser(World world, double x, double y, double z, int water) {
        super(world, x, y, z);
        this.water = water;
        this.particleMaxAge = 20;
    }

    @Override
    public int getFXLayer() {
        return 3;
    }

    @Override
    public void renderParticle(Tessellator tessellator, float partialTicks, float rotationX, float rotationXZ,
        float rotationZ, float rotationYZ, float rotationXY) {}

    @Override
    public void onUpdate() {
        if (particleAge++ >= particleMaxAge) {
            setDead();
            return;
        }
        if (particleAge % 2 == 0) {
            for (int i = 0; i < 2; i++) add(new Burst(this, false));
        }
        for (int i = 0; i < water + 2; i++) add(new Plume(this));
        if (particleAge % 10 == 0) {
            for (int i = 0; i < 20; i++) add(new Burst(this, true));
        }
    }

    private static void add(ParticleSprite particle) {
        ParticleSpriteBatch.add(particle);
    }

    private double spread(double width) {
        return (rand.nextFloat() - 0.5D) * width;
    }

    /** Foam around the foot of the geyser, 26.4 {@code GeyserBaseParticle}. */
    private static final class Burst extends ParticleSprite {

        Burst(ParticleGeyser geyser, boolean poof) {
            super(
                geyser.worldObj,
                geyser.posX + geyser.spread(0.5D),
                geyser.posY + geyser.spread(0.5D) + 0.2D,
                geyser.posZ + geyser.spread(0.5D),
                poof ? ParticleSprites.GEYSER_POOF : ParticleSprites.GEYSER_BASE);
            float burst = (poof ? 2.0F : 1.5F) + 0.25F * geyser.water;
            motionX *= burst;
            motionY = Math.abs(motionY * burst);
            motionZ *= burst;
            size *= 0.75F * (3.0F + 0.125F * geyser.water);
            grows = true;
            friction = 0.725F;
            particleMaxAge = (int) (25.0F * (0.8F + 0.2F * rand.nextFloat()));
        }
    }

    /** Water that shoots up, 26.4 {@code GeyserPlumeParticle}. */
    private static final class Plume extends ParticleSprite {

        private final double startY;
        private final double maxY;
        private final float propulsion;
        private final double sprayX;
        private final double sprayZ;
        private final float minSize;
        private final float maxSize;
        private boolean done;

        Plume(ParticleGeyser geyser) {
            super(
                geyser.worldObj,
                geyser.posX + geyser.spread(0.2D),
                geyser.posY + geyser.rand.nextFloat(),
                geyser.posZ + geyser.spread(0.2D),
                ParticleSprites.GEYSER_PLUME);
            int height = 5 * Math.max(1, geyser.water);
            particleMaxAge = height * 5;
            motionY = 0.0D;
            startY = posY;
            maxY = startY + height - 1.0D;
            sprayX = geyser.spread(0.2D);
            sprayZ = geyser.spread(0.2D);
            friction = 1.0F;
            propulsion = (geyser.water == 1 ? 1.5F : 1.0F) * height * 1.45F;
            gravity = -propulsion;
            minSize = size * 0.75F * (2.0F + height / 8.0F);
            maxSize = size * 0.75F * (3.0F + height / 8.0F);
            size = minSize;
        }

        @Override
        public void onUpdate() {
            super.onUpdate();
            if (!done && (motionY < 0.0D || posY > maxY || posY == prevPosY)) {
                particleMaxAge = Math.min(particleMaxAge, particleAge + 5);
                friction = 0.0F;
                done = true;
            }
            double progress = MathHelper.clamp_double((posY - startY) / (maxY - startY), 0.0D, 1.0D);
            gravity = propulsion * (float) (progress * progress * progress) * 0.12F;
            motionX = progress * sprayX;
            motionZ = progress * sprayZ;
            size = minSize + (float) progress * (maxSize - minSize);
        }
    }
}
