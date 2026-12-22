package com.marrybye.oceansandcaves.common;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.S2APacketParticles;
import net.minecraft.util.MathHelper;
import net.minecraft.util.WeightedRandomFishable;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.FishingHooks;

import com.marrybye.oceansandcaves.common.fluid.FluidlogManager;
import com.marrybye.oceansandcaves.common.item.ModItems;
import com.marrybye.oceansandcaves.config.ConfigHandler;

/**
 * Fishing rules of 26.4 {@code FishingHook} and its loot tables. Catches still come from Forge's {@link FishingHooks}
 * lists, so fish, junk and treasure of other mods stay available.
 */
public final class ModernFishing {

    /**
     * A rod reaches 32 blocks and fish start 8 blocks away from the bobber. Vanilla 1.7.10 sends particles only 16
     * blocks far, so distant bites came unannounced.
     */
    private static final double PARTICLE_RANGE_SQ = 40.0D * 40.0D;
    /** Rolls that {@link FishingHooks} maps to each category at luck 0 and lure 0. */
    private static final float JUNK_ROLL = 0.05F;
    private static final float TREASURE_ROLL = 0.125F;
    private static final float FISH_ROLL = 0.5F;

    private ModernFishing() {}

    public static boolean enabled() {
        return ConfigHandler.OceanConfig.modernFishing;
    }

    public static void initLoot() {
        FishingHooks.addTreasure(new WeightedRandomFishable(new ItemStack(ModItems.nautilusShell), 1));
        if (!enabled()) return;
        // The lily pad moved from treasure to junk.
        Random random = new Random();
        Item lilyPad = Item.getItemFromBlock(Blocks.waterlily);
        FishingHooks.removeTreasure(
            entry -> entry.func_150708_a(random)
                .getItem() != lilyPad);
        FishingHooks.addJunk(new WeightedRandomFishable(new ItemStack(Blocks.waterlily), 17));
    }

    /** 26.4 {@code gameplay/fishing}: junk 10 - 2 * luck, treasure 5 + 2 * luck in open water only, fish 85 - luck. */
    public static float rollCategory(Random random, int luck, boolean openWater) {
        int junk = Math.max(0, 10 - 2 * luck);
        int treasure = openWater ? Math.max(0, 5 + 2 * luck) : 0;
        int fish = Math.max(0, 85 - luck);
        int total = junk + treasure + fish;
        int roll = total == 0 ? 0 : random.nextInt(total);
        if (roll < junk) return JUNK_ROLL;
        return roll < junk + treasure ? TREASURE_ROLL : FISH_ROLL;
    }

    /** Four layers of 5x5 around the bobber: still water below, then only air and lily pads above it. */
    public static boolean isOpenWater(World world, double posX, double posY, double posZ) {
        int x = MathHelper.floor_double(posX);
        int y = MathHelper.floor_double(posY);
        int z = MathHelper.floor_double(posZ);
        boolean aboveWater = false;
        for (int dy = -1; dy <= 2; dy++) {
            boolean water = isStillWater(world, x, y + dy, z);
            if (water && aboveWater || !water && dy == -1) return false;
            aboveWater = !water;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    boolean matches = water ? isStillWater(world, x + dx, y + dy, z + dz)
                        : isOpenAir(world, x + dx, y + dy, z + dz);
                    if (!matches) return false;
                }
            }
        }
        return true;
    }

    private static boolean isOpenAir(World world, int x, int y, int z) {
        return world.isAirBlock(x, y, z) || world.getBlock(x, y, z) == Blocks.waterlily;
    }

    private static boolean isStillWater(World world, int x, int y, int z) {
        if (FluidlogManager.getLiquidLevel(world, x, y, z) != 0) return false;
        Block block = world.getBlock(x, y, z);
        return block.getCollisionBoundingBoxFromPool(world, x, y, z) == null;
    }

    /** Whether a particle at the top of a block lies on still water. */
    public static boolean isWaterSurface(World world, double x, double y, double z) {
        return FluidlogManager.getLiquidLevel(
            world,
            MathHelper.floor_double(x),
            MathHelper.floor_double(y - 0.5D),
            MathHelper.floor_double(z)) == 0;
    }

    public static void sendParticles(WorldServer world, String name, double x, double y, double z, int count,
        double spreadX, double spreadY, double spreadZ, double speed) {
        S2APacketParticles packet = new S2APacketParticles(
            name,
            (float) x,
            (float) y,
            (float) z,
            (float) spreadX,
            (float) spreadY,
            (float) spreadZ,
            (float) speed,
            count);
        for (Object entry : world.playerEntities) {
            EntityPlayerMP player = (EntityPlayerMP) entry;
            if (player.getDistanceSq(x, y, z) > PARTICLE_RANGE_SQ) continue;
            player.playerNetServerHandler.sendPacket(packet);
        }
    }
}
