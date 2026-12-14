package com.marrybye.aquaacrobatics.common.block;

import net.minecraft.block.Block;
import net.minecraftforge.common.util.ForgeDirection;

import com.marrybye.aquaacrobatics.common.AquaCreativeTab;
import com.marrybye.aquaacrobatics.common.item.ItemBlockCoral;
import com.marrybye.aquaacrobatics.common.item.ItemBlockCoralFan;
import com.marrybye.aquaacrobatics.common.item.ItemBlockMetadata;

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
    public static Block prismarine;
    public static Block seaLantern;
    public static Block sponge;
    public static Block driedKelpBlock;
    public static Block magmaBlock;
    public static Block bubbleColumn;
    public static Block conduit;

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
        GameRegistry.registerBlock(kelp, com.marrybye.aquaacrobatics.common.item.ItemKelp.class, "kelp");
        kelp.setCreativeTab(AquaCreativeTab.INSTANCE);

        seagrass = new BlockSeagrass().setBlockName("seagrass")
            .setCreativeTab(AquaCreativeTab.INSTANCE);
        GameRegistry.registerBlock(seagrass, ItemBlockMetadata.class, "seagrass");

        seaPickle = new BlockSeaPickle().setBlockName("sea_pickle")
            .setCreativeTab(AquaCreativeTab.INSTANCE);
        GameRegistry.registerBlock(seaPickle, ItemBlockMetadata.class, "sea_pickle");

        prismarine = new BlockPrismarine().setBlockName("prismarine")
            .setCreativeTab(AquaCreativeTab.INSTANCE);
        GameRegistry.registerBlock(prismarine, ItemBlockMetadata.class, "prismarine");

        seaLantern = new BlockSeaLantern().setBlockName("sea_lantern")
            .setCreativeTab(AquaCreativeTab.INSTANCE);
        GameRegistry.registerBlock(seaLantern, "sea_lantern");

        sponge = new BlockSponge().setBlockName("sponge")
            .setCreativeTab(AquaCreativeTab.INSTANCE);
        GameRegistry.registerBlock(sponge, ItemBlockMetadata.class, "sponge");

        driedKelpBlock = new BlockDriedKelp().setBlockName("dried_kelp_block")
            .setCreativeTab(AquaCreativeTab.INSTANCE);
        GameRegistry.registerBlock(driedKelpBlock, "dried_kelp_block");

        if (com.marrybye.aquaacrobatics.config.ConfigHandler.oceanConfig == null
            || com.marrybye.aquaacrobatics.config.ConfigHandler.oceanConfig.enableMagmaBlock) {
            magmaBlock = new BlockMagma().setBlockName("magma_block")
                .setCreativeTab(AquaCreativeTab.INSTANCE);
            GameRegistry.registerBlock(magmaBlock, "magma_block");
        }

        bubbleColumn = new BlockBubbleColumn().setBlockName("bubble_column");
        GameRegistry.registerBlock(bubbleColumn, "bubble_column");

        conduit = new BlockConduit().setBlockName("conduit")
            .setCreativeTab(AquaCreativeTab.INSTANCE);
        GameRegistry.registerBlock(conduit, "conduit");
    }
}
