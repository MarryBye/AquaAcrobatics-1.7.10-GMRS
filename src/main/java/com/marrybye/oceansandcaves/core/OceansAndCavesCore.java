package com.marrybye.oceansandcaves.core;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.gtnewhorizon.gtnhmixins.IEarlyMixinLoader;
import com.marrybye.oceansandcaves.OceansAndCaves;
import com.marrybye.oceansandcaves.mixinplugin.Mixins;

import cpw.mods.fml.relauncher.IFMLLoadingPlugin;

@SuppressWarnings("unused")
@IFMLLoadingPlugin.Name(OceansAndCavesCore.NAME)
@IFMLLoadingPlugin.MCVersion("1.7.10")
public class OceansAndCavesCore implements IFMLLoadingPlugin, IEarlyMixinLoader {

    public static final String NAME = OceansAndCaves.NAME + " Transformer";
    public static final Logger LOGGER = LogManager.getLogger(OceansAndCavesCore.NAME);

    @Override
    public String getMixinConfig() {
        return "mixins.oceansandcaves.early.json";
    }

    @Override
    public List<String> getMixins(Set<String> loadedCoreMods) {
        return Mixins.getEarlyMixins(loadedCoreMods);
    }

    @Override
    public String[] getASMTransformerClass() {
        return new String[0];
    }

    @Override
    public String getModContainerClass() {
        return null;
    }

    @Override
    public String getSetupClass() {
        return null;
    }

    @Override
    public void injectData(Map<String, Object> data) {}

    @Override
    public String getAccessTransformerClass() {
        return null;
    }
}
