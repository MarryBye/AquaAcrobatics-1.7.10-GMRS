package com.marrybye.oceansandcaves.common;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.marrybye.oceansandcaves.common.block.BlockBlueIce;
import com.marrybye.oceansandcaves.common.block.BlockMagma;
import com.marrybye.oceansandcaves.common.block.BlockMud;
import com.marrybye.oceansandcaves.common.block.BlockPrismarine;
import com.marrybye.oceansandcaves.common.block.BlockSponge;
import com.marrybye.oceansandcaves.common.block.ModBlocks;
import com.marrybye.oceansandcaves.common.item.ModItems;

import cpw.mods.fml.common.registry.GameRegistry;

public final class AquaRecipes {

    private AquaRecipes() {}

    public static void init() {
        // Et Futurum Requiem brings the recipes of the blocks it replaces.
        if (ModBlocks.prismarine instanceof BlockPrismarine) {
            GameRegistry.addRecipe(
                new ItemStack(ModBlocks.prismarine, 1, BlockPrismarine.NORMAL),
                "##",
                "##",
                '#',
                ModItems.prismarineShard);
            GameRegistry.addRecipe(
                new ItemStack(ModBlocks.prismarine, 1, BlockPrismarine.BRICKS),
                "###",
                "###",
                "###",
                '#',
                ModItems.prismarineShard);
            GameRegistry.addRecipe(
                new ShapedOreRecipe(
                    new ItemStack(ModBlocks.prismarine, 1, BlockPrismarine.DARK),
                    "SSS",
                    "SIS",
                    "SSS",
                    'S',
                    ModItems.prismarineShard,
                    'I',
                    "dyeBlack"));
            GameRegistry.addRecipe(
                new ItemStack(ModBlocks.seaLantern),
                "SCS",
                "CCC",
                "SCS",
                'S',
                ModItems.prismarineShard,
                'C',
                ModItems.prismarineCrystals);
            for (int variant = 0; variant < 3; variant++) {
                ItemStack prismarineBlock = new ItemStack(ModBlocks.prismarine, 1, variant);
                Block prismarineStairs = variant == BlockPrismarine.NORMAL ? ModBlocks.prismarineStairs
                    : variant == BlockPrismarine.BRICKS ? ModBlocks.prismarineBrickStairs
                        : ModBlocks.darkPrismarineStairs;
                GameRegistry.addRecipe(new ItemStack(prismarineStairs, 4), "P  ", "PP ", "PPP", 'P', prismarineBlock);
                GameRegistry
                    .addRecipe(new ItemStack(ModBlocks.prismarineSlab, 6, variant), "PPP", 'P', prismarineBlock);
            }
        }

        if (ModBlocks.blueIce instanceof BlockBlueIce) {
            GameRegistry.addRecipe(new ItemStack(ModBlocks.blueIce), "###", "###", "###", '#', Blocks.packed_ice);
        }
        // 1.7.10 has no way to craft packed ice, which would leave blue ice without a source.
        GameRegistry.addRecipe(new ItemStack(Blocks.packed_ice), "###", "###", "###", '#', Blocks.ice);
        if (ModBlocks.sponge instanceof BlockSponge) {
            // Recipes of other mods ask for the vanilla sponge, so both can be turned into each other.
            ItemStack drySponge = new ItemStack(ModBlocks.sponge, 1, BlockSponge.DRY);
            GameRegistry.addShapelessRecipe(new ItemStack(Blocks.sponge), drySponge);
            GameRegistry.addShapelessRecipe(drySponge, Blocks.sponge);
            FurnaceRecipes.smelting()
                .func_151394_a(
                    new ItemStack(ModBlocks.sponge, 1, BlockSponge.WET),
                    new ItemStack(ModBlocks.sponge, 1, BlockSponge.DRY),
                    0.15F);
        }

        GameRegistry.addRecipe(new ItemStack(ModBlocks.driedKelpBlock), "###", "###", "###", '#', ModItems.driedKelp);
        GameRegistry.addShapelessRecipe(new ItemStack(ModItems.driedKelp, 9), ModBlocks.driedKelpBlock);
        if (ModBlocks.magmaBlock instanceof BlockMagma) {
            GameRegistry.addRecipe(new ItemStack(ModBlocks.magmaBlock), "##", "##", '#', Items.magma_cream);
        }
        GameRegistry.addRecipe(
            new ItemStack(ModBlocks.conduit),
            "###",
            "#X#",
            "###",
            '#',
            ModItems.nautilusShell,
            'X',
            ModItems.heartOfTheSea);

        GameRegistry.addRecipe(new ItemStack(ModItems.turtleHelmet), "XXX", "X X", 'X', ModItems.turtleScute);

        FurnaceRecipes.smelting()
            .func_151396_a(ModItems.kelp, new ItemStack(ModItems.driedKelp), 0.1F);
        FurnaceRecipes.smelting()
            .func_151394_a(new ItemStack(ModItems.seaPickle, 1, 0), new ItemStack(Items.dye, 1, 10), 0.1F);

        // Mangrove swamp content (Step 14), recipes from Minecraft 26.4.
        GameRegistry
            .addShapelessRecipe(new ItemStack(ModBlocks.muddyMangroveRoots), ModBlocks.mud, ModBlocks.mangroveRoots);
        FurnaceRecipes.smelting()
            .func_151393_a(ModBlocks.mangroveLog, new ItemStack(Items.coal, 1, 1), 0.15F);
        FurnaceRecipes.smelting()
            .func_151393_a(ModBlocks.strippedMangroveLog, new ItemStack(Items.coal, 1, 1), 0.15F);
        if (ModBlocks.mud instanceof BlockMud) {
            GameRegistry.addShapelessRecipe(new ItemStack(ModBlocks.packedMud), ModBlocks.mud, Items.wheat);
            GameRegistry.addRecipe(new ItemStack(ModBlocks.mudBricks, 4), "##", "##", '#', ModBlocks.packedMud);
            GameRegistry
                .addRecipe(new ItemStack(ModBlocks.mudBrickStairs, 4), "B  ", "BB ", "BBB", 'B', ModBlocks.mudBricks);
            GameRegistry.addRecipe(new ItemStack(ModBlocks.mudBrickSlab, 6, 0), "BBB", 'B', ModBlocks.mudBricks);
            GameRegistry.addRecipe(new ItemStack(ModBlocks.mudBrickWall, 6), "BBB", "BBB", 'B', ModBlocks.mudBricks);
        }

        GameRegistry.addShapelessRecipe(new ItemStack(ModBlocks.mangrovePlanks, 4), ModBlocks.mangroveLog);
        GameRegistry.addShapelessRecipe(new ItemStack(ModBlocks.mangrovePlanks, 4), ModBlocks.strippedMangroveLog);
        GameRegistry
            .addRecipe(new ItemStack(ModBlocks.mangroveStairs, 4), "P  ", "PP ", "PPP", 'P', ModBlocks.mangrovePlanks);
        GameRegistry.addRecipe(new ItemStack(ModBlocks.mangroveSlab, 6, 0), "PPP", 'P', ModBlocks.mangrovePlanks);
        GameRegistry.addRecipe(
            new ItemStack(ModBlocks.mangroveFence, 3),
            "P#P",
            "P#P",
            'P',
            ModBlocks.mangrovePlanks,
            '#',
            Items.stick);
        GameRegistry.addRecipe(
            new ItemStack(ModBlocks.mangroveFenceGate),
            "#P#",
            "#P#",
            'P',
            ModBlocks.mangrovePlanks,
            '#',
            Items.stick);
        GameRegistry
            .addRecipe(new ItemStack(ModItems.mangroveDoor, 3), "PP", "PP", "PP", 'P', ModBlocks.mangrovePlanks);
        GameRegistry
            .addRecipe(new ItemStack(ModBlocks.mangroveTrapdoor, 2), "PPP", "PPP", 'P', ModBlocks.mangrovePlanks);

        OreDictionary.registerOre("logWood", new ItemStack(ModBlocks.mangroveLog));
        OreDictionary.registerOre("logWood", new ItemStack(ModBlocks.strippedMangroveLog));
        OreDictionary.registerOre("plankWood", new ItemStack(ModBlocks.mangrovePlanks));
        OreDictionary.registerOre("treeLeaves", new ItemStack(ModBlocks.mangroveLeaves));
        OreDictionary.registerOre("treeSapling", new ItemStack(ModBlocks.mangrovePropagule, 1, 0));
    }
}
