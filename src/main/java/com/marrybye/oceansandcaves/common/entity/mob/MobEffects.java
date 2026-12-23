package com.marrybye.oceansandcaves.common.entity.mob;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;

/** What the attacks of the biome mobs do: poison and the like, cold and acid. Server only. */
public final class MobEffects {

    /** 26.4 {@code Entity.getTicksRequiredToFreeze}. */
    static final int FROZEN = 140;
    private static final int DAMAGE_INTERVAL = 40;
    private static final float FREEZE_DAMAGE = 1.5F;
    private static final UUID SLOWDOWN = UUID.fromString("5b0e2f6a-7c1d-4a57-9d6b-2f1c3a7e8d40");
    private static final DamageSource FREEZE = new DamageSource("oceansandcaves.freeze").setDamageBypassesArmor();

    /** 1.7.10 has no free potion ids to rely on, so the cold is kept here and is gone after a restart. */
    private static final Map<EntityLivingBase, Cold> COLD = new WeakHashMap<>();

    /** Upward throws that wait for the next tick. */
    private static final Map<EntityLivingBase, Double> LIFTS = new WeakHashMap<>();

    private MobEffects() {}

    private static final class Cold {

        private int effect;
        private int frozen;
    }

    static void potion(EntityLivingBase target, Potion potion, int ticks, int level) {
        target.addPotionEffect(new PotionEffect(potion.id, ticks, level));
    }

    /** 26.4 effect "freezing". */
    public static void freeze(EntityLivingBase target, int ticks) {
        if (target.worldObj.isRemote || !canFreeze(target)) return;
        Cold cold = COLD.computeIfAbsent(target, key -> new Cold());
        cold.effect = Math.max(cold.effect, ticks);
    }

    /** 26.4: the undead, snow golems and everybody in a piece of leather armour. */
    private static boolean canFreeze(EntityLivingBase target) {
        if (target.getCreatureAttribute() == EnumCreatureAttribute.UNDEAD || target instanceof EntitySnowman
            || target instanceof BiomeSpider.Frost
            || target instanceof BiomeCreeper.Frozen
            || target instanceof BiomeEnderman.Frozen
            || target instanceof BiomeSlime.Ice) return false;
        for (int slot = 1; slot < 5; slot++) {
            ItemStack stack = target.getEquipmentInSlot(slot);
            if (stack != null && stack.getItem() instanceof ItemArmor armor
                && armor.getArmorMaterial() == ItemArmor.ArmorMaterial.CLOTH) return false;
        }
        return true;
    }

    static void tick(EntityLivingBase target) {
        if (!LIFTS.isEmpty()) throwUp(target);
        if (COLD.isEmpty()) return;
        Cold cold = COLD.get(target);
        if (cold == null) return;
        boolean freezing = cold.effect > 0 && canFreeze(target) && !target.isBurning();
        if (cold.effect > 0) cold.effect--;
        cold.frozen = freezing ? Math.min(FROZEN, cold.frozen + 1) : Math.max(0, cold.frozen - 2);
        slow(target, cold.frozen);
        if (cold.frozen == 0 && cold.effect == 0 || !target.isEntityAlive()) {
            COLD.remove(target);
            return;
        }
        if (freezing && target.ticksExisted % 5 == 0) {
            particles(target, "snowshovel", 2, 0.02D);
        }
        if (freezing && cold.frozen >= FROZEN && target.ticksExisted % DAMAGE_INTERVAL == 0) {
            boolean warm = target instanceof EntityBlaze || target instanceof EntityMagmaCube;
            target.attackEntityFrom(FREEZE, warm ? FREEZE_DAMAGE * 5.0F : FREEZE_DAMAGE);
        }
    }

    private static void slow(EntityLivingBase target, int frozen) {
        IAttributeInstance speed = target.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
        AttributeModifier old = speed.getModifier(SLOWDOWN);
        // Ten steps are enough and spare the network.
        double amount = -0.05D * Math.ceil(frozen * 10.0D / FROZEN) / 10.0D;
        if (old != null && old.getAmount() == amount) return;
        if (old != null) speed.removeModifier(old);
        if (amount != 0.0D) {
            speed.applyModifier(new AttributeModifier(SLOWDOWN, "Freezing slowdown", amount, 0).setSaved(false));
        }
    }

    /** Arrows and thrown things do nothing to a skin of stone. */
    static boolean bounces(EntityLivingBase target, DamageSource source) {
        if (!source.isProjectile()) return false;
        if (!target.worldObj.isRemote) target.playSound("dig.stone", 0.8F, 1.4F);
        return true;
    }

    /** Throws the target towards a mob. */
    static void pull(EntityLivingBase target, EntityLivingBase to, double speed) {
        double x = to.posX - target.posX;
        double z = to.posZ - target.posZ;
        double distance = Math.sqrt(x * x + z * z);
        if (distance < 1.5D) return;
        target.motionX = x / distance * speed;
        target.motionY = 0.35D;
        target.motionZ = z / distance * speed;
        target.velocityChanged = true;
    }

    /** Throws the target into the air a tick later: the knockback of the damage would cap the speed. */
    static void lift(EntityLivingBase target, double speed) {
        LIFTS.put(target, speed);
    }

    private static void throwUp(EntityLivingBase target) {
        Double speed = LIFTS.remove(target);
        if (speed == null || !target.isEntityAlive()) return;
        target.motionY = Math.max(target.motionY, speed);
        target.velocityChanged = true;
    }

    /** Acid eats the worn armour. */
    static void corrode(EntityLivingBase target, int points) {
        for (int slot = 1; slot < 5; slot++) {
            ItemStack stack = target.getEquipmentInSlot(slot);
            if (stack == null || !(stack.getItem() instanceof ItemArmor)) continue;
            stack.damageItem(points, target);
            if (stack.stackSize == 0) target.setCurrentItemOrArmor(slot, null);
        }
        particles(target, "slime", 6, 0.05D);
        target.worldObj.playSoundAtEntity(target, "random.fizz", 0.4F, 1.8F);
    }

    static void particles(EntityLivingBase at, String name, int count, double speed) {
        if (!(at.worldObj instanceof WorldServer world)) return;
        world.func_147487_a(
            name,
            at.posX,
            at.boundingBox.minY + at.height * 0.5D,
            at.posZ,
            count,
            at.width * 0.5D,
            at.height * 0.3D,
            at.width * 0.5D,
            speed);
    }

    /** A cloud of coloured swirls: a count of zero turns the offsets into the colour. */
    static void cloud(WorldServer world, double x, double y, double z, double radius, int color) {
        for (int i = 0; i < radius * 16.0D; i++) {
            world.func_147487_a(
                "mobSpell",
                x + world.rand.nextGaussian() * radius * 0.5D,
                y + world.rand.nextDouble() * 1.5D,
                z + world.rand.nextGaussian() * radius * 0.5D,
                0,
                Math.max(0.01D, (color >> 16 & 255) / 255.0D),
                (color >> 8 & 255) / 255.0D,
                (color & 255) / 255.0D,
                1.0D);
        }
    }
}
