package com.marrybye.oceansandcaves.common.entity.mob;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.Explosion;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.ZombieEvent.SummonAidEvent;
import net.minecraftforge.event.world.ExplosionEvent;

import cpw.mods.fml.common.eventhandler.Event.Result;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Arrows, explosions, cold and the calls for help of the biome mobs. */
public class BiomeMobEvents {

    @SubscribeEvent
    public void onUpdate(LivingUpdateEvent event) {
        if (!event.entityLiving.worldObj.isRemote) MobEffects.tick(event.entityLiving);
    }

    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent event) {
        if (!event.world.isRemote && event.entity instanceof EntityArrow arrow
            && arrow.ticksExisted == 0
            && arrow.shootingEntity instanceof BiomeSkeleton skeleton) skeleton.onShoot(arrow);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onHurt(LivingHurtEvent event) {
        if (!event.entityLiving.worldObj.isRemote && event.ammount > 0.0F
            && event.source.getSourceOfDamage() instanceof EntityArrow
            && event.source.getEntity() instanceof BiomeSkeleton skeleton) skeleton.onArrowHit(event.entityLiving);
    }

    /** The same rule as in {@code EntityZombie}, but the help is of the same kind. */
    @SubscribeEvent
    public void onSummonAid(SummonAidEvent event) {
        EntityZombie summoner = event.getSummoner();
        if (!(summoner instanceof BiomeZombie)) return;
        boolean comes = event.attacker != null && event.world.difficultySetting == EnumDifficulty.HARD
            && event.world.rand.nextFloat() < event.summonChance;
        event.setResult(comes ? Result.ALLOW : Result.DENY);
        if (comes) {
            event.customSummonedAid = (EntityZombie) EntityList
                .createEntityByName(EntityList.getEntityString(summoner), event.world);
        }
    }

    @SubscribeEvent
    public void onExplosionStart(ExplosionEvent.Start event) {
        if (!event.world.isRemote && event.explosion.exploder instanceof BiomeCreeper creeper) {
            creeper.onExplosionStart(event.explosion, event.explosion.isSmoking);
        }
    }

    @SubscribeEvent
    public void onExplosion(ExplosionEvent.Detonate event) {
        if (!(event.world instanceof WorldServer world) || !(event.explosion.exploder instanceof BiomeCreeper creeper))
            return;
        Explosion explosion = event.explosion;
        Vec3 center = Vec3.createVectorHelper(explosion.explosionX, explosion.explosionY, explosion.explosionZ);
        for (Entity entity : event.getAffectedEntities()) {
            if (!(entity instanceof EntityLivingBase living) || !living.isEntityAlive()
                || living instanceof BiomeCreeper) continue;
            double reach = explosion.explosionSize;
            double power = 1.0D - living.getDistance(center.xCoord, center.yCoord, center.zCoord) / reach;
            if (power <= 0.0D) continue;
            power *= world.getBlockDensity(center, living.boundingBox);
            if (power > 0.0D) creeper.onBlast(living, (float) power);
        }
        creeper.onExplosion(world, explosion, explosion.isSmoking);
    }
}
