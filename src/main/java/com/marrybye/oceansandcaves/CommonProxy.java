package com.marrybye.oceansandcaves;

import java.io.File;

import net.minecraftforge.common.MinecraftForge;

import com.marrybye.oceansandcaves.biome.BiomeWaterFogColors;
import com.marrybye.oceansandcaves.config.ConfigHandler;
import com.marrybye.oceansandcaves.handler.CommonHandler;
import com.marrybye.oceansandcaves.integration.IntegrationManager;
import com.marrybye.oceansandcaves.network.NetworkHandler;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

public class CommonProxy {

    public void onPreInit(FMLPreInitializationEvent event) {
        ConfigHandler.init(new File(event.getModConfigurationDirectory(), OceansAndCaves.MODID + ".cfg"));
        IntegrationManager.loadCompat();
        NetworkHandler.registerMessages(OceansAndCaves.MODID);

        com.marrybye.oceansandcaves.common.block.ModBlocks.init();
        com.marrybye.oceansandcaves.common.block.cave.CaveBlocks.init();
        cpw.mods.fml.common.registry.GameRegistry.registerTileEntity(
            com.marrybye.oceansandcaves.common.block.cave.TileEntityPotentSulfur.class,
            "oceansandcaves:potent_sulfur");
        cpw.mods.fml.common.registry.GameRegistry.registerTileEntity(
            com.marrybye.oceansandcaves.common.block.TileEntityConduit.class,
            "oceansandcaves.conduit");
        com.marrybye.oceansandcaves.common.item.ModItems.init();
        com.marrybye.oceansandcaves.common.enchantment.ModEnchantments.init();
        com.marrybye.oceansandcaves.common.entity.ModEntities.init();
        com.marrybye.oceansandcaves.common.world.AquaBiomes.init();
        com.marrybye.oceansandcaves.common.world.AquaWorldGenerator.init();

        MinecraftForge.EVENT_BUS.register(new CommonHandler());
        MinecraftForge.EVENT_BUS.register(new com.marrybye.oceansandcaves.common.AquaBonemealHandler());
        MinecraftForge.EVENT_BUS.register(new com.marrybye.oceansandcaves.common.MudConversionHandler());
        MinecraftForge.EVENT_BUS.register(new com.marrybye.oceansandcaves.common.block.cave.CaveInteractions());
        cpw.mods.fml.common.registry.GameRegistry
            .registerFuelHandler(new com.marrybye.oceansandcaves.common.AquaFuelHandler());
        com.marrybye.oceansandcaves.common.world.OceanBiomeEvents biomeEvents = new com.marrybye.oceansandcaves.common.world.OceanBiomeEvents();
        MinecraftForge.TERRAIN_GEN_BUS.register(biomeEvents);
        MinecraftForge.TERRAIN_GEN_BUS.register(new com.marrybye.oceansandcaves.common.world.cave.CaveEvents());
        MinecraftForge.EVENT_BUS.register(biomeEvents);
        MinecraftForge.EVENT_BUS.register(new com.marrybye.oceansandcaves.common.entity.SquidSpawnRules());
        MinecraftForge.EVENT_BUS.register(new com.marrybye.oceansandcaves.common.entity.mob.BiomeMobEvents());
        MinecraftForge.EVENT_BUS.register(new com.marrybye.oceansandcaves.common.entity.EntityLooks());
        com.marrybye.oceansandcaves.common.world.VanillaSpongeReplacer.init();
        MinecraftForge.EVENT_BUS.register(new com.marrybye.oceansandcaves.common.world.OceanStructureEvents());
        MinecraftForge.EVENT_BUS.register(new com.marrybye.oceansandcaves.common.enchantment.TridentHandler());
        com.marrybye.oceansandcaves.common.fluid.FluidlogEventHandler fluidlogEvents = new com.marrybye.oceansandcaves.common.fluid.FluidlogEventHandler();
        MinecraftForge.EVENT_BUS.register(fluidlogEvents);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(fluidlogEvents);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(new com.marrybye.oceansandcaves.common.entity.OceanSpawnHandler());
    }

    public void onInit(FMLInitializationEvent event) {
        com.marrybye.oceansandcaves.common.AquaRecipes.init();
        com.marrybye.oceansandcaves.common.block.cave.CaveInteractions.init();
        com.marrybye.oceansandcaves.common.ModernFishing.initLoot();
    }

    public void onLoadComplete() {
        com.marrybye.oceansandcaves.common.world.AquaBiomes.listReplacedOceans();
        com.marrybye.oceansandcaves.common.world.AquaBiomes.inheritSpawns();
        com.marrybye.oceansandcaves.common.entity.mob.BiomeMobSpawns.init();
    }

    public void onMappings() {}

    /** Client only: a drop or a floating speck of the spore blossom. */
    public void spawnSpore(net.minecraft.world.World world, double x, double y, double z, boolean falling) {}

    /** Client only: a second of a geyser above the given number of water blocks. */
    public void spawnGeyser(net.minecraft.world.World world, double x, double y, double z, int water) {}

    /** Client only: a second of gas around the given block above the water. */
    public void spawnNoxiousGasCloud(net.minecraft.world.World world, int x, int y, int z) {}

    public void spawnSulfurBubble(net.minecraft.world.World world, double x, double y, double z) {}

    /** Client only: the server started or stopped the Riptide spin of the local player. */
    public void onSpinAttack(boolean active) {}

    /** Client only: an elder guardian cursed the local player. */
    public void onElderGuardianCurse(boolean playSound) {}

    /** Client only: the climate look of an animal. */
    public void onEntityLook(int entityId, int look) {}

    public void onSwimSync(com.marrybye.oceansandcaves.network.message.PacketSwimSync message) {}

    public void onPostInit(FMLPostInitializationEvent event) {
        com.marrybye.oceansandcaves.common.world.AquaBiomes.checkIds();
        BiomeWaterFogColors.recomputeColors();
    }

}
