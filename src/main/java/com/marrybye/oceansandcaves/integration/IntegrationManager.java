package com.marrybye.oceansandcaves.integration;

import com.marrybye.oceansandcaves.OceansAndCaves;
import com.marrybye.oceansandcaves.config.ConfigHandler;

import cpw.mods.fml.common.Loader;

public class IntegrationManager {

    private static boolean isMorphLoaded;
    private static boolean isHatsLoaded;
    private static boolean isAE2Loaded;
    private static boolean isEFRLoaded;

    public static void loadCompat() {
        isAE2Loaded = Loader.isModLoaded("appliedenergistics2");
        isMorphLoaded = Loader.isModLoaded("Morph");
        isHatsLoaded = Loader.isModLoaded("Hats");
        isEFRLoaded = Loader.isModLoaded("etfuturum");
        OceansAndCaves.debug(
            "Optional integrations: AE2={}, Morph={}, Hats={}, EFR={}",
            isAE2Loaded,
            isMorphLoaded,
            isHatsLoaded,
            isEFRLoaded);
    }

    public static boolean isAE2Enabled() {
        return isAE2Loaded && ConfigHandler.IntegrationConfig.ae2Integration;
    }

    public static boolean isMorphEnabled() {
        return isMorphLoaded && ConfigHandler.IntegrationConfig.morphIntegration;
    }

    public static boolean isHatsEnabled() {
        return isHatsLoaded && ConfigHandler.IntegrationConfig.hatsIntegration;
    }

    public static boolean isEFREnabled() {
        return isEFRLoaded && ConfigHandler.IntegrationConfig.efrIntegration;
    }
}
