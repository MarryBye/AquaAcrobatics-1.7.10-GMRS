package com.marrybye.oceansandcaves.mixinplugin;

import java.util.Arrays;

public enum TargetedMod {

    VANILLA("Minecraft", null),
    ANGELICA("Angelica", "com.gtnewhorizons.angelica.loading.AngelicaTweaker", "angelica"),
    HODGEPODGE("Hodgepodge", "com.mitchej123.hodgepodge.core.HodgepodgeCore", "hodgepodge"),
    ITEMPHYSIC("ItemPhysic", new String[] { "com.creativemd.itemphysic.asm.ItemPhysicEarlyMixins",
        "com.creativemd.itemphysic.ItemPatchingLoader" }, "itemphysic"),

    ;

    /** The "name" in the @Mod annotation */
    public final String modName;
    /** Classes that implement the IFMLLoadingPlugin interface */
    public final String[] coreModClasses;
    /** The "modid" in the @Mod annotation */
    public final String modId;

    TargetedMod(String modName, String coreModClass) {
        this(modName, coreModClass == null ? new String[0] : new String[] { coreModClass }, null);
    }

    TargetedMod(String modName, String coreModClass, String modId) {
        this(modName, coreModClass == null ? new String[0] : new String[] { coreModClass }, modId);
    }

    TargetedMod(String modName, String[] coreModClasses, String modId) {
        this.modName = modName;
        this.coreModClasses = coreModClasses;
        this.modId = modId;
    }

    @Override
    public String toString() {
        return "TargetedMod{modName='" + modName
            + "', coreModClasses="
            + Arrays.toString(coreModClasses)
            + ", modId='"
            + modId
            + "'}";
    }
}
