package com.marrybye.oceansandcaves.common.block.cave;

import net.minecraft.util.DamageSource;

/** Damage of stalagmites, falling stalactites and axolotls out of water. */
public final class CaveDamage {

    private static final String HOT_CUBE = "oceansandcaves.sulfur_cube_hot";

    /** Bypasses armour like a fall, 26.4 tag {@code bypasses_armor}. */
    public static final DamageSource STALAGMITE = new CaveSource("oceansandcaves.stalagmite", true);
    /** Touching a sulfur cube with a magma block. */
    public static final DamageSource SULFUR_CUBE_HOT = new CaveSource(HOT_CUBE, false);
    /** 26.4 {@code dry_out}: an axolotl that stays out of water for too long. */
    public static final DamageSource DRY_OUT = new CaveSource("oceansandcaves.dry_out", true);
    public static final DamageSource FALLING_STALACTITE = new CaveSource("oceansandcaves.falling_stalactite", false);

    private CaveDamage() {}

    private static final class CaveSource extends DamageSource {

        CaveSource(String name, boolean bypassArmor) {
            super(name);
            if (bypassArmor) setDamageBypassesArmor();
        }
    }
}
