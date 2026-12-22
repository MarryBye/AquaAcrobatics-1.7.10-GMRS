package com.marrybye.oceansandcaves.common.block.cave;

import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.OceansAndCaves;

/** 26.4 {@code PotentSulfurBlockEntity}: noxious gas, the pause between two eruptions and the push of the geyser. */
public class TileEntityPotentSulfur extends TileEntity {

    private static final int MAX_WATER = 4;
    /** Magma and lava also drive a geyser through the deep water of an ocean, which 26.4 does not know. */
    private static final int MAX_DEPTH = 60;
    private static final int FORCE_HEIGHT = 6;
    private static final int PLUME_PERIOD = 20;
    private static final int SOUND_PERIOD = 40;
    private static final double GAS_RANGE = 3.0D;
    private static final long GEYSER_SALT = -904011478L;

    /** Seconds until the next change between dormant and erupting, -1 when they still have to be chosen. */
    private int countdown = -1;
    private boolean checked;
    /** Client only: the state of the last tick and the age of the eruption. */
    private int lastState = -1;
    private int eruptionAge;

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        if (tag.hasKey("countdown")) countdown = tag.getInteger("countdown");
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("countdown", countdown);
    }

    void resetCountdown() {
        countdown = -1;
    }

    @Override
    public void updateEntity() {
        if (!checked) {
            checked = true;
            // World generation places the block before the water above it.
            if (!worldObj.isRemote) BlockPotentSulfur.update(worldObj, xCoord, yCoord, zCoord);
        }
        int state = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
        if (worldObj.isRemote) {
            if (state != lastState) eruptionAge = 0;
            lastState = state;
        }
        if (state == BlockPotentSulfur.DRY) return;
        boolean erupting = state >= BlockPotentSulfur.ERUPTING;
        long time = worldObj.getTotalWorldTime();
        if (!erupting && time % (worldObj.isRemote ? 20 : 10) != 0) return;
        int gasY = findGasY(state >= BlockPotentSulfur.DORMANT ? MAX_DEPTH : MAX_WATER);
        if (gasY < 0) {
            eruptionAge++;
            return;
        }
        int depth = gasY - yCoord - 1;
        int water = Math.min(depth, MAX_WATER);
        if (erupting) launch(depth, water);
        if (worldObj.isRemote) {
            if (erupting) showGeyser(state, gasY, depth, water);
            else if (depth <= MAX_WATER) OceansAndCaves.proxy.spawnNoxiousGasCloud(worldObj, xCoord, gasY, zCoord);
            return;
        }
        if (!erupting && depth <= MAX_WATER) spreadGas(gasY);
        if ((state == BlockPotentSulfur.DORMANT || state == BlockPotentSulfur.ERUPTING) && time % 20 == 0) {
            countDown(state, water);
        }
    }

    private void showGeyser(int state, int gasY, int depth, int water) {
        if (depth > MAX_WATER) {
            for (int i = 0; i < depth / 3; i++) {
                OceansAndCaves.proxy.spawnSulfurBubble(
                    worldObj,
                    xCoord + worldObj.rand.nextDouble(),
                    yCoord + 1 + worldObj.rand.nextDouble() * depth,
                    zCoord + worldObj.rand.nextDouble());
            }
        }
        if (eruptionAge % PLUME_PERIOD == 0) {
            OceansAndCaves.proxy.spawnGeyser(worldObj, xCoord + 0.5D, gasY, zCoord + 0.5D, water);
        }
        if (eruptionAge % SOUND_PERIOD == 0) {
            worldObj.playSound(
                xCoord + 0.5D,
                gasY + 0.5D,
                zCoord + 0.5D,
                state == BlockPotentSulfur.CONTINUOUS
                    ? "oceansandcaves:block.potent_sulfur.geyser_continuous_eruption_active"
                    : "oceansandcaves:block.potent_sulfur.geyser_eruption_active",
                1.0F,
                1.0F,
                false);
        }
        eruptionAge++;
    }

    private void countDown(int state, int water) {
        if (countdown <= 0) {
            // Every geyser keeps its own rhythm.
            long hash = xCoord * 3129871L ^ zCoord * 116129781L ^ yCoord;
            Random random = new Random(worldObj.getSeed() ^ GEYSER_SALT ^ hash * hash * 42317861L + hash * 11L);
            int pause = 15 + random.nextInt(16);
            countdown = state == BlockPotentSulfur.DORMANT ? 10 * (water - 1) + pause : water + random.nextInt(2);
        }
        if (--countdown == 0) {
            BlockPotentSulfur.setState(
                worldObj,
                xCoord,
                yCoord,
                zCoord,
                state == BlockPotentSulfur.DORMANT ? BlockPotentSulfur.ERUPTING : BlockPotentSulfur.DORMANT);
        }
        markDirty();
    }

    private static boolean isPassable(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        return block.getCollisionBoundingBoxFromPool(world, x, y, z) == null;
    }

    /** @return height of the first free block above at most so many blocks of water, or -1 */
    private int findGasY(int most) {
        for (int y = yCoord + 1; y <= yCoord + most + 1; y++) {
            if (!isPassable(worldObj, xCoord, y, zCoord)) return -1;
            if (!BlockPotentSulfur.isWaterSource(worldObj, xCoord, y, zCoord)) return y;
        }
        return -1;
    }

    @SuppressWarnings("unchecked")
    private void launch(int depth, int water) {
        int height = 0;
        while (height < depth - water + FORCE_HEIGHT * water
            && isPassable(worldObj, xCoord, yCoord + 1 + height, zCoord)) height++;
        if (height == 0) return;
        AxisAlignedBB column = AxisAlignedBB
            .getBoundingBox(xCoord, yCoord + 1, zCoord, xCoord + 1, yCoord + 1 + height, zCoord + 1);
        for (Entity entity : (List<Entity>) worldObj.getEntitiesWithinAABB(Entity.class, column)) {
            if (entity.isDead) continue;
            boolean player = entity instanceof EntityPlayer;
            // The server only learns the speed of a player from the positions.
            double speed = player && !worldObj.isRemote ? entity.posY - entity.lastTickPosY : entity.motionY;
            if (speed > -0.5D && entity.fallDistance > 1.0F) entity.fallDistance = 1.0F;
            if (entity.ridingEntity != null || entity instanceof EntityDragon) continue;
            if (player && ((EntityPlayer) entity).capabilities.isFlying) continue;
            if (entity.motionY < 0.3D + water * 0.1D) entity.motionY += 0.2D;
        }
    }

    @SuppressWarnings("unchecked")
    private void spreadGas(int gasY) {
        AxisAlignedBB area = AxisAlignedBB
            .getBoundingBox(xCoord - 2.5D, gasY, zCoord - 2.5D, xCoord + 3.5D, gasY + 1, zCoord + 3.5D);
        for (EntityLivingBase entity : (List<EntityLivingBase>) worldObj
            .getEntitiesWithinAABB(EntityLivingBase.class, area)) {
            double eyeY = entity.boundingBox.minY + entity.getEyeHeight();
            if (entity.isEntityAlive()
                && isReachedByGas(worldObj, xCoord, gasY, zCoord, entity.posX, eyeY, entity.posZ)) {
                entity.addPotionEffect(new PotionEffect(Potion.confusion.id, 80, 0, true));
            }
        }
    }

    /** The gas lies on the water: a place is reached when there is water below it and nothing in between. */
    public static boolean isReachedByGas(World world, int sourceX, int sourceY, int sourceZ, double x, double y,
        double z) {
        int blockX = MathHelper.floor_double(x);
        int blockY = MathHelper.floor_double(y);
        int blockZ = MathHelper.floor_double(z);
        if (!isPassable(world, blockX, blockY, blockZ)) return false;
        double dx = x - sourceX - 0.5D;
        double dy = y - sourceY - 0.5D;
        double dz = z - sourceZ - 0.5D;
        if (dx * dx + dy * dy + dz * dz > GAS_RANGE * GAS_RANGE) return false;
        return BlockPotentSulfur.isWaterSource(world, blockX, MathHelper.floor_double(y - 1.0D), blockZ)
            && world.func_147447_a(
                Vec3.createVectorHelper(sourceX + 0.5D, sourceY - 0.5D, sourceZ + 0.5D),
                Vec3.createVectorHelper(x, y - 1.0D, z),
                false,
                true,
                false) == null;
    }
}
