package com.marrybye.oceansandcaves.common.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.block.cave.BlockCaveModel;
import com.marrybye.oceansandcaves.common.entity.EntityTurtle;

/** 26.4 {@code TurtleEggBlock}. Metadata: the number of eggs less one, plus four for every crack in the shell. */
public class BlockTurtleEgg extends BlockCaveModel {

    public static final int MAX_EGGS = 4;
    private static final int LAST_STAGE = 2;
    private static final String[] COUNTS = { "", "two_", "three_", "four_" };
    private static final String[] CRACKS = { "", "slightly_cracked_", "very_cracked_" };
    private static final String SOUND = "oceansandcaves:entity.turtle.egg_";

    public BlockTurtleEgg() {
        super(Material.cake, "turtle_egg", "turtle_egg");
        setHardness(0.5F);
        setStepSound(soundTypeStone);
        setTickRandomly(true);
    }

    public static int eggs(int meta) {
        return (meta & 3) + 1;
    }

    private static int stage(int meta) {
        return Math.min(LAST_STAGE, meta >> 2);
    }

    @Override
    public String getModel(IBlockAccess world, int x, int y, int z, int meta) {
        int eggs = eggs(meta);
        return COUNTS[eggs - 1] + CRACKS[stage(meta)] + (eggs > 1 ? "turtle_eggs" : "turtle_egg");
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        if (eggs(world.getBlockMetadata(x, y, z)) > 1) setPixelBounds(14.0D, 0.0D, 7.0D);
        else setBlockBounds(0.1875F, 0.0F, 0.1875F, 0.75F, 0.4375F, 0.75F);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        setBlockBoundsBasedOnState(world, x, y, z);
        return AxisAlignedBB
            .getBoundingBox(x + this.minX, y, z + this.minZ, x + this.maxX, y + this.maxY, z + this.maxZ);
    }

    // --- hatching ----------------------------------------------------------------------------------------------------

    /** Mostly in the hour before sunrise and only on sand. */
    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        if (world.isRemote || !EntityTurtle.isSand(world, x, y - 1, z)) return;
        float time = world.getCelestialAngle(1.0F);
        if ((time <= 0.65F || time >= 0.69F) && random.nextInt(500) != 0) return;
        int meta = world.getBlockMetadata(x, y, z);
        if (stage(meta) < LAST_STAGE) {
            sound(world, x, y, z, "crack");
            world.setBlockMetadataWithNotify(x, y, z, meta + 4, 2);
            return;
        }
        sound(world, x, y, z, "hatch");
        world.playAuxSFX(2001, x, y, z, Block.getIdFromBlock(this) + (meta << 12));
        world.setBlockToAir(x, y, z);
        for (int i = 0; i < eggs(meta); i++) {
            EntityTurtle turtle = new EntityTurtle(world);
            turtle.setGrowingAge(-24000);
            turtle.setHome(x, y, z);
            turtle.func_110163_bv();
            turtle.setLocationAndAngles(x + 0.3D + i * 0.2D, y, z + 0.3D, random.nextFloat() * 360.0F, 0.0F);
            world.spawnEntityInWorld(turtle);
        }
    }

    private static void sound(World world, int x, int y, int z, String name) {
        world.playSoundEffect(x + 0.5D, y + 0.5D, z + 0.5D, SOUND + name, 0.7F, 0.9F + world.rand.nextFloat() * 0.2F);
    }

    // --- breaking ----------------------------------------------------------------------------------------------------

    private void breakOne(World world, int x, int y, int z) {
        int meta = world.getBlockMetadata(x, y, z);
        sound(world, x, y, z, "break");
        world.playAuxSFX(2001, x, y, z, Block.getIdFromBlock(this) + (meta << 12));
        if (eggs(meta) > 1) world.setBlockMetadataWithNotify(x, y, z, meta - 1, 2);
        else world.setBlockToAir(x, y, z);
    }

    private void trample(World world, int x, int y, int z, Entity entity, int chance) {
        if (world.isRemote || !(entity instanceof EntityLivingBase)
            || entity instanceof EntityTurtle
            || entity instanceof EntityBat
            || !(entity instanceof EntityPlayer) && !world.getGameRules()
                .getGameRuleBooleanValue("mobGriefing")
            || world.rand.nextInt(chance) != 0) return;
        breakOne(world, x, y, z);
    }

    @Override
    public void onEntityWalking(World world, int x, int y, int z, Entity entity) {
        trample(world, x, y, z, entity, 100);
    }

    @Override
    public void onFallenUpon(World world, int x, int y, int z, Entity entity, float distance) {
        if (!(entity instanceof EntityZombie)) trample(world, x, y, z, entity, 3);
    }

    /** A blow takes one egg. */
    @Override
    public boolean removedByPlayer(World world, EntityPlayer player, int x, int y, int z, boolean willHarvest) {
        int meta = world.getBlockMetadata(x, y, z);
        if (player.capabilities.isCreativeMode || eggs(meta) == 1) {
            return super.removedByPlayer(world, player, x, y, z, willHarvest);
        }
        if (!world.isRemote) sound(world, x, y, z, "break");
        return world.setBlockMetadataWithNotify(x, y, z, meta - 1, 3);
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return null;
    }

    @Override
    protected boolean canSilkHarvest() {
        return true;
    }

    @Override
    protected ItemStack createStackedBlock(int meta) {
        return new ItemStack(this);
    }

    @Override
    public int getDamageValue(World world, int x, int y, int z) {
        return 0;
    }
}
