package com.marrybye.oceansandcaves.mixins.early.minecraft;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.marrybye.oceansandcaves.common.entity.EntityDrowned;
import com.marrybye.oceansandcaves.common.entity.mob.BiomeZombie;

/**
 * 26.4 {@code Zombie} drowning tracker: a regular zombie whose eyes stay in water for 600 ticks (30 s) starts
 * converting, then converts to a {@link EntityDrowned} 300 ticks (15 s) later with the conversion sound. The zombies of
 * the
 * biomes become ordinary zombies first. Zombie
 * villagers do not convert (26.4 {@code ZombieVillager.convertsInWater()} returns false). Equipment, custom name,
 * persistence, baby state and active potion effects are carried over like 26.4 {@code ConversionType.SINGLE}.
 */
@Mixin(EntityZombie.class)
public abstract class EntityZombieMixin extends EntityMob {

    protected EntityZombieMixin(World worldIn) {
        super(worldIn);
    }

    @Unique
    private static final int AQUA$DROWNING_AFFLICTION_TICKS = 600;
    @Unique
    private static final int AQUA$DROWNING_CONVERSION_TICKS = 300;

    @Unique
    private int aqua$inWaterTime;
    @Unique
    private int aqua$drownedConversionTime = -1;
    @Unique
    private boolean aqua$convertingDrowned;

    @Inject(method = "onLivingUpdate", at = @At("TAIL"))
    private void aqua$drownedConversionTick(CallbackInfo ci) {
        if (this.worldObj == null || this.worldObj.isRemote || !this.isEntityAlive()) return;
        EntityZombie zombie = (EntityZombie) (Object) this;
        if (zombie instanceof net.minecraft.entity.monster.EntityPigZombie) return;
        if (zombie.isVillager()) return;
        if (zombie instanceof BiomeZombie biome && !biome.convertsInWater()) return;
        if (this.isInsideOfMaterial(Material.water)) {
            if (this.aqua$convertingDrowned) {
                --this.aqua$drownedConversionTime;
                if (this.aqua$drownedConversionTime < 0) {
                    this.aqua$convertToDrowned(zombie);
                }
            } else {
                ++this.aqua$inWaterTime;
                if (this.aqua$inWaterTime >= AQUA$DROWNING_AFFLICTION_TICKS) {
                    this.aqua$drownedConversionTime = AQUA$DROWNING_CONVERSION_TICKS;
                    this.aqua$convertingDrowned = true;
                }
            }
        } else {
            this.aqua$inWaterTime = -1;
            this.aqua$convertingDrowned = false;
        }
    }

    @Unique
    private EntityMob aqua$drownedForm(BiomeZombie biome, boolean child) {
        if (biome == null) {
            EntityDrowned drowned = new EntityDrowned(this.worldObj);
            drowned.setChild(child);
            return drowned;
        }
        EntityZombie zombie = new EntityZombie(this.worldObj);
        zombie.setChild(child);
        return zombie;
    }

    @Unique
    private void aqua$convertToDrowned(EntityZombie zombie) {
        EntityLiving living = zombie;
        BiomeZombie biome = zombie instanceof BiomeZombie own ? own : null;
        EntityMob drowned = aqua$drownedForm(biome, zombie.isChild());
        drowned.copyLocationAndAnglesFrom(zombie);
        for (int slot = 0; slot < 5; ++slot) {
            ItemStack stack = living.getEquipmentInSlot(slot);
            if (stack != null) {
                drowned.setCurrentItemOrArmor(slot, stack.copy());
            }
            drowned.setEquipmentDropChance(slot, this.equipmentDropChances[slot]);
        }
        if (living.hasCustomNameTag()) {
            drowned.setCustomNameTag(living.getCustomNameTag());
        }
        drowned.setAlwaysRenderNameTag(living.getAlwaysRenderNameTag());
        if (zombie.isNoDespawnRequired()) {
            drowned.func_110163_bv();
        }
        for (PotionEffect effect : living.getActivePotionEffects()) {
            drowned.addPotionEffect(new PotionEffect(effect));
        }
        drowned.setHealth(drowned.getMaxHealth());
        this.worldObj.spawnEntityInWorld(drowned);
        this.worldObj.playSoundAtEntity(
            drowned,
            biome == null ? "oceansandcaves:entity.drowned.converted_to_zombie" : biome.getConversionSound(),
            1.0F,
            1.0F);
        zombie.setDead();
    }

    @Inject(method = "writeEntityToNBT", at = @At("TAIL"))
    private void aqua$writeDrownedConversion(NBTTagCompound tag, CallbackInfo ci) {
        if (this.aqua$convertingDrowned) {
            tag.setInteger("DrownedConversionTime", this.aqua$drownedConversionTime);
        } else {
            tag.setInteger("DrownedConversionTime", -1);
        }
        tag.setInteger("InWaterTime", this.isInsideOfMaterial(Material.water) ? this.aqua$inWaterTime : -1);
    }

    @Inject(method = "readEntityFromNBT", at = @At("TAIL"))
    private void aqua$readDrownedConversion(NBTTagCompound tag, CallbackInfo ci) {
        this.aqua$inWaterTime = tag.getInteger("InWaterTime");
        int conversion = tag.hasKey("DrownedConversionTime") ? tag.getInteger("DrownedConversionTime") : -1;
        if (conversion != -1) {
            this.aqua$drownedConversionTime = conversion;
            this.aqua$convertingDrowned = true;
        } else {
            this.aqua$convertingDrowned = false;
        }
    }
}
