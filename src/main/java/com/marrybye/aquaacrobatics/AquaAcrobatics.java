package com.marrybye.aquaacrobatics;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.marrybye.aquaacrobatics.config.ConfigHandler;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLModIdMappingEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

@SuppressWarnings("unused")
@Mod(
    modid = AquaAcrobatics.MODID,
    name = AquaAcrobatics.NAME,
    version = AquaAcrobatics.VERSION,
    dependencies = "required-after:unimixins;required-after:mbui",
    guiFactory = "com.marrybye.aquaacrobatics.client.AquaGuiFactory",
    acceptedMinecraftVersions = "[1.7.10]")
public class AquaAcrobatics {

    public static final String MODID = "aquaacrobatics";
    public static final String NAME = "Aqua Acrobatics";
    public static final String VERSION = Tags.VERSION;
    public static final Logger LOGGER = LogManager.getLogger(NAME);

    public static AquaAcrobatics instance;

    public AquaAcrobatics() {
        instance = this;
    }

    private static final String CLIENT_PROXY = "com.marrybye." + MODID + ".ClientProxy";
    private static final String COMMON_PROXY = "com.marrybye." + MODID + ".CommonProxy";

    @SidedProxy(clientSide = CLIENT_PROXY, serverSide = COMMON_PROXY)
    private static CommonProxy proxy;

    public static void debug(String message, Object... args) {
        if (ConfigHandler.enableDebugLogging) {
            LOGGER.info("[debug] " + message, args);
        }
    }

    @Mod.EventHandler
    public void onPreInit(final FMLPreInitializationEvent evt) {
        proxy.onPreInit(evt);
    }

    @Mod.EventHandler
    public void onInit(final FMLInitializationEvent evt) {
        proxy.onInit(evt);
    }

    @Mod.EventHandler
    public void onPostInit(final FMLPostInitializationEvent evt) {
        proxy.onPostInit(evt);
    }

    @Mod.EventHandler
    public void onMappings(FMLModIdMappingEvent evt) {
        proxy.onMappings();
    }

    @Mod.EventHandler
    public void onServerStopping(cpw.mods.fml.common.event.FMLServerStoppingEvent evt) {
        com.marrybye.aquaacrobatics.network.ServerTaskQueue.clear();
        com.marrybye.aquaacrobatics.common.fluid.FluidlogManager.clearServerState();
    }

}
