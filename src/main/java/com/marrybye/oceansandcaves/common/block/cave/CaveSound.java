package com.marrybye.oceansandcaves.common.block.cave;

import net.minecraft.block.Block;

/** 26.4 block sounds: separate events for breaking, stepping and placing. */
public final class CaveSound extends Block.SoundType {

    public static final CaveSound FROGSPAWN = new CaveSound("frogspawn");
    static final CaveSound AZALEA = new CaveSound("azalea");
    static final CaveSound FLOWERING_AZALEA = new CaveSound("flowering_azalea");
    static final CaveSound AZALEA_LEAVES = new CaveSound("azalea_leaves");
    static final CaveSound BIG_DRIPLEAF = new CaveSound("big_dripleaf");
    static final CaveSound SMALL_DRIPLEAF = new CaveSound("small_dripleaf");
    static final CaveSound CAVE_VINES = new CaveSound("cave_vines");
    static final CaveSound DRIPSTONE_BLOCK = new CaveSound("dripstone_block");
    static final CaveSound POINTED_DRIPSTONE = new CaveSound("pointed_dripstone");
    static final CaveSound CALCITE = new CaveSound("calcite");
    static final CaveSound MOSS = new CaveSound("moss");
    static final CaveSound MOSS_CARPET = new CaveSound("moss_carpet");
    static final CaveSound HANGING_ROOTS = new CaveSound("hanging_roots");
    static final CaveSound ROOTED_DIRT = new CaveSound("rooted_dirt");
    static final CaveSound SPORE_BLOSSOM = new CaveSound("spore_blossom");
    static final CaveSound ICICLE = new CaveSound("icicle");
    static final CaveSound ICE_CRYSTAL = new CaveSound("ice_crystal");
    static final CaveSound BRITTLE_ICE = new CaveSound("brittle_ice");
    static final CaveSound SULFUR = new CaveSound("sulfur");
    static final CaveSound POTENT_SULFUR = new CaveSound("potent_sulfur");
    static final CaveSound SULFUR_SPIKE = new CaveSound("sulfur_spike");
    static final CaveSound CINNABAR = new CaveSound("cinnabar");
    static final CaveSound TUFF = new CaveSound("tuff");
    static final CaveSound PACKED_ICE = new CaveSound("packed_ice");

    private final String prefix;

    private CaveSound(String name) {
        super(name, 1.0F, 1.0F);
        this.prefix = "oceansandcaves:block." + name;
    }

    @Override
    public String getBreakSound() {
        return prefix + ".break";
    }

    @Override
    public String getStepResourcePath() {
        return prefix + ".step";
    }

    @Override
    public String func_150496_b() {
        return prefix + ".place";
    }
}
