package com.marrybye.oceansandcaves.common.block;

/**
 * Render type ids. The client proxy replaces them with ids allocated by Forge so they never clash with another mod.
 */
public final class AquaRenderTypes {

    public static int seaPickle = 1001;
    public static int bubbleColumn = 1002;
    public static int conduit = 1003;
    public static int coralFan = 1004;
    /** 26.4 JSON models whose item shows the model as well. */
    public static int caveModel = 1005;
    /** 26.4 JSON models whose item is a flat picture. */
    public static int caveModelFlatItem = 1006;

    private AquaRenderTypes() {}
}
