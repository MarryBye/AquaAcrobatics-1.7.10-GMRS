package com.marrybye.oceansandcaves.common.item;

import net.minecraft.item.Item;

import com.marrybye.oceansandcaves.common.AquaCreativeTab;
import com.marrybye.oceansandcaves.common.block.ModBlocks;
import com.marrybye.oceansandcaves.integration.EtFuturumItems;

import cpw.mods.fml.common.registry.GameRegistry;

public final class ModItems {

    public static Item prismarineShard;
    public static Item prismarineCrystals;
    public static Item nautilusShell;
    public static Item heartOfTheSea;
    public static Item trident;
    public static Item driedKelp;
    public static Item kelp;
    public static Item seagrass;
    public static Item seaPickle;
    public static Item mangrovePropagule;
    public static Item codBucket;
    public static Item salmonBucket;
    public static Item pufferfishBucket;
    public static Item tropicalFishBucket;
    public static Item mangroveDoor;
    public static Item treasureMap;
    public static Item glowBerries;
    public static Item axolotlBucket;
    public static Item turtleScute;
    public static Item turtleHelmet;
    public static Item tadpoleBucket;
    public static Item iceBall;
    public static Item spawnEgg;

    private ModItems() {}

    public static void init() {
        prismarineShard = EtFuturumItems.item("prismarine_shard");
        if (prismarineShard == null) {
            prismarineShard = new ItemAqua("prismarine_shard");
            GameRegistry.registerItem(prismarineShard, "prismarine_shard");
        }

        prismarineCrystals = EtFuturumItems.item("prismarine_crystals");
        if (prismarineCrystals == null) {
            prismarineCrystals = new ItemAqua("prismarine_crystals");
            GameRegistry.registerItem(prismarineCrystals, "prismarine_crystals");
        }

        nautilusShell = new ItemAqua("nautilus_shell");
        GameRegistry.registerItem(nautilusShell, "nautilus_shell");

        heartOfTheSea = new ItemAqua("heart_of_the_sea");
        GameRegistry.registerItem(heartOfTheSea, "heart_of_the_sea");

        trident = new ItemTrident();
        GameRegistry.registerItem(trident, "trident");

        driedKelp = new ItemDriedKelp().setCreativeTab(AquaCreativeTab.INSTANCE);
        GameRegistry.registerItem(driedKelp, "dried_kelp");

        kelp = Item.getItemFromBlock(ModBlocks.kelp);
        seagrass = Item.getItemFromBlock(ModBlocks.seagrass);
        seaPickle = Item.getItemFromBlock(ModBlocks.seaPickle);
        mangrovePropagule = Item.getItemFromBlock(ModBlocks.mangrovePropagule);

        codBucket = new ItemFishBucket(com.marrybye.oceansandcaves.common.entity.EntityAquaFish.TYPE_COD);
        GameRegistry.registerItem(codBucket, ItemFishBucket.NAMES[0]);
        salmonBucket = new ItemFishBucket(com.marrybye.oceansandcaves.common.entity.EntityAquaFish.TYPE_SALMON);
        GameRegistry.registerItem(salmonBucket, ItemFishBucket.NAMES[1]);
        pufferfishBucket = new ItemFishBucket(com.marrybye.oceansandcaves.common.entity.EntityAquaFish.TYPE_PUFFERFISH);
        GameRegistry.registerItem(pufferfishBucket, ItemFishBucket.NAMES[2]);
        tropicalFishBucket = new ItemFishBucket(com.marrybye.oceansandcaves.common.entity.EntityAquaFish.TYPE_TROPICAL);
        GameRegistry.registerItem(tropicalFishBucket, ItemFishBucket.NAMES[3]);

        mangroveDoor = new ItemMangroveDoor();
        GameRegistry.registerItem(mangroveDoor, "mangrove_door");

        treasureMap = new ItemTreasureMap();
        GameRegistry.registerItem(treasureMap, "treasure_map");

        // The ones of Et Futurum Requiem plant its own cave vines; the vines of this mod still generate and drop them.
        glowBerries = EtFuturumItems.item("glow_berries_item");
        if (glowBerries == null) {
            glowBerries = new ItemGlowBerries();
            GameRegistry.registerItem(glowBerries, "glow_berries");
        }

        axolotlBucket = new ItemAxolotlBucket();
        GameRegistry.registerItem(axolotlBucket, "axolotl_bucket");

        turtleScute = new ItemAqua("turtle_scute");
        GameRegistry.registerItem(turtleScute, "turtle_scute");
        turtleHelmet = new ItemTurtleHelmet();
        GameRegistry.registerItem(turtleHelmet, "turtle_helmet");
        tadpoleBucket = new ItemTadpoleBucket();
        GameRegistry.registerItem(tadpoleBucket, "tadpole_bucket");

        iceBall = new ItemIceBall();
        GameRegistry.registerItem(iceBall, "ice_ball");

        spawnEgg = new ItemSpawnEgg();
        GameRegistry.registerItem(spawnEgg, "spawn_egg");
    }
}
