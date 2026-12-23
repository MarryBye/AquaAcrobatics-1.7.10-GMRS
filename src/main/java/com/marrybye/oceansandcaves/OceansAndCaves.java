package com.marrybye.oceansandcaves;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.marrybye.oceansandcaves.config.ConfigHandler;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLLoadCompleteEvent;
import cpw.mods.fml.common.event.FMLMissingMappingsEvent;
import cpw.mods.fml.common.event.FMLModIdMappingEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

@SuppressWarnings("unused")
@Mod(
    modid = OceansAndCaves.MODID,
    name = OceansAndCaves.NAME,
    version = OceansAndCaves.VERSION,
    dependencies = "required-after:unimixins;required-after:mbui;after:etfuturum",
    guiFactory = "com.marrybye.oceansandcaves.client.AquaGuiFactory",
    acceptedMinecraftVersions = "[1.7.10]")
public class OceansAndCaves {

    public static final String MODID = "oceansandcaves";
    public static final String NAME = "Oceans And Caves";
    public static final String VERSION = Tags.VERSION;
    public static final Logger LOGGER = LogManager.getLogger(NAME);

    public static OceansAndCaves instance;

    public OceansAndCaves() {
        instance = this;
    }

    private static final String CLIENT_PROXY = "com.marrybye." + MODID + ".ClientProxy";
    private static final String COMMON_PROXY = "com.marrybye." + MODID + ".CommonProxy";

    @SidedProxy(clientSide = CLIENT_PROXY, serverSide = COMMON_PROXY)
    public static CommonProxy proxy;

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
    public void onLoadComplete(final FMLLoadCompleteEvent evt) {
        proxy.onLoadComplete();
    }

    @Mod.EventHandler
    public void onMappings(FMLModIdMappingEvent evt) {
        proxy.onMappings();
    }

    /** The bucket of the sulfur cube went when the cube became a kind of slime; old worlds must not ask about it. */
    @Mod.EventHandler
    public void onMissingMappings(FMLMissingMappingsEvent evt) {
        for (FMLMissingMappingsEvent.MissingMapping mapping : evt.get()) {
            if (mapping.name.equals("oceansandcaves:sulfur_cube_bucket")) mapping.ignore();
        }
    }

    @Mod.EventHandler
    public void onServerStopping(cpw.mods.fml.common.event.FMLServerStoppingEvent evt) {
        com.marrybye.oceansandcaves.common.fluid.FluidlogManager.clearServerState();
    }

}
