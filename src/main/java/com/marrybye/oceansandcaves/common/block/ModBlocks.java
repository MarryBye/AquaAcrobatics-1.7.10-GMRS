package com.marrybye.oceansandcaves.common.block;

import net.minecraft.block.Block;
import net.minecraftforge.common.util.ForgeDirection;

import com.marrybye.oceansandcaves.common.AquaCreativeTab;
import com.marrybye.oceansandcaves.common.item.ItemBlockCoral;
import com.marrybye.oceansandcaves.common.item.ItemBlockCoralFan;
import com.marrybye.oceansandcaves.common.item.ItemBlockMetadata;
import com.marrybye.oceansandcaves.common.item.ItemFrogspawn;
import com.marrybye.oceansandcaves.common.item.ItemTurtleEgg;
import com.marrybye.oceansandcaves.integration.EtFuturumItems;

import cpw.mods.fml.common.registry.GameRegistry;

public final class ModBlocks {

    public static Block coralBlock;
    public static Block coralPlant;
    public static Block coralFan;
    public static Block coralWallFanNorth;
    public static Block coralWallFanSouth;
    public static Block coralWallFanWest;
    public static Block coralWallFanEast;
    public static Block kelp;
    public static Block seagrass;
    public static Block seaPickle;
    public static Block turtleEgg;
    public static Block frogspawn;
    public static Block prismarine;
    public static Block prismarineStairs;
    public static Block prismarineBrickStairs;
    public static Block darkPrismarineStairs;
    public static Block prismarineSlab;
    public static Block prismarineDoubleSlab;
    public static Block seaLantern;
    public static Block sponge;
    public static Block driedKelpBlock;
    public static Block magmaBlock;
    public static Block bubbleColumn;
    public static Block blueIce;
    public static Block conduit;
    public static Block mud;
    public static Block packedMud;
    public static Block mudBricks;
    public static Block mudBrickStairs;
    public static Block mudBrickSlab;
    public static Block mudBrickDoubleSlab;
    public static Block mudBrickWall;
    public static Block mangroveLog;
    public static Block strippedMangroveLog;
    public static Block mangrovePlanks;
    public static Block mangroveLeaves;
    public static Block mangroveRoots;
    public static Block muddyMangroveRoots;
    public static Block mangrovePropagule;
    public static Block mangroveStairs;
    public static Block mangroveSlab;
    public static Block mangroveDoubleSlab;
    public static Block mangroveFence;
    public static Block mangroveFenceGate;
    public static Block mangroveDoor;
    public static Block mangroveTrapdoor;

    private ModBlocks() {}

    public static Block coralWallFan(ForgeDirection facing) {
        switch (facing) {
            case NORTH:
                return coralWallFanNorth;
            case SOUTH:
                return coralWallFanSouth;
            case WEST:
                return coralWallFanWest;
            case EAST:
                return coralWallFanEast;
            default:
                return null;
        }
    }

    public static void init() {
        coralBlock = new BlockCoral().setBlockName("coral_block")
            .setCreativeTab(AquaCreativeTab.INSTANCE);
        GameRegistry.registerBlock(coralBlock, ItemBlockCoral.class, "coral_block");

        coralPlant = new BlockCoralPlant().setBlockName("coral_plant")
            .setCreativeTab(AquaCreativeTab.INSTANCE);
        GameRegistry.registerBlock(coralPlant, ItemBlockCoral.class, "coral_plant");

        coralFan = new BlockCoralFan().setBlockName("coral_fan")
            .setCreativeTab(AquaCreativeTab.INSTANCE);
        GameRegistry.registerBlock(coralFan, ItemBlockCoralFan.class, "coral_fan");

        coralWallFanNorth = new BlockCoralWallFan(ForgeDirection.NORTH).setBlockName("coral_fan");
        GameRegistry.registerBlock(coralWallFanNorth, null, "coral_wall_fan_north");
        coralWallFanSouth = new BlockCoralWallFan(ForgeDirection.SOUTH).setBlockName("coral_fan");
        GameRegistry.registerBlock(coralWallFanSouth, null, "coral_wall_fan_south");
        coralWallFanWest = new BlockCoralWallFan(ForgeDirection.WEST).setBlockName("coral_fan");
        GameRegistry.registerBlock(coralWallFanWest, null, "coral_wall_fan_west");
        coralWallFanEast = new BlockCoralWallFan(ForgeDirection.EAST).setBlockName("coral_fan");
        GameRegistry.registerBlock(coralWallFanEast, null, "coral_wall_fan_east");

        kelp = new BlockKelp().setBlockName("kelp");
        GameRegistry.registerBlock(kelp, com.marrybye.oceansandcaves.common.item.ItemKelp.class, "kelp");
        kelp.setCreativeTab(AquaCreativeTab.INSTANCE);

        seagrass = new BlockSeagrass().setBlockName("seagrass")
            .setCreativeTab(AquaCreativeTab.INSTANCE);
        GameRegistry.registerBlock(seagrass, ItemBlockMetadata.class, "seagrass");

        seaPickle = new BlockSeaPickle().setBlockName("sea_pickle")
            .setCreativeTab(AquaCreativeTab.INSTANCE);
        GameRegistry.registerBlock(seaPickle, ItemBlockMetadata.class, "sea_pickle");

        turtleEgg = new BlockTurtleEgg().setBlockName("turtle_egg")
            .setCreativeTab(AquaCreativeTab.INSTANCE);
        GameRegistry.registerBlock(turtleEgg, ItemTurtleEgg.class, "turtle_egg");
        frogspawn = new BlockFrogspawn().setBlockName("frogspawn")
            .setCreativeTab(AquaCreativeTab.INSTANCE);
        GameRegistry.registerBlock(frogspawn, ItemFrogspawn.class, "frogspawn");

        prismarine = EtFuturumItems.block("prismarine_block");
        if (prismarine != null) {
            prismarineStairs = EtFuturumItems.block("prismarine_stairs");
            prismarineBrickStairs = EtFuturumItems.block("prismarine_stairs_brick");
            darkPrismarineStairs = EtFuturumItems.block("prismarine_stairs_dark");
            prismarineSlab = EtFuturumItems.block("prismarine_slab");
            prismarineDoubleSlab = EtFuturumItems.block("double_prismarine_slab");
        } else {
            prismarine = new BlockPrismarine().setBlockName("prismarine")
                .setCreativeTab(AquaCreativeTab.INSTANCE);
            GameRegistry.registerBlock(prismarine, ItemBlockMetadata.class, "prismarine");

            prismarineStairs = new BlockPrismarineStairs(prismarine, BlockPrismarine.NORMAL, "prismarine_stairs");
            GameRegistry.registerBlock(prismarineStairs, "prismarine_stairs");
            prismarineBrickStairs = new BlockPrismarineStairs(
                prismarine,
                BlockPrismarine.BRICKS,
                "prismarine_bricks_stairs");
            GameRegistry.registerBlock(prismarineBrickStairs, "prismarine_bricks_stairs");
            darkPrismarineStairs = new BlockPrismarineStairs(
                prismarine,
                BlockPrismarine.DARK,
                "dark_prismarine_stairs");
            GameRegistry.registerBlock(darkPrismarineStairs, "dark_prismarine_stairs");

            prismarineSlab = new BlockPrismarineSlab(false).setBlockName("prismarine_slab");
            GameRegistry.registerBlock(prismarineSlab, null, "prismarine_slab");
            prismarineDoubleSlab = new BlockPrismarineSlab(true).setBlockName("prismarine_slab");
            GameRegistry.registerBlock(prismarineDoubleSlab, null, "prismarine_double_slab");
            GameRegistry.registerItem(
                new net.minecraft.item.ItemSlab(
                    prismarineSlab,
                    (net.minecraft.block.BlockSlab) prismarineSlab,
                    (net.minecraft.block.BlockSlab) prismarineDoubleSlab,
                    false),
                "prismarine_slab");
        }

        blueIce = EtFuturumItems.block("blue_ice");
        if (blueIce == null) {
            blueIce = new BlockBlueIce().setBlockName("blue_ice")
                .setCreativeTab(AquaCreativeTab.INSTANCE);
            GameRegistry.registerBlock(blueIce, "blue_ice");
        }

        seaLantern = EtFuturumItems.block("sea_lantern");
        if (seaLantern == null) {
            seaLantern = new BlockSeaLantern().setBlockName("sea_lantern")
                .setCreativeTab(AquaCreativeTab.INSTANCE);
            GameRegistry.registerBlock(seaLantern, "sea_lantern");
        }

        sponge = EtFuturumItems.block("sponge");
        if (sponge == null) {
            sponge = new BlockSponge().setBlockName("sponge")
                .setCreativeTab(AquaCreativeTab.INSTANCE);
            GameRegistry.registerBlock(sponge, com.marrybye.oceansandcaves.common.item.ItemBlockSponge.class, "sponge");
            // One sponge is enough in the creative menu; the vanilla one stays craftable for recipes that ask for it.
            net.minecraft.init.Blocks.sponge.setCreativeTab(null);
        }

        driedKelpBlock = new BlockDriedKelp().setBlockName("dried_kelp_block")
            .setCreativeTab(AquaCreativeTab.INSTANCE);
        GameRegistry.registerBlock(driedKelpBlock, "dried_kelp_block");

        if (com.marrybye.oceansandcaves.config.ConfigHandler.OceanConfig.enableMagmaBlock) {
            magmaBlock = EtFuturumItems.block("magma");
            if (magmaBlock == null) {
                magmaBlock = new BlockMagma().setBlockName("magma_block")
                    .setCreativeTab(AquaCreativeTab.INSTANCE);
                GameRegistry.registerBlock(magmaBlock, "magma_block");
            }
        }

        bubbleColumn = new BlockBubbleColumn().setBlockName("bubble_column");
        GameRegistry.registerBlock(bubbleColumn, "bubble_column");

        conduit = new BlockConduit().setBlockName("conduit")
            .setCreativeTab(AquaCreativeTab.INSTANCE);
        GameRegistry.registerBlock(conduit, "conduit");

        // Mangrove swamp content (Step 14).
        mud = EtFuturumItems.block("mud");
        if (mud != null) {
            // Its mud bricks are packed mud with metadata 1, so there is no block of their own.
            packedMud = EtFuturumItems.block("packed_mud");
            mudBrickStairs = EtFuturumItems.block("mud_brick_stairs");
            mudBrickSlab = EtFuturumItems.block("mud_brick_slab");
            mudBrickDoubleSlab = EtFuturumItems.block("double_mud_brick_slab");
            mudBrickWall = EtFuturumItems.block("mud_brick_wall");
        } else {
            mud = new BlockMud().setBlockName("mud")
                .setCreativeTab(AquaCreativeTab.INSTANCE);
            GameRegistry.registerBlock(mud, "mud");

            packedMud = new BlockPackedMud().setBlockName("packed_mud")
                .setCreativeTab(AquaCreativeTab.INSTANCE);
            GameRegistry.registerBlock(packedMud, "packed_mud");

            mudBricks = new BlockMudBricks().setBlockName("mud_bricks")
                .setCreativeTab(AquaCreativeTab.INSTANCE);
            GameRegistry.registerBlock(mudBricks, "mud_bricks");

            mudBrickStairs = new BlockMudBrickStairs();
            GameRegistry.registerBlock(mudBrickStairs, "mud_brick_stairs");

            mudBrickSlab = new BlockMudBrickSlab(false).setBlockName("mud_brick_slab");
            mudBrickDoubleSlab = new BlockMudBrickSlab(true).setBlockName("mud_brick_slab");
            GameRegistry.registerBlock(mudBrickSlab, null, "mud_brick_slab");
            GameRegistry.registerBlock(mudBrickDoubleSlab, null, "mud_brick_double_slab");
            GameRegistry.registerItem(
                new net.minecraft.item.ItemSlab(
                    mudBrickSlab,
                    (net.minecraft.block.BlockSlab) mudBrickSlab,
                    (net.minecraft.block.BlockSlab) mudBrickDoubleSlab,
                    false),
                "mud_brick_slab");

            mudBrickWall = new BlockMudBrickWall().setBlockName("mud_brick_wall");
            GameRegistry.registerBlock(mudBrickWall, "mud_brick_wall");
        }

        mangroveLog = new BlockMangroveLog(
            "mangrove_log",
            "oceansandcaves:mangrove_log",
            "oceansandcaves:mangrove_log_top",
            2.0F,
            2.0F).setCreativeTab(AquaCreativeTab.INSTANCE);
        GameRegistry.registerBlock(mangroveLog, "mangrove_log");

        strippedMangroveLog = new BlockMangroveLog(
            "stripped_mangrove_log",
            "oceansandcaves:stripped_mangrove_log",
            "oceansandcaves:stripped_mangrove_log_top",
            2.0F,
            2.0F).setCreativeTab(AquaCreativeTab.INSTANCE);
        GameRegistry.registerBlock(strippedMangroveLog, "stripped_mangrove_log");

        mangrovePlanks = new BlockMangrovePlanks().setBlockName("mangrove_planks")
            .setCreativeTab(AquaCreativeTab.INSTANCE);
        GameRegistry.registerBlock(mangrovePlanks, "mangrove_planks");

        mangroveLeaves = new BlockMangroveLeaves().setBlockName("mangrove_leaves")
            .setCreativeTab(AquaCreativeTab.INSTANCE);
        GameRegistry.registerBlock(mangroveLeaves, "mangrove_leaves");

        mangroveRoots = new BlockMangroveRoots().setBlockName("mangrove_roots")
            .setCreativeTab(AquaCreativeTab.INSTANCE);
        GameRegistry.registerBlock(mangroveRoots, "mangrove_roots");

        muddyMangroveRoots = new BlockMuddyMangroveRoots().setCreativeTab(AquaCreativeTab.INSTANCE);
        GameRegistry.registerBlock(muddyMangroveRoots, "muddy_mangrove_roots");

        mangrovePropagule = new BlockMangrovePropagule().setBlockName("mangrove_propagule")
            .setCreativeTab(AquaCreativeTab.INSTANCE);
        GameRegistry.registerBlock(mangrovePropagule, "mangrove_propagule");

        mangroveStairs = new BlockMangroveStairs();
        GameRegistry.registerBlock(mangroveStairs, "mangrove_stairs");

        mangroveSlab = new BlockMangroveSlab(false).setBlockName("mangrove_slab");
        mangroveDoubleSlab = new BlockMangroveSlab(true).setBlockName("mangrove_slab");
        GameRegistry.registerBlock(mangroveSlab, null, "mangrove_slab");
        GameRegistry.registerBlock(mangroveDoubleSlab, null, "mangrove_double_slab");
        GameRegistry.registerItem(
            new net.minecraft.item.ItemSlab(
                mangroveSlab,
                (net.minecraft.block.BlockSlab) mangroveSlab,
                (net.minecraft.block.BlockSlab) mangroveDoubleSlab,
                false),
            "mangrove_slab");

        mangroveFence = new net.minecraft.block.BlockFence(
            "oceansandcaves:mangrove_planks",
            net.minecraft.block.material.Material.wood).setHardness(2.0F)
                .setResistance(5.0F)
                .setStepSound(Block.soundTypeWood)
                .setBlockName("mangrove_fence")
                .setCreativeTab(AquaCreativeTab.INSTANCE);
        GameRegistry.registerBlock(mangroveFence, "mangrove_fence");

        mangroveFenceGate = new BlockMangroveFenceGate().setBlockName("mangrove_fence_gate");
        GameRegistry.registerBlock(mangroveFenceGate, "mangrove_fence_gate");

        mangroveDoor = new BlockMangroveDoor();
        GameRegistry.registerBlock(mangroveDoor, null, "mangrove_door");

        mangroveTrapdoor = new BlockMangroveTrapdoor().setBlockName("mangrove_trapdoor");
        GameRegistry.registerBlock(mangroveTrapdoor, "mangrove_trapdoor");
    }
}
