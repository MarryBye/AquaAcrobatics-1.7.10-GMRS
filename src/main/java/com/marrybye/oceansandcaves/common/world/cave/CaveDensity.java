package com.marrybye.oceansandcaves.common.world.cave;

/**
 * The cave part of the 26.4 overworld density ({@code density_function/overworld/caves}): cheese caves with pillars,
 * spaghetti tunnels, noodles and entrances. A negative value is air.
 *
 * <p>
 * 1.7.10 has 64 blocks below the sea instead of 128. The noises keep their scale, so caves keep their size; only the
 * height gradients are moved to the shorter range.
 */
final class CaveDensity {

    /** Average change of {@code sloped_cheese} per block of depth in 26.4. */
    static final double SLOPE = 0.156D;
    /** Depth where the entrances end and the deep caves begin, as {@code sloped_cheese}. */
    static final double DEEP = 1.5625D;
    /** Height around which the flat tunnels lie; 0 in 26.4, halfway between bedrock and the surface. */
    private static final double TUNNEL_CENTER = 32.0D;

    private final CaveNoise cheese;
    private final CaveNoise entrance;
    private final CaveNoise layer;
    private final CaveNoise noodle;
    private final CaveNoise noodleThickness;
    private final CaveNoise noodleRidgeA;
    private final CaveNoise noodleRidgeB;
    private final CaveNoise pillar;
    private final CaveNoise pillarRareness;
    private final CaveNoise pillarThickness;
    private final CaveNoise spaghetti2d;
    private final CaveNoise spaghetti2dElevation;
    private final CaveNoise spaghetti2dModulator;
    private final CaveNoise spaghetti2dThickness;
    private final CaveNoise spaghetti3d1;
    private final CaveNoise spaghetti3d2;
    private final CaveNoise spaghetti3dRarity;
    private final CaveNoise spaghetti3dThickness;
    private final CaveNoise roughness;
    private final CaveNoise roughnessModulator;

    CaveDensity(long seed) {
        this.cheese = new CaveNoise(seed, "cave_cheese", -8, 0.8361300524356068D, 0.5, 1, 2, 1, 2, 1, 0, 2, 0);
        this.entrance = new CaveNoise(seed, "cave_entrance", -7, 0.8500634887071167D, 0.4, 0.5, 1);
        this.layer = single(seed, "cave_layer", -8);
        this.noodle = single(seed, "noodle", -8);
        this.noodleThickness = single(seed, "noodle_thickness", -8);
        this.noodleRidgeA = single(seed, "noodle_ridge_a", -7);
        this.noodleRidgeB = single(seed, "noodle_ridge_b", -7);
        this.pillar = new CaveNoise(seed, "pillar", -7, 0.9494731054427981D, 1, 1);
        this.pillarRareness = single(seed, "pillar_rareness", -8);
        this.pillarThickness = single(seed, "pillar_thickness", -8);
        this.spaghetti2d = single(seed, "spaghetti_2d", -7);
        this.spaghetti2dElevation = single(seed, "spaghetti_2d_elevation", -8);
        this.spaghetti2dModulator = single(seed, "spaghetti_2d_modulator", -11);
        this.spaghetti2dThickness = single(seed, "spaghetti_2d_thickness", -11);
        this.spaghetti3d1 = single(seed, "spaghetti_3d_1", -7);
        this.spaghetti3d2 = single(seed, "spaghetti_3d_2", -7);
        this.spaghetti3dRarity = single(seed, "spaghetti_3d_rarity", -11);
        this.spaghetti3dThickness = single(seed, "spaghetti_3d_thickness", -8);
        this.roughness = single(seed, "spaghetti_roughness", -5);
        this.roughnessModulator = single(seed, "spaghetti_roughness_modulator", -8);
    }

    private static CaveNoise single(long seed, String name, int octave) {
        return new CaveNoise(seed, name, octave, 0.955388882960065D, 1.0D);
    }

    /** Cheese caves without the part that depends on the depth. */
    double cheese(double x, double y, double z) {
        double layers = this.layer.get(x, y * 8.0D, z);
        return 4.0D * layers * layers + clamp(this.cheese.get(x, y * 2.0D / 3.0D, z) + 0.27D, -1.0D, 1.0D);
    }

    double entrances(double x, double y, double z) {
        double wide = this.entrance.get(x * 0.75D, y * 0.5D, z * 0.75D) + 0.37D + 0.3D * clamp(1.0D - y / 30.0D, 0, 1);
        double rarity = this.spaghetti3dRarity.get(x * 2.0D, y, z * 2.0D);
        double scale = rarity < -0.5D ? 0.75D : rarity < 0.0D ? 1.0D : rarity < 0.5D ? 1.5D : 2.0D;
        double first = Math.abs(this.spaghetti3d1.get(x / scale, y / scale, z / scale) * scale);
        double second = Math.abs(this.spaghetti3d2.get(x / scale, y / scale, z / scale) * scale);
        double thickness = this.spaghetti3dThickness.get(x, y, z) * -0.0115D - 0.0765D;
        return Math.min(wide, roughness(x, y, z) + clamp(Math.max(first, second) + thickness, -1.0D, 1.0D));
    }

    double tunnels(double x, double y, double z) {
        double rarity = this.spaghetti2dModulator.get(x * 2.0D, y, z * 2.0D);
        double scale = rarity < -0.75D ? 0.5D
            : rarity < -0.5D ? 0.75D : rarity < 0.5D ? 1.0D : rarity < 0.75D ? 2.0D : 3.0D;
        double thickness = this.spaghetti2dThickness.get(x * 2.0D, y, z * 2.0D) * -0.35D - 0.95D;
        double line = Math.abs(this.spaghetti2d.get(x / scale, y / scale, z / scale) * scale) + thickness * 0.083D;
        double height = Math.abs(this.spaghetti2dElevation.get(x, 0.0D, z) * 3.0D + (TUNNEL_CENTER - y) / 8.0D)
            + thickness;
        return clamp(Math.max(line, height * height * height), -1.0D, 1.0D) + roughness(x, y, z);
    }

    /**
     * Stone columns inside the cheese caves; at or below 0.03 there is none. 26.4 stretches the noise by 25,
     * which is finer than the grid of four blocks and gives straight poles one block wide; 12 makes real columns.
     */
    double pillars(double x, double y, double z) {
        double shape = this.pillar.get(x * 12.0D, y * 0.3D, z * 12.0D) * 2.0D - this.pillarRareness.get(x, y, z) - 1.0D;
        double thickness = this.pillarThickness.get(x, y, z) * 0.55D + 0.55D;
        return shape * thickness * thickness * thickness;
    }

    double noodleMask(double x, double y, double z) {
        return this.noodle.get(x, y, z);
    }

    double noodleThickness(double x, double y, double z) {
        return this.noodleThickness.get(x, y, z) * -0.025D - 0.075D;
    }

    double noodleRidge(boolean first, double x, double y, double z) {
        double scale = 8.0D / 3.0D;
        return (first ? this.noodleRidgeA : this.noodleRidgeB).get(x * scale, y * scale, z * scale);
    }

    private double roughness(double x, double y, double z) {
        return (this.roughnessModulator.get(x, y, z) * -0.05D - 0.05D) * (Math.abs(this.roughness.get(x, y, z)) - 0.4D);
    }

    static double clamp(double value, double min, double max) {
        return value < min ? min : value > max ? max : value;
    }
}
