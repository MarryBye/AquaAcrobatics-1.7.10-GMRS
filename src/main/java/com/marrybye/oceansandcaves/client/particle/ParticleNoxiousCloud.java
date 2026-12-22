package com.marrybye.oceansandcaves.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.block.cave.TileEntityPotentSulfur;

/** 26.4 {@code NoxiousGasCloudParticle}: spreads gas over the water for a second. */
public class ParticleNoxiousCloud extends EntityFX {

    private final int blockX;
    private final int blockY;
    private final int blockZ;

    public ParticleNoxiousCloud(World world, int x, int y, int z) {
        super(world, x + 0.5D, y + 0.5D, z + 0.5D);
        blockX = x;
        blockY = y;
        blockZ = z;
        particleMaxAge = 20;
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
        if (particleAge % 2 != 0) return;
        double directionX = rand.nextFloat() - 0.5D;
        double directionZ = rand.nextFloat() - 0.5D;
        double length = Math.max(1.0E-4D, Math.sqrt(directionX * directionX + directionZ * directionZ));
        double distance = rand.nextFloat() * 3.0D / length;
        double x = blockX + 0.5D + directionX * distance;
        double y = blockY + 0.25D;
        double z = blockZ + 0.5D + directionZ * distance;
        if (TileEntityPotentSulfur.isReachedByGas(worldObj, blockX, blockY, blockZ, x, y, z)) {
            ParticleSpriteBatch.add(new ParticleNoxiousGas(worldObj, x, y, z));
        }
    }
}
