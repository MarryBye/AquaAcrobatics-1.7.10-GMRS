package com.marrybye.oceansandcaves.optifine;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import com.marrybye.oceansandcaves.OceansAndCaves;

public class OptifineHelper {

    public static boolean isOFPresent;

    public static void init() {
        Class<?> reflectorMainClass;
        try {
            reflectorMainClass = Class.forName("optifine.Reflector");
        } catch (ClassNotFoundException e) {
            return;
        }
        OceansAndCaves.LOGGER.info("OptiFine detected. Performing highly invasive tweaks to fix water issues.");
        try {
            Class<?> reflectorMethod = Class.forName("optifine.ReflectorMethod");
            Class<?> reflectorClass = Class.forName("optifine.ReflectorClass");
            Object newReflectorMethod = reflectorMethod.getConstructor(reflectorClass, String.class)
                .newInstance(
                    reflectorMainClass.getDeclaredField("ForgeBiome")
                        .get(null),
                    "aqua$waterColorMultiplier");
            Field biomeMethodField = reflectorMainClass.getDeclaredField("ForgeBiome_getWaterColorMultiplier");
            biomeMethodField.setAccessible(true);
            biomeMethodField.set(null, newReflectorMethod);
        } catch (ReflectiveOperationException e) {
            OceansAndCaves.LOGGER.error("An error occured while patching OptiFine", e);
            return;
        }

        isOFPresent = true;
    }

    /**
     * Force a reload of the block aliases when FML ID mappings change.
     */
    public static void reloadBlockAliases() {
        try {
            Class<?> blockAliasesClass = Class.forName("shadersmod.client.BlockAliases");
            Class<?> shadersClass = Class.forName("shadersmod.client.Shaders");
            Method getShaderPackMethod = shadersClass.getDeclaredMethod("getShaderPack");
            Method updateMethod = blockAliasesClass
                .getDeclaredMethod("update", Class.forName("shadersmod.client.IShaderPack"));
            updateMethod.invoke(null, getShaderPackMethod.invoke(null));
        } catch (Exception e) {
            OceansAndCaves.LOGGER.error("Error reloading OptiFine block aliases", e);
        }
    }

}
