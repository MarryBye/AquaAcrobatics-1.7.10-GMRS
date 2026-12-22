package com.marrybye.oceansandcaves.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/** Particle with its own textures and the motion of the 26.4 {@code Particle.tick}. */
class ParticleSprite extends EntityFX {

    private final IIcon[] frames;
    /** Half of the side of the drawn square in blocks, 26.4 {@code quadSize}. */
    protected float size;
    protected float friction = 0.98F;
    protected float gravity;
    /** Grows to the full size within the first ticks, like smoke. */
    protected boolean grows;

    ParticleSprite(World world, double x, double y, double z, IIcon[] frames) {
        super(world, x, y, z, 0.0D, 0.0D, 0.0D);
        this.frames = frames;
        this.size = particleScale * 0.1F;
        this.particleRed = this.particleGreen = this.particleBlue = 1.0F;
        showFrame();
    }

    /** Whether the particle does not fade, so that it may hide what is behind it. */
    final boolean isSolid() {
        return particleAlpha >= 1.0F;
    }

    private void showFrame() {
        setParticleIcon(
            frames[Math.min(particleAge * (frames.length - 1) / Math.max(1, particleMaxAge), frames.length - 1)]);
    }

    @Override
    public int getFXLayer() {
        return 1;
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
        motionY -= 0.04D * gravity;
        moveEntity(motionX, motionY, motionZ);
        if (posY == prevPosY) {
            motionX *= 1.1D;
            motionZ *= 1.1D;
        }
        motionX *= friction;
        motionY *= friction;
        motionZ *= friction;
        if (onGround) {
            motionX *= 0.7D;
            motionZ *= 0.7D;
        }
        showFrame();
    }

    @Override
    public void renderParticle(Tessellator tessellator, float partialTicks, float rotationX, float rotationXZ,
        float rotationZ, float rotationYZ, float rotationXY) {
        float shown = grows
            ? size * MathHelper.clamp_float((particleAge + partialTicks) / particleMaxAge * 32.0F, 0.0F, 1.0F)
            : size;
        particleScale = shown * 10.0F;
        super.renderParticle(tessellator, partialTicks, rotationX, rotationXZ, rotationZ, rotationYZ, rotationXY);
    }
}
