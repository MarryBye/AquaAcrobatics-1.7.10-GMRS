package com.marrybye.oceansandcaves.client.particle;

import net.minecraft.block.material.Material;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Exact port of Minecraft 26.4 {@code WaterCurrentDownParticle}. */
@SideOnly(Side.CLIENT)
public class ParticleCurrentDown extends EntityFX {

    private float angle;

    public ParticleCurrentDown(World world, double x, double y, double z) {
        super(world, x, y, z, 0.0D, 0.0D, 0.0D);
        this.setParticleTextureIndex(32);
        this.particleMaxAge = (int) (this.rand.nextFloat() * 60.0F) + 30;
        this.noClip = true;
        this.motionX = 0.0D;
        this.motionY = -0.05D;
        this.motionZ = 0.0D;
        this.setSize(0.02F, 0.02F);
        this.particleScale *= this.rand.nextFloat() * 0.6F + 0.2F;
        this.particleGravity = 0.002F;
        this.angle = this.rand.nextFloat() * ((float) Math.PI * 2.0F);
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
        this.motionX += 0.6F * MathHelper.cos(this.angle);
        this.motionZ += 0.6F * MathHelper.sin(this.angle);
        this.motionX *= 0.07D;
        this.motionZ *= 0.07D;
        this.moveEntity(this.motionX, this.motionY, this.motionZ);

        int bx = MathHelper.floor_double(this.posX);
        int by = MathHelper.floor_double(this.posY);
        int bz = MathHelper.floor_double(this.posZ);
        if (this.worldObj.getBlock(bx, by, bz)
            .getMaterial() != Material.water || this.onGround) {
            this.setDead();
        }
        this.angle += 0.08F;
    }
}
