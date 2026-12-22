package com.marrybye.oceansandcaves.common.world.cave;

import net.minecraft.block.Block;
import net.minecraft.block.BlockGrass;
import net.minecraft.block.BlockMycelium;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.block.ModBlocks;
import com.marrybye.oceansandcaves.common.block.cave.CaveBlocks;
import com.marrybye.oceansandcaves.common.world.OceanBlockPlacer;

/**
 * Block groups of the cave features, 26.4 block tags. Every lookup stays inside loaded chunks: outside them it answers
 * null, which belongs to no group.
 */
final class CaveTerrain {

    private CaveTerrain() {}

    static Block get(World world, int x, int y, int z) {
        return OceanBlockPlacer.getBlockLoaded(world, x, y, z);
    }

    static boolean set(World world, int x, int y, int z, Block block, int meta) {
        return OceanBlockPlacer.setBlockFast(world, x, y, z, block, meta);
    }

    static boolean isAir(Block block) {
        return block != null && block.getMaterial() == Material.air;
    }

    static boolean isWater(Block block) {
        return block == Blocks.water || block == Blocks.flowing_water;
    }

    static boolean isLava(Block block) {
        return block == Blocks.lava || block == Blocks.flowing_lava;
    }

    static boolean isAirOrWater(Block block) {
        return isAir(block) || isWater(block);
    }

    static boolean isSolid(Block block) {
        return block != null && block.getMaterial()
            .isSolid();
    }

    /** {@code base_stone_overworld}: stone and what other mods generate in its place, such as deepslate and tuff. */
    static boolean isBaseStone(World world, int x, int y, int z) {
        Block block = get(world, x, y, z);
        if (block == Blocks.stone) return true;
        return block != null && block.isOpaqueCube()
            && block.getMaterial() == Material.rock
            && block.isReplaceableOreGen(world, x, y, z, Blocks.stone);
    }

    /** What a cave of a special kind turns into its own rock: the stone and the pockets of dirt and gravel in it. */
    static boolean isCaveRock(World world, int x, int y, int z) {
        Block block = get(world, x, y, z);
        return block == Blocks.dirt || block == Blocks.gravel || isBaseStone(world, x, y, z);
    }

    /** Walls of the hot caves. */
    static boolean isHotRock(World world, int x, int y, int z) {
        Block block = get(world, x, y, z);
        return block == CaveBlocks.scorchedStone || block == CaveBlocks.redDripstoneBlock
            || block != null && block == ModBlocks.magmaBlock
            || isBaseStone(world, x, y, z);
    }

    /** {@code moss_replaceable}. */
    static boolean isMossReplaceable(World world, int x, int y, int z) {
        Block block = get(world, x, y, z);
        return block == Blocks.dirt || block instanceof BlockGrass
            || block instanceof BlockMycelium
            || block == CaveBlocks.mossBlock
            || block == CaveBlocks.rootedDirt
            || block == CaveBlocks.caveVines
            || block != null && block == ModBlocks.mud
            || isBaseStone(world, x, y, z);
    }

    /** {@code lush_ground_replaceable}. */
    static boolean isLushGroundReplaceable(World world, int x, int y, int z) {
        Block block = get(world, x, y, z);
        return block == Blocks.clay || block == Blocks.gravel
            || block == Blocks.sand
            || isMossReplaceable(world, x, y, z);
    }

    /** {@code azalea_root_replaceable}. */
    static boolean isAzaleaRootReplaceable(World world, int x, int y, int z) {
        Block block = get(world, x, y, z);
        return block == Blocks.hardened_clay || block == Blocks.stained_hardened_clay
            || block == Blocks.snow
            || isLushGroundReplaceable(world, x, y, z);
    }

    static int between(java.util.Random random, int min, int max) {
        return min + random.nextInt(max - min + 1);
    }

    static float between(java.util.Random random, float min, float max) {
        return min + random.nextFloat() * (max - min);
    }
}
