package com.marrybye.oceansandcaves.common.block.cave;

import net.minecraft.block.Block;
import net.minecraft.block.BlockMycelium;
import net.minecraft.init.Blocks;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.EnumPlantType;
import net.minecraftforge.common.IPlantable;

import com.marrybye.oceansandcaves.common.block.ModBlocks;

/** Ground rules of the cave plants, 26.4 block tags {@code supports_*}. */
final class CavePlants {

    private CavePlants() {}

    static boolean growsOnSoil(IPlantable plant, IBlockAccess world, int x, int y, int z) {
        EnumPlantType type = plant.getPlantType(world, x, y, z);
        return type == EnumPlantType.Plains || type == EnumPlantType.Cave;
    }

    /** {@code supports_small_dripleaf}. */
    static boolean supportsSmallDripleaf(Block ground) {
        return ground == Blocks.clay || ground == CaveBlocks.mossBlock;
    }

    /** {@code supports_vegetation}, plus the grass and dirt of other mods. */
    static boolean supportsVegetation(World world, int x, int y, int z) {
        Block ground = world.getBlock(x, y, z);
        return ground == Blocks.dirt || ground == Blocks.grass
            || ground == Blocks.farmland
            || ground instanceof BlockMycelium
            || ground == ModBlocks.mud
            || ground == ModBlocks.muddyMangroveRoots
            || ground == CaveBlocks.rootedDirt
            || ground == CaveBlocks.mossBlock
            || ground
                .canSustainPlant(world, x, y, z, net.minecraftforge.common.util.ForgeDirection.UP, Blocks.tallgrass);
    }

    static boolean supportsAzalea(World world, int x, int y, int z) {
        return world.getBlock(x, y, z) == Blocks.clay || supportsVegetation(world, x, y, z);
    }

    static boolean supportsBigDripleaf(World world, int x, int y, int z) {
        return supportsSmallDripleaf(world.getBlock(x, y, z)) || supportsVegetation(world, x, y, z);
    }
}
