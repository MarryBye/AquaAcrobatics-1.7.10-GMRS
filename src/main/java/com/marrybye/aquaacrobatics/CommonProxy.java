package com.marrybye.aquaacrobatics;

import java.io.File;

import net.minecraftforge.common.MinecraftForge;

import com.marrybye.aquaacrobatics.biome.BiomeWaterFogColors;
import com.marrybye.aquaacrobatics.config.ConfigHandler;
import com.marrybye.aquaacrobatics.handler.CommonHandler;
import com.marrybye.aquaacrobatics.integration.IntegrationManager;
import com.marrybye.aquaacrobatics.network.NetworkHandler;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

public class CommonProxy {

    public void onPreInit(FMLPreInitializationEvent event) {
        ConfigHandler.init(new File(event.getModConfigurationDirectory(), AquaAcrobatics.MODID + ".cfg"));
        IntegrationManager.loadCompat();
        NetworkHandler.registerMessages(AquaAcrobatics.MODID);

        com.marrybye.aquaacrobatics.common.block.ModBlocks.init();
        cpw.mods.fml.common.registry.GameRegistry.registerTileEntity(
            com.marrybye.aquaacrobatics.common.block.TileEntityConduit.class,
            "aquaacrobatics.conduit");
        com.marrybye.aquaacrobatics.common.item.ModItems.init();
        com.marrybye.aquaacrobatics.common.enchantment.ModEnchantments.init();
        com.marrybye.aquaacrobatics.common.entity.ModEntities.init();
        com.marrybye.aquaacrobatics.common.world.AquaBiomes.init();
        com.marrybye.aquaacrobatics.common.world.AquaWorldGenerator.init();

        MinecraftForge.EVENT_BUS.register(new CommonHandler());
        MinecraftForge.EVENT_BUS.register(new com.marrybye.aquaacrobatics.common.AquaBonemealHandler());
        MinecraftForge.EVENT_BUS.register(new com.marrybye.aquaacrobatics.common.MudConversionHandler());
        cpw.mods.fml.common.registry.GameRegistry
            .registerFuelHandler(new com.marrybye.aquaacrobatics.common.AquaFuelHandler());
        MinecraftForge.TERRAIN_GEN_BUS.register(new com.marrybye.aquaacrobatics.common.world.OceanBiomeEvents());
        MinecraftForge.EVENT_BUS.register(new com.marrybye.aquaacrobatics.common.world.OceanStructureEvents());
        MinecraftForge.EVENT_BUS.register(new com.marrybye.aquaacrobatics.common.enchantment.TridentHandler());
        com.marrybye.aquaacrobatics.common.fluid.FluidlogEventHandler fluidlogEvents = new com.marrybye.aquaacrobatics.common.fluid.FluidlogEventHandler();
        MinecraftForge.EVENT_BUS.register(fluidlogEvents);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(fluidlogEvents);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(new com.marrybye.aquaacrobatics.common.entity.OceanSpawnHandler());
    }

    public void onInit(FMLInitializationEvent event) {
        com.marrybye.aquaacrobatics.common.AquaRecipes.init();
        // Minecraft 26.4 fishing treasure table includes the nautilus shell (equal weight with the other treasure
        // items), matching its availability from drowned and wandering traders in modern versions.
        net.minecraftforge.common.FishingHooks.addTreasure(
            new net.minecraft.util.WeightedRandomFishable(
                new net.minecraft.item.ItemStack(com.marrybye.aquaacrobatics.common.item.ModItems.nautilusShell),
                1));
    }

    public void onMappings() {}

    public void onPostInit(FMLPostInitializationEvent event) {
        com.marrybye.aquaacrobatics.common.world.AquaBiomes.registerModdedOceanSpawns();
        BiomeWaterFogColors.recomputeColors();
    }

}
