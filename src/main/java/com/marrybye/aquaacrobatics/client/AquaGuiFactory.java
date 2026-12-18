package com.marrybye.aquaacrobatics.client;

import com.marrybye.aquaacrobatics.AquaAcrobatics;
import com.marrybye.mbui.client.MbUiFactory;

public class AquaGuiFactory extends MbUiFactory {

    public AquaGuiFactory() {
        super(AquaAcrobatics.MODID, AquaConfigScreen.class);
    }
}
