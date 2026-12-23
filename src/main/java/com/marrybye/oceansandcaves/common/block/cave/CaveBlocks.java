package com.marrybye.oceansandcaves.common.block.cave;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.ItemBlock;

import com.marrybye.oceansandcaves.common.AquaCreativeTab;
import com.marrybye.oceansandcaves.integration.EtFuturumItems;

import cpw.mods.fml.common.registry.GameRegistry;

/** Blocks of the cave update: dripstone, lush, ice and hot caves. */
public final class CaveBlocks {

    public static Block dripstoneBlock;
    public static Block pointedDripstone;
    public static Block calcite;
    public static Block scorchedStone;
    public static Block mossBlock;
    public static Block mossCarpet;
    public static Block rootedDirt;
    public static Block hangingRoots;
    public static Block azalea;
    public static Block azaleaLeaves;
    public static Block sporeBlossom;
    public static Block caveVines;
    public static Block bigDripleaf;
    public static Block bigDripleafStem;
    public static Block smallDripleaf;
    public static Block icicle;
    public static Block iceCrystal;
    public static Block brittleIce;
    public static Block frostedIce;
    public static Block redDripstoneBlock;
    public static Block pointedRedDripstone;
    public static Block emberCrystal;
    public static Block brittleCrust;
    public static Block sulfur;
    public static Block polishedSulfur;
    public static Block sulfurBricks;
    public static Block chiseledSulfur;
    public static Block potentSulfur;
    public static Block sulfurSpike;
    public static Block sulfurCrystal;
    public static Block cinnabar;
    public static Block polishedCinnabar;
    public static Block cinnabarBricks;
    public static Block chiseledCinnabar;
    public static Block tuff;
    public static Block packedIceBricks;
    public static Block chiseledPackedIce;
    public static Block snowBricks;
    public static Block scorchedStoneBricks;
    public static Block chiseledScorchedStone;

    private CaveBlocks() {}

    public static void init() {
        dripstoneBlock = register(
            new BlockCaveStone("dripstone_block", CaveSound.DRIPSTONE_BLOCK, 1.5F, 1.0F),
            "dripstone_block",
            ItemBlock.class);
        pointedDripstone = register(new BlockPointedDripstone(false), "pointed_dripstone", ItemBlockSpeleothem.class);
        calcite = EtFuturumItems.block("calcite");
        if (calcite == null) {
            calcite = register(
                new BlockCaveStone("calcite", CaveSound.CALCITE, 0.75F, 0.75F),
                "calcite",
                ItemBlock.class);
        }
        // Strength and recoloured texture of the 26.4 smooth basalt.
        scorchedStone = register(
            new BlockCaveStone("scorched_stone", Block.soundTypeStone, 1.25F, 4.2F),
            "scorched_stone",
            ItemBlock.class);
        mossBlock = register(new BlockMoss(), "moss_block", ItemBlock.class);
        mossCarpet = register(new BlockMossCarpet(), "moss_carpet", ItemBlock.class);
        rootedDirt = register(new BlockRootedDirt(), "rooted_dirt", ItemBlock.class);
        hangingRoots = register(new BlockHangingRoots(), "hanging_roots", ItemBlock.class);
        azalea = register(new BlockAzalea(), "azalea", ItemBlockVariants.class);
        azaleaLeaves = register(new BlockAzaleaLeaves(), "azalea_leaves", ItemBlockVariants.class);
        sporeBlossom = register(new BlockSporeBlossom(), "spore_blossom", ItemBlock.class);
        bigDripleaf = register(new BlockBigDripleaf(), "big_dripleaf", ItemBlock.class);
        smallDripleaf = register(new BlockSmallDripleaf(), "small_dripleaf", ItemBlock.class);
        icicle = register(new BlockIcicle(), "icicle", ItemBlockSpeleothem.class);
        iceCrystal = register(new BlockIceCrystal("ice_crystal", 4), "ice_crystal", ItemBlock.class);
        brittleIce = register(new BlockBrittleIce(true), "brittle_ice", ItemBlock.class);
        frostedIce = new BlockFrostedIce();
        GameRegistry.registerBlock(frostedIce, null, "frosted_ice");
        redDripstoneBlock = register(
            new BlockCaveStone("red_dripstone_block", CaveSound.DRIPSTONE_BLOCK, 1.5F, 1.0F),
            "red_dripstone_block",
            ItemBlock.class);
        pointedRedDripstone = register(
            new BlockPointedDripstone(true),
            "pointed_red_dripstone",
            ItemBlockSpeleothem.class);
        emberCrystal = register(new BlockIceCrystal("ember_crystal", 9), "ember_crystal", ItemBlock.class);
        brittleCrust = register(new BlockBrittleIce(false), "brittle_crust", ItemBlock.class);
        bigDripleafStem = new BlockDripleafStem().setBlockName("big_dripleaf");
        GameRegistry.registerBlock(bigDripleafStem, null, "big_dripleaf_stem");
        caveVines = new BlockCaveVines().setBlockName("cave_vines");
        GameRegistry.registerBlock(caveVines, null, "cave_vines");
        initSulfur();
        initBricks();
    }

    private static void initSulfur() {
        sulfur = stone("sulfur", CaveSound.SULFUR);
        polishedSulfur = stone("polished_sulfur", CaveSound.SULFUR);
        sulfurBricks = stone("sulfur_bricks", CaveSound.SULFUR);
        chiseledSulfur = stone("chiseled_sulfur", CaveSound.SULFUR);
        potentSulfur = register(new BlockPotentSulfur(), "potent_sulfur", ItemBlock.class);
        sulfurSpike = register(new BlockSulfurSpike(), "sulfur_spike", ItemBlockSpeleothem.class);
        sulfurCrystal = register(new BlockIceCrystal("sulfur_crystal", 6), "sulfur_crystal", ItemBlock.class);
        cinnabar = stone("cinnabar", CaveSound.CINNABAR);
        polishedCinnabar = stone("polished_cinnabar", CaveSound.CINNABAR);
        cinnabarBricks = stone("cinnabar_bricks", CaveSound.CINNABAR);
        chiseledCinnabar = stone("chiseled_cinnabar", CaveSound.CINNABAR);
        tuff = EtFuturumItems.block("tuff");
        if (tuff == null) tuff = stone("tuff", CaveSound.TUFF);
        CaveShapes.register("sulfur", sulfur, polishedSulfur, sulfurBricks);
        CaveShapes.register("cinnabar", cinnabar, polishedCinnabar, cinnabarBricks);
    }

    /** Building blocks of the ice caves from 26.4 and their counterparts for the hot caves. */
    private static void initBricks() {
        packedIceBricks = register(
            new BlockCaveStone("packed_ice_bricks", CaveSound.PACKED_ICE, 0.5F, 0.5F),
            "packed_ice_bricks",
            ItemBlock.class);
        chiseledPackedIce = register(
            new BlockCaveStone("chiseled_packed_ice", CaveSound.PACKED_ICE, 0.5F, 0.5F),
            "chiseled_packed_ice",
            ItemBlock.class);
        snowBricks = register(
            new BlockCaveStone(Material.craftedSnow, "shovel", "snow_bricks", Block.soundTypeSnow, 0.6F, 0.6F),
            "snow_bricks",
            ItemBlock.class);
        scorchedStoneBricks = register(
            new BlockCaveStone("scorched_stone_bricks", Block.soundTypeStone, 1.25F, 4.2F),
            "scorched_stone_bricks",
            ItemBlock.class);
        chiseledScorchedStone = register(
            new BlockCaveStone("chiseled_scorched_stone", Block.soundTypeStone, 1.25F, 4.2F),
            "chiseled_scorched_stone",
            ItemBlock.class);
        CaveShapes.register("packed_ice_brick", packedIceBricks);
        CaveShapes.register("snow_brick", snowBricks);
        CaveShapes.register("scorched_stone", scorchedStone, scorchedStoneBricks);
    }

    private static Block stone(String name, Block.SoundType sound) {
        return register(new BlockCaveStone(name, sound, 1.5F, 6.0F), name, ItemBlock.class);
    }

    private static Block register(Block block, String name, Class<? extends ItemBlock> item) {
        block.setBlockName(name)
            .setCreativeTab(AquaCreativeTab.INSTANCE);
        return GameRegistry.registerBlock(block, item, name);
    }
}
