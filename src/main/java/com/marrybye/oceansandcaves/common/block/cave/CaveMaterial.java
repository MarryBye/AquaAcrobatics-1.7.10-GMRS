package com.marrybye.oceansandcaves.common.block.cave;

import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;

/**
 * Material of cave plants that hold water. Vanilla plant materials are washed away by water, and only solid materials
 * are waterloggable, see {@code FluidlogManager}.
 */
final class CaveMaterial extends Material {

    static final Material WATER_PLANT = new CaveMaterial(MapColor.foliageColor);
    static final Material ICE_DECORATION = new CaveMaterial(MapColor.iceColor);
    static final Material DRIPSTONE = new CaveMaterial(MapColor.brownColor);
    static final Material SULFUR = new CaveMaterial(MapColor.yellowColor);

    private CaveMaterial(MapColor color) {
        super(color);
        setNoPushMobility();
    }

    @Override
    public boolean isOpaque() {
        return false;
    }
}
