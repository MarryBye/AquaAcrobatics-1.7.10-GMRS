package com.marrybye.oceansandcaves.client;

import com.marrybye.mbui.client.MbUiFactory;
import com.marrybye.oceansandcaves.OceansAndCaves;

public class AquaGuiFactory extends MbUiFactory {

    public AquaGuiFactory() {
        super(OceansAndCaves.MODID, AquaConfigScreen.class);
    }
}
