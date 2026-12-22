package com.marrybye.oceansandcaves.common.entity.mob;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.item.ModItems;

/** 26.4 {@code IceBall}: a snowball that hurts. */
public class EntityIceBall extends EntityThrowable {

    private static final float BASE_DAMAGE = 1.3F;

    public EntityIceBall(World world) {
        super(world);
    }

    public EntityIceBall(World world, EntityLivingBase thrower) {
        super(world, thrower);
    }

    public EntityIceBall(World world, double x, double y, double z) {
        super(world, x, y, z);
    }

    @Override
    protected void onImpact(MovingObjectPosition hit) {
        if (hit.entityHit != null) {
            double speed = Math
                .sqrt(this.motionX * this.motionX + this.motionY * this.motionY + this.motionZ * this.motionZ);
            hit.entityHit.attackEntityFrom(
                DamageSource.causeThrownDamage(this, getThrower()),
                MathHelper.ceiling_double_int(speed * BASE_DAMAGE));
        }
        if (this.worldObj.isRemote) {
            String particle = "iconcrack_" + net.minecraft.item.Item.getIdFromItem(ModItems.iceBall);
            for (int i = 0; i < 8; i++) {
                this.worldObj.spawnParticle(particle, this.posX, this.posY, this.posZ, 0.0D, 0.0D, 0.0D);
            }
            return;
        }
        playSound("oceansandcaves:entity.ice_ball.break", 1.0F, 1.0F);
        setDead();
    }
}
