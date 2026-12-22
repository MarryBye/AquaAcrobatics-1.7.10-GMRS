package com.marrybye.oceansandcaves.client.particle;

import net.minecraft.block.material.Material;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Exact port of Minecraft 26.4 {@code BubbleColumnUpParticle}. */
@SideOnly(Side.CLIENT)
public class ParticleBubbleColumnUp extends EntityFX {

    public ParticleBubbleColumnUp(World world, double x, double y, double z, double vx, double vy, double vz) {
        super(world, x, y, z, vx, vy, vz);
        this.particleRed = 1.0F;
        this.particleGreen = 1.0F;
        this.particleBlue = 1.0F;
        this.setParticleTextureIndex(32);
        this.setSize(0.02F, 0.02F);
        this.noClip = true;
        this.particleScale *= this.rand.nextFloat() * 0.6F + 0.2F;
        this.motionX = vx * 0.2D + (this.rand.nextFloat() * 2.0F - 1.0F) * 0.02D;
        this.motionY = vy * 0.2D + (this.rand.nextFloat() * 2.0F - 1.0F) * 0.02D;
        this.motionZ = vz * 0.2D + (this.rand.nextFloat() * 2.0F - 1.0F) * 0.02D;
        this.particleMaxAge = (int) (40.0D / (this.rand.nextFloat() * 0.8D + 0.2D));
    }

    @Override
    public void onUpdate() {
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        if (this.particleAge++ >= this.particleMaxAge) {
            this.setDead();
            return;
        }
        // Exact 26.4 BubbleColumnUpParticle: gravity = -0.125F (-0.04 * -0.125 = +0.005/tick), friction = 0.85F.
        this.motionY += 0.005D;
        this.moveEntity(this.motionX, this.motionY, this.motionZ);
        this.motionX *= 0.85D;
        this.motionY *= 0.85D;
        this.motionZ *= 0.85D;

        int bx = MathHelper.floor_double(this.posX);
        int by = MathHelper.floor_double(this.posY);
        int bz = MathHelper.floor_double(this.posZ);
        if (this.worldObj.getBlock(bx, by, bz)
            .getMaterial() != Material.water) {
            this.setDead();
            if (this.rand.nextFloat() < 0.5F) {
                this.worldObj.spawnParticle("splash", this.posX, this.posY, this.posZ, 0.0D, 0.0D, 0.0D);
                this.worldObj.spawnParticle("bubble", this.posX, this.posY, this.posZ, 0.0D, 0.02D, 0.0D);
                this.worldObj.playSound(
                    this.posX,
                    this.posY,
                    this.posZ,
                    "oceansandcaves:block.bubble_column.bubble_pop",
                    1.0F,
                    1.0F,
                    false);
            }
        }
    }
}
