package com.marrybye.oceansandcaves.common.block.cave;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.item.ItemSlab;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.registry.GameRegistry;

/** Stairs, slabs and walls of the cave stones together with their recipes. */
public final class CaveShapes {

    private static final List<ItemStack[]> SHAPES = new ArrayList<>();

    private CaveShapes() {}

    /** Name of a full block without {@code tile.}. */
    private static String name(Block block) {
        return block.getUnlocalizedName()
            .substring(5);
    }

    /** {@code sulfur_bricks} and {@code slab} give {@code sulfur_brick_slab}. */
    static String shapeName(Block base, String shape) {
        String name = name(base);
        return (name.endsWith("bricks") ? name.substring(0, name.length() - 1) : name) + "_" + shape;
    }

    static void copyStrength(Block shape, Block base) {
        shape.setHardness(base.getBlockHardness(null, 0, 0, 0));
        // The getter divides the stored value by five, the setter multiplies its argument by three.
        shape.setResistance(base.getExplosionResistance(null) * 5.0F / 3.0F);
        shape.setStepSound(base.stepSound);
        shape.setHarvestLevel(base.getHarvestTool(0), base.getHarvestLevel(0));
    }

    /** Registers the shapes of blocks that share a sound. */
    static void register(String family, Block... bases) {
        BlockCaveSlab slab = new BlockCaveSlab(bases, null);
        BlockCaveSlab doubleSlab = new BlockCaveSlab(bases, slab);
        slab.setBlockName(family + "_slab");
        doubleSlab.setBlockName(family + "_slab");
        GameRegistry.registerBlock(slab, null, family + "_slab");
        GameRegistry.registerBlock(doubleSlab, null, family + "_double_slab");
        GameRegistry.registerItem(new ItemSlab(slab, slab, doubleSlab, false), family + "_slab");
        Block wall = new BlockCaveWall(bases).setBlockName(family + "_wall");
        GameRegistry.registerBlock(wall, BlockCaveWall.ItemWall.class, family + "_wall");
        for (int meta = 0; meta < bases.length; meta++) {
            String name = shapeName(bases[meta], "stairs");
            Block stairs = GameRegistry.registerBlock(new BlockCaveStairs(bases[meta]).setBlockName(name), name);
            SHAPES.add(
                new ItemStack[] { new ItemStack(bases[meta]), new ItemStack(stairs, 4), new ItemStack(slab, 6, meta),
                    new ItemStack(wall, 6, meta) });
        }
    }

    static ItemStack slabOf(Block base) {
        for (ItemStack[] shape : SHAPES) {
            if (shape[0].getItem() == net.minecraft.item.Item.getItemFromBlock(base)) {
                return new ItemStack(shape[2].getItem(), 1, shape[2].getItemDamage());
            }
        }
        throw new IllegalArgumentException(name(base));
    }

    static void addRecipes() {
        for (ItemStack[] shape : SHAPES) {
            GameRegistry.addRecipe(shape[1].copy(), "#  ", "## ", "###", '#', shape[0]);
            GameRegistry.addRecipe(shape[2].copy(), "###", '#', shape[0]);
            GameRegistry.addRecipe(shape[3].copy(), "###", "###", '#', shape[0]);
        }
    }
}
