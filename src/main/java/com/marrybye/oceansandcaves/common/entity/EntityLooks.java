package com.marrybye.oceansandcaves.common.entity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

import com.marrybye.oceansandcaves.common.entity.mob.BiomeCreeper;
import com.marrybye.oceansandcaves.common.entity.mob.BiomeEnderman;
import com.marrybye.oceansandcaves.common.entity.mob.BiomeSkeleton;
import com.marrybye.oceansandcaves.common.entity.mob.BiomeSlime;
import com.marrybye.oceansandcaves.common.entity.mob.BiomeSpider;
import com.marrybye.oceansandcaves.common.entity.mob.BiomeZombie;
import com.marrybye.oceansandcaves.common.entity.mob.MobTheme;
import com.marrybye.oceansandcaves.common.world.AquaBiomes;
import com.marrybye.oceansandcaves.network.NetworkHandler;
import com.marrybye.oceansandcaves.network.message.PacketEntityLook;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Looks of one and the same mob, only the texture differs. Farm animals look like the climate they were born in, as
 * cows, pigs and chickens do in 26.4; squid and turtles also know the biomes of {@link MobTheme}, and bats, frogs and
 * tadpoles its caves too; every biome mob has two looks by chance. A look is chosen once, saved with the mob and sent
 * to
 * everybody who sees it.
 */
public final class EntityLooks {

    /** The endings of the texture files. Two looks per place; look 0 is the texture that the mob has anyway. */
    public static final String[] NAMES = { null, "temperate", "cold", "cold_2", "warm", "warm_2", "desert", "desert_2",
        "swamp", "swamp_2", "jungle", "jungle_2", "mesa", "mesa_2", "lush", "lush_2", "hot", "hot_2", "sulfur",
        "sulfur_2", "dripstone", "dripstone_2" };
    /** Everything but the caves, where neither squid nor turtles live. The looks of the caves are the last ones. */
    public static final int SURFACE = 14;
    /** Temperate, cold and warm. */
    public static final int CLIMATES = 6;
    private static final int PER_PLACE = 2;
    private static final int COLD = 1;
    private static final int WARM = 2;
    private static final String TAG = "oceansandcaves.look";
    /** The age that {@code EntityAIMate} gives both parents right before the child joins the world. */
    private static final int AGE_AFTER_BREEDING = 6000;

    /** How many looks a mob has. Exact classes: animals of other mods that extend these have own textures. */
    private static int count(Entity entity) {
        Class<?> type = entity.getClass();
        if (type == EntityCow.class || type == EntityPig.class
            || type == EntityChicken.class
            || type == EntitySheep.class
            || type == EntityWolf.class) return CLIMATES;
        if (type == EntitySquid.class || type == EntityTurtle.class) return SURFACE;
        if (type == EntityBat.class || type == EntityFrog.class || type == EntityTadpole.class) return NAMES.length;
        return isBiomeMob(entity) ? PER_PLACE : 0;
    }

    private static boolean isBiomeMob(Entity entity) {
        return entity instanceof BiomeZombie || entity instanceof BiomeSkeleton
            || entity instanceof BiomeSpider
            || entity instanceof BiomeCreeper
            || entity instanceof BiomeEnderman
            || entity instanceof BiomeSlime;
    }

    public static int get(Entity entity) {
        return MathHelper.clamp_int(
            entity.getEntityData()
                .getByte(TAG),
            0,
            NAMES.length - 1);
    }

    /** Before the mob joins the world, or everybody who sees it already keeps the old look. */
    public static void set(Entity entity, int look) {
        entity.getEntityData()
            .setByte(TAG, (byte) look);
    }

    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent event) {
        Entity entity = event.entity;
        if (event.world.isRemote) return;
        int count = count(entity);
        NBTTagCompound data = entity.getEntityData();
        if (count == 0 || data.hasKey(TAG)) return;
        Entity parent = findParent(entity);
        if (parent != null) {
            set(entity, get(parent));
            return;
        }
        int place = count >= SURFACE ? place(event.world, entity)
            : count == CLIMATES
                ? climate(event.world, MathHelper.floor_double(entity.posX), MathHelper.floor_double(entity.posZ))
                : 0;
        if (place * PER_PLACE >= count) {
            place = climate(event.world, MathHelper.floor_double(entity.posX), MathHelper.floor_double(entity.posZ));
        }
        set(entity, place * PER_PLACE + event.world.rand.nextInt(PER_PLACE));
    }

    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking event) {
        if (!(event.entityPlayer instanceof EntityPlayerMP player) || count(event.target) == 0) return;
        int look = get(event.target);
        if (look != 0) NetworkHandler.INSTANCE.sendTo(new PacketEntityLook(event.target.getEntityId(), look), player);
    }

    /** 26.4: a child looks like one of its parents. */
    private static Entity findParent(Entity child) {
        if (!(child instanceof EntityAgeable ageable) || ageable.getGrowingAge() >= 0) return null;
        List<Entity> parents = new ArrayList<>();
        for (Object near : child.worldObj
            .getEntitiesWithinAABB(child.getClass(), child.boundingBox.expand(4.0D, 2.0D, 4.0D))) {
            if (((EntityAgeable) near).getGrowingAge() == AGE_AFTER_BREEDING) parents.add((Entity) near);
        }
        return parents.isEmpty() ? null : parents.get(child.worldObj.rand.nextInt(parents.size()));
    }

    /** The biome or the kind of the cave; the climate where there is nothing special. */
    private static int place(World world, Entity entity) {
        int x = MathHelper.floor_double(entity.posX);
        int y = MathHelper.floor_double(entity.posY);
        int z = MathHelper.floor_double(entity.posZ);
        if (AquaBiomes.isBeach(world.getBiomeGenForCoords(x, z))) {
            // A beach has no character of its own, it looks like the land behind it.
            for (int i = 0; i < 16; i++) {
                double angle = i * Math.PI / 4.0D;
                int distance = i < 8 ? 12 : 28;
                int landX = x + (int) Math.round(Math.cos(angle) * distance);
                int landZ = z + (int) Math.round(Math.sin(angle) * distance);
                BiomeGenBase land = world.getBiomeGenForCoords(landX, landZ);
                if (AquaBiomes.isBeach(land) || AquaBiomes.isOcean(land) || AquaBiomes.isRiver(land)) continue;
                x = landX;
                z = landZ;
                break;
            }
        }
        MobTheme theme = MobTheme.at(world, x, y, z);
        // 26.4 counts the mangrove swamp as a warm place for frogs.
        if (theme == null || theme == MobTheme.SWAMP && AquaBiomes.isMangroveSwamp(world.getBiomeGenForCoords(x, z))) {
            return climate(world, x, z);
        }
        return switch (theme) {
            case FROST -> COLD;
            case DESERT -> 3;
            case SWAMP -> 4;
            case JUNGLE -> 5;
            case MESA -> 6;
            case LUSH -> 7;
            case HOT -> 8;
            case SULFUR -> 9;
            case DRIPSTONE -> 10;
        };
    }

    /** The borders between the climates are those of the 26.4 biome tags for animal variants. */
    private static int climate(World world, int x, int z) {
        BiomeGenBase biome = world.getBiomeGenForCoords(x, z);
        if (AquaBiomes.isOcean(biome)) {
            if (AquaBiomes.isCold(biome, world.getSeed(), x, z)) return COLD;
            return AquaBiomes.isWarm(biome, world.getSeed(), x, z) ? WARM : 0;
        }
        if (biome.getEnableSnow() || biome.temperature < 0.35F) return COLD;
        return biome.temperature >= 0.95F || AquaBiomes.isMangroveSwamp(biome) ? WARM : 0;
    }
}
