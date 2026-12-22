package com.marrybye.oceansandcaves.common.block.cave;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.WeightedRandomChestContent;
import net.minecraftforge.common.ChestGenHooks;
import net.minecraftforge.event.entity.player.UseHoeEvent;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import com.marrybye.oceansandcaves.common.item.ModItems;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.GameRegistry;

/** Recipes, loot, fire values and tool use of the cave blocks, all from the 26.4 data. */
public class CaveInteractions {

    public static void init() {
        GameRegistry.addRecipe(new ItemStack(CaveBlocks.dripstoneBlock), "##", "##", '#', CaveBlocks.pointedDripstone);
        GameRegistry
            .addRecipe(new ItemStack(CaveBlocks.redDripstoneBlock), "##", "##", '#', CaveBlocks.pointedRedDripstone);
        GameRegistry.addRecipe(new ItemStack(CaveBlocks.mossCarpet, 3), "##", '#', CaveBlocks.mossBlock);
        GameRegistry.addRecipe(
            new ShapelessOreRecipe(new ItemStack(Blocks.mossy_cobblestone), "cobblestone", CaveBlocks.mossBlock));
        GameRegistry.addShapelessRecipe(
            new ItemStack(Blocks.stonebrick, 1, 1),
            new ItemStack(Blocks.stonebrick, 1, 0),
            CaveBlocks.mossBlock);
        addStoneRecipes();
        OreDictionary
            .registerOre("treeLeaves", new ItemStack(CaveBlocks.azaleaLeaves, 1, OreDictionary.WILDCARD_VALUE));

        ChestGenHooks.addItem(
            ChestGenHooks.MINESHAFT_CORRIDOR,
            new WeightedRandomChestContent(new ItemStack(ModItems.glowBerries), 3, 6, 15));

        burns(CaveBlocks.azalea, 30, 60);
        burns(CaveBlocks.azaleaLeaves, 30, 60);
        burns(CaveBlocks.hangingRoots, 30, 60);
        burns(CaveBlocks.caveVines, 15, 60);
        burns(CaveBlocks.sporeBlossom, 60, 100);
        burns(CaveBlocks.bigDripleaf, 60, 100);
        burns(CaveBlocks.bigDripleafStem, 60, 100);
        burns(CaveBlocks.smallDripleaf, 60, 100);
    }

    private static void addStoneRecipes() {
        CaveShapes.addRecipes();
        square(CaveBlocks.sulfur, 1, CaveBlocks.sulfurSpike);
        square(CaveBlocks.polishedSulfur, 4, CaveBlocks.sulfur);
        square(CaveBlocks.sulfurBricks, 4, CaveBlocks.polishedSulfur);
        chiseled(CaveBlocks.chiseledSulfur, CaveBlocks.sulfur);
        GameRegistry.addRecipe(new ItemStack(CaveBlocks.potentSulfur), "###", "###", "###", '#', CaveBlocks.sulfur);
        square(CaveBlocks.polishedCinnabar, 4, CaveBlocks.cinnabar);
        square(CaveBlocks.cinnabarBricks, 4, CaveBlocks.polishedCinnabar);
        chiseled(CaveBlocks.chiseledCinnabar, CaveBlocks.cinnabar);
        square(CaveBlocks.packedIceBricks, 4, Blocks.packed_ice);
        chiseled(CaveBlocks.chiseledPackedIce, CaveBlocks.packedIceBricks);
        square(CaveBlocks.snowBricks, 4, Blocks.snow);
        square(CaveBlocks.scorchedStoneBricks, 4, CaveBlocks.scorchedStone);
        chiseled(CaveBlocks.chiseledScorchedStone, CaveBlocks.scorchedStoneBricks);
    }

    private static void square(Block result, int count, Block ingredient) {
        GameRegistry.addRecipe(new ItemStack(result, count), "##", "##", '#', ingredient);
    }

    private static void chiseled(Block result, Block base) {
        GameRegistry.addRecipe(new ItemStack(result), "#", "#", '#', CaveShapes.slabOf(base));
    }

    private static void burns(Block block, int spread, int burn) {
        Blocks.fire.setFireInfo(block, spread, burn);
    }

    /** A hoe takes the roots out of rooted dirt. */
    @SubscribeEvent
    public void onHoe(UseHoeEvent event) {
        if (event.world.getBlock(event.x, event.y, event.z) != CaveBlocks.rootedDirt) return;
        event.setResult(Event.Result.ALLOW);
        Block.SoundType sound = Blocks.gravel.stepSound;
        event.world.playSoundEffect(
            event.x + 0.5D,
            event.y + 0.5D,
            event.z + 0.5D,
            sound.getStepResourcePath(),
            (sound.getVolume() + 1.0F) / 2.0F,
            sound.getPitch() * 0.8F);
        if (event.world.isRemote) return;
        event.world.setBlock(event.x, event.y, event.z, Blocks.dirt);
        event.world.spawnEntityInWorld(
            new EntityItem(
                event.world,
                event.x + 0.5D,
                event.y + 1.1D,
                event.z + 0.5D,
                new ItemStack(CaveBlocks.hangingRoots)));
    }
}
