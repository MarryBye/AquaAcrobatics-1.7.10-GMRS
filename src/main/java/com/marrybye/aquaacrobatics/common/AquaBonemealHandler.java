package com.marrybye.aquaacrobatics.common;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.entity.player.BonemealEvent;

import com.marrybye.aquaacrobatics.common.block.BlockCoral;
import com.marrybye.aquaacrobatics.common.block.BlockSeagrass;
import com.marrybye.aquaacrobatics.common.block.ModBlocks;
import com.marrybye.aquaacrobatics.common.world.AquaBiomes;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * 26.4 {@code BoneMealItem.growWaterPlant}: applying bone meal to a solid ocean floor block with full source water
 * above grows seagrass (and coral plants/fans in Warm Oceans) in a small random area around the clicked water cell.
 */
public class AquaBonemealHandler {

    @SubscribeEvent
    public void onBonemeal(BonemealEvent event) {
        if (event.isCanceled() || event.world == null || event.entityPlayer == null) return;
        World world = event.world;
        int x = event.x;
        int y = event.y;
        int z = event.z;
        Block clicked = event.block;
        if (clicked == null || clicked instanceof net.minecraft.block.IGrowable) return;
        if (!clicked.getMaterial()
            .isSolid() || !clicked.isOpaqueCube() || !clicked.renderAsNormalBlock()) return;

        int waterX = x;
        int waterY = y + 1;
        int waterZ = z;
        int clickedFace = 1;
        EntityPlayer player = event.entityPlayer;
        Vec3 eye = Vec3
            .createVectorHelper(player.posX, player.boundingBox.minY + (double) player.getEyeHeight(), player.posZ);
        Vec3 look = player.getLookVec();
        Vec3 reach = eye.addVector(look.xCoord * 5.0D, look.yCoord * 5.0D, look.zCoord * 5.0D);
        MovingObjectPosition mop = world.rayTraceBlocks(eye, reach, false);
        if (mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
            && mop.blockX == x
            && mop.blockY == y
            && mop.blockZ == z) {
            clickedFace = mop.sideHit;
            ForgeDirection dir = ForgeDirection.getOrientation(clickedFace);
            waterX = x + dir.offsetX;
            waterY = y + dir.offsetY;
            waterZ = z + dir.offsetZ;
        }
        if (!isSourceWater(world, waterX, waterY, waterZ)) return;

        event.setResult(Event.Result.ALLOW);
        if (world.isRemote) return;
        growWaterPlant(world, waterX, waterY, waterZ, clickedFace);
    }

    private static boolean isSourceWater(World world, int x, int y, int z) {
        if (y < 0 || y > 255 || !world.blockExists(x, y, z)) return false;
        Block block = world.getBlock(x, y, z);
        return (block == Blocks.water || block == Blocks.flowing_water) && world.getBlockMetadata(x, y, z) == 0;
    }

    private static boolean isWarmCoralBiome(BiomeGenBase biome, long seed, int x, int z) {
        if (biome == AquaBiomes.warmOcean || biome == AquaBiomes.deepWarmOcean) return true;
        return AquaBiomes.isWarmReef(biome, seed, x, z) && !AquaBiomes.isLukewarm(biome, seed, x, z);
    }

    private static void growWaterPlant(World world, int startX, int startY, int startZ, int clickedFace) {
        long seed = world.getSeed();
        outer: for (int j = 0; j < 128; j++) {
            int tx = startX;
            int ty = startY;
            int tz = startZ;
            for (int i = 0; i < j / 16; i++) {
                tx += world.rand.nextInt(3) - 1;
                ty += (world.rand.nextInt(3) - 1) * world.rand.nextInt(3) / 2;
                tz += world.rand.nextInt(3) - 1;
                if (!world.blockExists(tx, ty, tz)) continue outer;
                if (world.getBlock(tx, ty, tz)
                    .isNormalCube()) continue outer;
            }
            if (!world.blockExists(tx, ty, tz)) continue;

            if (isSourceWater(world, tx, ty, tz)) {
                Block toPlace = ModBlocks.seagrass;
                int meta = 0;
                boolean wallFan = false;
                BiomeGenBase biome = world.getBiomeGenForCoords(tx, tz);
                if (isWarmCoralBiome(biome, seed, tx, tz)) {
                    if (j == 0 && clickedFace >= 2 && clickedFace <= 5) {
                        wallFan = true;
                    } else if (world.rand.nextInt(4) == 0) {
                        int choice = world.rand.nextInt(3);
                        if (choice == 1) {
                            toPlace = ModBlocks.coralPlant;
                            meta = world.rand.nextInt(BlockCoral.COLOURS);
                        } else if (choice == 2) {
                            toPlace = ModBlocks.coralFan;
                            meta = world.rand.nextInt(BlockCoral.COLOURS);
                        }
                    }
                }
                if (wallFan) {
                    int coralMeta = world.rand.nextInt(BlockCoral.COLOURS);
                    boolean placed = false;
                    int startDir = clickedFace >= 2 && clickedFace <= 5 ? clickedFace - 2 : 0;
                    for (int d = 0; d < 4 && !placed; d++) {
                        ForgeDirection tryFacing = ForgeDirection.getOrientation(2 + ((startDir + d) & 3));
                        Block candidate = ModBlocks.coralWallFan(tryFacing);
                        if (candidate != null && candidate.canBlockStay(world, tx, ty, tz)) {
                            world.setBlock(tx, ty, tz, candidate, coralMeta, 3);
                            placed = true;
                        }
                    }
                    if (placed) continue;
                    toPlace = ModBlocks.seagrass;
                }
                if (!canUnderwaterPlantStay(world, tx, ty, tz, toPlace)) continue;
                world.setBlock(tx, ty, tz, toPlace, meta, 3);
                continue;
            }

            Block current = world.getBlock(tx, ty, tz);
            if (current == ModBlocks.seagrass && world.rand.nextInt(10) == 0) {
                ((BlockSeagrass) ModBlocks.seagrass).func_149853_b(world, world.rand, tx, ty, tz);
            }
        }
    }

    private static boolean canUnderwaterPlantStay(World world, int x, int y, int z, Block plant) {
        Block below = world.getBlock(x, y - 1, z);
        boolean supported = below.isSideSolid(world, x, y - 1, z, ForgeDirection.UP);
        if (!supported) return false;
        if (plant == ModBlocks.seagrass) {
            Block above = world.getBlock(x, y + 1, z);
            return above.getMaterial() == Material.water && (above == Blocks.water || above == Blocks.flowing_water);
        }
        if (plant == ModBlocks.coralPlant || plant == ModBlocks.coralFan) {
            return below.getMaterial() != Material.water;
        }
        return false;
    }
}
