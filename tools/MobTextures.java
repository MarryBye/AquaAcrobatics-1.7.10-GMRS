import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;

import javax.imageio.ImageIO;

/**
 * Draws the textures of the mobs that 26.4 does not have, two for each, and the second ones of those that it has. The shapes and the shading come from the 26.4 zombie, skeleton,
 * spider, creeper and enderman in {@code tools/texture_input/mob}, the colours from short palettes. Run it from the project folder:
 * {@code java tools/MobTextures.java}.
 */
public class MobTextures {

    private static final String IN = "tools/texture_input/mob/";
    private static final String OUT = "src/main/resources/assets/oceansandcaves/textures/";

    private static final int[] MUD = { 0x2B2726, 0x3A3433, 0x4A4240, 0x5B514C };
    private static final int[] MOSS = { 0x33421A, 0x475C22, 0x5D7A2C, 0x7A9A3A, 0x94B54C };
    private static final int[] SAND = { 0x8C6F3E, 0xB08F55, 0xCDB077, 0xE2CB94, 0xF1E2B8 };
    private static final int[] COAL = { 0x151211, 0x221D1B, 0x322A27, 0x463A35, 0x5C4C44 };
    private static final int[] LAVA = { 0x9A2A08, 0xD4500E, 0xF5821F, 0xFFC24A };
    private static final int[] ICE = { 0x4E7C9C, 0x76A6C2, 0xA3CBDD, 0xCBE6EF, 0xF1FBFD };
    private static final int[] SULFUR = { 0x7D7428, 0xA59B38, 0xC9BE51, 0xE2DA7C, 0xF4F0AE };
    private static final int[] CINNABAR = { 0x4A1D1F, 0x6B2A2B, 0x8E3B3A, 0xAF5450 };
    private static int berry = 0xFFB12E;
    private static final int[] VINE = { 0x1B3512, 0x2A4F1A, 0x3B6B24, 0x4F8A2A, 0x69A83A };
    private static final int[] BARK = { 0x33261A, 0x483623, 0x5E4830, 0x775D40 };
    /** The layers of a mesa, light and dark shade of each. */
    private static final int[][] CLAY = { { 0x8A4C30, 0xA8623F }, { 0x8A4C30, 0xA8623F }, { 0xB98F78, 0xD6B5A2 },
        { 0x74301F, 0x923F2A }, { 0x9C6A1E, 0xC08A2C }, { 0x8A4C30, 0xA8623F }, { 0x43291C, 0x5A3827 } };
    private static final int[] TERRACOTTA = { 0x5A2C1B, 0x7B4029, 0x9B5A3C, 0xB67250, 0xCF9070 };
    private static final int[] DRIPSTONE = { 0x4A382E, 0x65503F, 0x806855, 0x9C826C, 0xBFA28A };

    private static final int[][] BIPED = { { 0, 0, 8, 8, 8 }, { 16, 16, 8, 12, 4 }, { 40, 16, 4, 12, 4 },
        { 0, 16, 4, 12, 4 } };
    private static final int[][] SKELETON = { { 0, 0, 8, 8, 8 }, { 16, 16, 8, 12, 4 }, { 40, 16, 2, 12, 2 },
        { 0, 16, 2, 12, 2 } };
    /** The same boxes one more time, a little larger: clothes of four pixel limbs over the bones. */
    private static final int[][] CLOTHES = BIPED;
    private static final int[][] SPIDER = { { 32, 4, 8, 8, 8 }, { 0, 0, 6, 6, 6 }, { 0, 12, 10, 8, 12 },
        { 18, 0, 16, 2, 2 } };
    private static final int[][] ENDERMAN = { { 0, 0, 8, 8, 8 }, { 32, 16, 8, 12, 4 }, { 56, 0, 2, 30, 2 } };
    private static final int[][] CREEPER = { { 0, 0, 8, 8, 8 }, { 16, 16, 8, 12, 4 }, { 0, 16, 4, 6, 4 } };

    private static final int[][] SLIME = { { 0, 0, 8, 8, 8 }, { 0, 16, 6, 6, 6 } };

    /** Every mob is drawn twice: with other leaves, cracks and layers and slightly different colours the second time. */
    private static boolean second;

    public static void main(String[] args) throws Exception {
        all();
        second = true;
        replace(MUD, 0x33261C, 0x46352A, 0x5A4537, 0x6F5847);
        replace(MOSS, 0x24401F, 0x33592A, 0x467537, 0x5F9348, 0x7CB05E);
        replace(SAND, 0x8A5A2C, 0xAC753B, 0xC99150, 0xDEAD6E, 0xEFCB96);
        replace(COAL, 0x121316, 0x1C1E23, 0x292C33, 0x3A3E47, 0x4E535E);
        replace(LAVA, 0xA81A06, 0xE03A0A, 0xFF6A1A, 0xFFA63A);
        replace(ICE, 0x3F6FA8, 0x6396CB, 0x93BDE6, 0xC0DCF5, 0xEAF5FF);
        replace(SULFUR, 0x86631C, 0xAE8528, 0xD0A83C, 0xE6C765, 0xF6E3A0);
        replace(CINNABAR, 0x5A2418, 0x7E3420, 0xA3482C, 0xC2663F);
        replace(VINE, 0x17331F, 0x22502F, 0x2F6E40, 0x42904F, 0x5FB067);
        replace(BARK, 0x2E2B26, 0x454039, 0x5E574C, 0x7A7162);
        replace(TERRACOTTA, 0x6B3A1E, 0x8F5428, 0xB27237, 0xCB8E4E, 0xE0AC6E);
        replace(DRIPSTONE, shift(DRIPSTONE, -4, 0.6, 1.12));
        java.util.Collections.rotate(java.util.Arrays.asList(CLAY), 3);
        berry = 0xFF8A3A;
        all();
        backports();
    }

    private static void all() throws Exception {
        zombies();
        skeletons();
        spiders();
        creepers();
        endermen();
        slimes();
    }

    private static void replace(int[] colors, int... others) {
        System.arraycopy(others, 0, colors, 0, colors.length);
    }

    /** Turns the hue by degrees and multiplies saturation and brightness. */
    private static int shift(int color, double hue, double saturation, double brightness) {
        float[] hsb = java.awt.Color.RGBtoHSB(color >> 16 & 255, color >> 8 & 255, color & 255, null);
        return color & 0xFF000000 | 0xFFFFFF & java.awt.Color.HSBtoRGB(
            (float) (hsb[0] + hue / 360.0),
            (float) Math.min(1.0, hsb[1] * saturation),
            (float) Math.min(1.0, hsb[2] * brightness));
    }

    private static int[] shift(int[] colors, double hue, double saturation, double brightness) {
        int[] result = new int[colors.length];
        for (int i = 0; i < result.length; i++) result[i] = shift(colors[i], hue, saturation, brightness);
        return result;
    }

    private static String file(String name) {
        return second ? name.replace(".png", "_2.png") : name;
    }

    /** The first look of the mobs that 26.4 has too is its own texture, so only the second one is made here. */
    private static void backports() throws Exception {
        Sheet husk = backport("husk", 4, 0.8, 1.1);
        husk.rise(BIPED[3], SAND, 2, 6);
        husk.patches(BIPED[1], SAND, 0.68);
        husk.save("entity/zombie/husk.png");
        Sheet frostbite = backport("frostbite", 14, 0.9, 0.9);
        frostbite.rise(BIPED[3], ICE, 2, 6);
        frostbite.save("entity/zombie/frostbite.png");
        backport("frostbite_outer_layer", 14, 1.1, 0.95).save("entity/zombie/frostbite_outer_layer.png");
        Sheet parched = backport("parched", -8, 1.15, 0.9);
        parched.rise(SKELETON[3], SAND, 2, 5);
        parched.save("entity/skeleton/parched.png");
        Sheet bogged = backport("bogged", -22, 0.9, 0.95);
        bogged.rise(SKELETON[3], MUD, 2, 6);
        bogged.save("entity/skeleton/bogged.png");
        backport("bogged_overlay", 24, 0.9, 0.95).save("entity/skeleton/bogged_overlay.png");
        backport("stray", 20, 1.3, 0.9).save("entity/skeleton/stray.png");
        backport("stray_overlay", 28, 1.2, 0.85).save("entity/skeleton/stray_overlay.png");
        for (String shell : new String[] { "inner", "inner_small", "outer", "outer_small" }) {
            backport("sulfur_cube_" + shell, -14, 1.35, 0.95).save("entity/sulfur_cube/sulfur_cube_" + shell + ".png");
        }
    }

    private static Sheet backport(String name, double hue, double saturation, double brightness) throws Exception {
        Sheet sheet = new Sheet(IN + name + ".png", 90);
        for (int x = 0; x < sheet.image.getWidth(); x++) {
            for (int y = 0; y < sheet.image.getHeight(); y++) {
                sheet.image.setRGB(x, y, shift(sheet.image.getRGB(x, y), hue, saturation, brightness));
            }
        }
        return sheet;
    }

    /** The shell is transparent, what grows or lies on it is not. It stays above the eyes. */
    private static void slimes() throws Exception {
        Sheet sand = slime(SAND, new int[] { 0xB08F55, 0xD9BC82, 0xF1E2B8 }, 70);
        sand.drip(SLIME[0], SAND, 1, 2, true);
        sand.rise(SLIME[0], SAND, 1, 2);
        sand.save("entity/slime/sand.png");
        Sheet mud = slime(MUD, new int[] { 0x3E4030, 0x5B5C42, 0x7A7A58 }, 71);
        mud.rise(SLIME[0], MUD, 1, 3);
        mud.specks(SLIME[0], new int[] { 0x6E9A3A, 0x86B04A }, 12);
        mud.save("entity/slime/mud.png");
        Sheet ice = slime(ICE, new int[] { 0x76A6C2, 0xA9D3E8, 0xE3F5FB }, 72);
        ice.drip(SLIME[0], new int[] { 0xDFF2F7, 0xF1FBFD, 0xFFFFFF }, 1, 2, true);
        ice.save("entity/slime/ice.png");
        Sheet moss = slime(MOSS, new int[] { 0x475C22, 0x6F8E38, 0x9ABB55 }, 73);
        moss.drip(SLIME[0], MOSS, 1, 2, true);
        moss.specks(SLIME[0], new int[] { 0xF08CC0, 0xF7B4D8, 0xE0609E }, 10);
        moss.save("entity/slime/moss.png");
        Sheet ember = slime(LAVA, COAL, 74);
        for (int i = 0; i < 2; i++) ember.cracks(ember.glow(), SLIME[0], 9);
        ember.save("entity/slime/ember.png");
        Sheet vine = slime(VINE, new int[] { 0x2A4F1A, 0x4F8A2A, 0x86BE50 }, 75);
        vine.vines(SLIME[0], 7, 2, 7);
        vine.save("entity/slime/vine.png");
        Sheet clay = slime(TERRACOTTA, TERRACOTTA, 76);
        clay.strata(SLIME[0], 0.6);
        clay.strata(SLIME[1], 0.0);
        clay.save("entity/slime/clay.png");
        Sheet dripstone = slime(DRIPSTONE, DRIPSTONE, 77);
        dripstone.drip(SLIME[0], DRIPSTONE, 1, 2, true);
        dripstone.rise(SLIME[0], DRIPSTONE, 1, 3);
        dripstone.save("entity/slime/dripstone.png");
    }

    private static Sheet slime(int[] core, int[] shell, int seed) throws Exception {
        Sheet sheet = new Sheet(IN + "slime.png", seed);
        sheet.region(0, 0, 32, 16, shell);
        sheet.region(0, 16, 24, 12, core);
        return sheet;
    }

    // --- mobs --------------------------------------------------------------------------------------------------------

    private static void zombies() throws Exception {
        Sheet mired = zombie(new int[] { 0x3F4A33, 0x55613F, 0x6C7A4E, 0x87935F },
            new int[] { 0x2C3A33, 0x3A4B40, 0x4B5E4E, 0x62745F }, new int[] { 0x2E2822, 0x3D352C, 0x4E4437, 0x625643 }, 1);
        mired.drip(BIPED[0], MUD, 2, 4, true);
        mired.drip(BIPED[1], MUD, 1, 5, true);
        mired.drip(BIPED[2], MUD, 1, 5, true);
        mired.rise(BIPED[3], MUD, 4, 8);
        mired.rise(BIPED[2], MUD, 1, 3);
        mired.specks(BIPED[0], new int[] { 0x6E9A3A, 0x86B04A }, 9);
        mired.specks(BIPED[1], new int[] { 0x6E9A3A, 0x86B04A }, 12);
        mired.face(0xD9D7B0);
        mired.save("entity/zombie/mired.png");

        Sheet overgrown = zombie(new int[] { 0x4A5B3A, 0x647A4B, 0x80975F, 0x9FB57A },
            new int[] { 0x4B3524, 0x634631, 0x7C5A3E, 0x96714F }, new int[] { 0x33281E, 0x453628, 0x594634, 0x6E5843 }, 2);
        overgrown.drip(BIPED[0], MOSS, 2, 5, true);
        overgrown.drip(BIPED[1], MOSS, 2, 8, true);
        overgrown.drip(BIPED[2], MOSS, 2, 7, true);
        overgrown.rise(BIPED[3], MOSS, 1, 5);
        overgrown.face(0xF4E8A0);
        Sheet berries = overgrown.glow();
        overgrown.berries(berries, BIPED[0], 4);
        overgrown.berries(berries, BIPED[1], 7);
        overgrown.berries(berries, BIPED[2], 3);
        overgrown.save("entity/zombie/overgrown.png");
        berries.save("entity/zombie/overgrown_glow.png");

        Sheet scorched = zombie(COAL, new int[] { 0x2A1512, 0x3E1F1A, 0x542B22, 0x6B3A2D },
            new int[] { 0x1B1716, 0x29211F, 0x382C28, 0x493933 }, 3);
        Sheet embers = scorched.glow();
        scorched.cracks(embers, BIPED[0], 6);
        scorched.cracks(embers, BIPED[1], 9);
        scorched.cracks(embers, BIPED[2], 6);
        scorched.cracks(embers, BIPED[3], 5);
        scorched.eyes(embers, 0xFFC24A);
        scorched.save("entity/zombie/scorched.png");
        embers.save("entity/zombie/scorched_glow.png");

        Sheet corroded = zombie(new int[] { 0x6A6A2C, 0x86863A, 0xA19F4B, 0xBBB763 },
            new int[] { 0x44524A, 0x58695C, 0x6F8170, 0x8A9B87 }, CINNABAR, 4);
        corroded.patches(BIPED[1], CINNABAR, 0.62);
        corroded.patches(BIPED[2], CINNABAR, 0.7);
        corroded.drip(BIPED[0], SULFUR, 1, 4, true);
        corroded.drip(BIPED[2], SULFUR, 1, 5, true);
        corroded.rise(BIPED[3], SULFUR, 1, 6);
        corroded.face(0xD8FF6A);
        corroded.save("entity/zombie/corroded.png");

        Sheet entangled = zombie(new int[] { 0x3E5230, 0x546D3E, 0x6C874E, 0x88A364 }, BARK,
            new int[] { 0x2B2A1C, 0x3B3A26, 0x4D4B31, 0x625F40 }, 30);
        entangled.vines(BIPED[0], 9, 3, 8);
        entangled.vines(BIPED[1], 11, 6, 12);
        entangled.vines(BIPED[2], 7, 6, 12);
        entangled.rise(BIPED[3], VINE, 1, 4);
        entangled.vines(BIPED[3], 5, 5, 11);
        entangled.face(0xE6F06A);
        entangled.save("entity/zombie/entangled.png");

        Sheet claybound = zombie(TERRACOTTA, new int[] { 0x6B4630, 0x855A3E, 0x9E704F, 0xB78A66 },
            new int[] { 0x3B2519, 0x4E3323, 0x63432F, 0x7A563E }, 31);
        claybound.strata(BIPED[1], 0.0);
        claybound.strata(BIPED[2], 0.0);
        claybound.strata(BIPED[0], 0.55);
        claybound.rise(BIPED[3], TERRACOTTA, 3, 7);
        claybound.face(0xFFE2A0);
        claybound.save("entity/zombie/claybound.png");

        Sheet petrified = zombie(DRIPSTONE, new int[] { 0x5A4A3F, 0x6E5C4F, 0x857162, 0x9C8877 },
            new int[] { 0x3A2E27, 0x4C3E35, 0x5F4F44, 0x736154 }, 32);
        petrified.drip(BIPED[0], DRIPSTONE, 1, 3, true);
        petrified.drip(BIPED[1], DRIPSTONE, 2, 9, true);
        petrified.drip(BIPED[2], DRIPSTONE, 3, 11, true);
        petrified.rise(BIPED[3], DRIPSTONE, 3, 9);
        petrified.face(0xBFE8F0);
        petrified.save("entity/zombie/petrified.png");
    }

    private static void skeletons() throws Exception {
        Sheet sprouted = new Sheet(IN + "skeleton.png", 5);
        sprouted.palette(new int[] { 0x5C6240, 0x7D8357, 0xA1A675, 0xC2C596, 0xDADCB4 });
        sprouted.rise(SKELETON[3], MOSS, 2, 6);
        sprouted.rise(SKELETON[2], MOSS, 1, 4);
        sprouted.save("entity/skeleton/sprouted.png");
        Sheet hood = new Sheet(64, 32, 6);
        hood.drip(CLOTHES[0], MOSS, 2, 5, true);
        hood.drip(CLOTHES[1], MOSS, 3, 9, true);
        hood.drip(CLOTHES[2], MOSS, 2, 6, true);
        hood.clearFace();
        Sheet berries = hood.glow();
        hood.berries(berries, CLOTHES[0], 5);
        hood.berries(berries, CLOTHES[1], 7);
        hood.berries(berries, CLOTHES[2], 2);
        hood.save("entity/skeleton/sprouted_overlay.png");
        berries.save("entity/skeleton/sprouted_overlay_glow.png");

        Sheet charred = new Sheet(IN + "skeleton.png", 7);
        charred.palette(new int[] { 0x14110F, 0x26201D, 0x3A312C, 0x51443C, 0x6A5A4F });
        Sheet embers = charred.glow();
        charred.cracks(embers, SKELETON[0], 6);
        charred.cracks(embers, SKELETON[1], 7);
        charred.cracks(embers, SKELETON[2], 3);
        charred.cracks(embers, SKELETON[3], 3);
        charred.sockets(embers, LAVA[2]);
        charred.save("entity/skeleton/charred.png");
        embers.save("entity/skeleton/charred_glow.png");

        Sheet caustic = new Sheet(IN + "skeleton.png", 8);
        caustic.palette(new int[] { 0x595226, 0x857B3C, 0xAFA459, 0xD0C67E, 0xE8E1A8 });
        caustic.rise(SKELETON[3], CINNABAR, 2, 6);
        Sheet acid = caustic.glow();
        caustic.sockets(acid, 0xA8FF4A);
        caustic.save("entity/skeleton/caustic.png");
        acid.save("entity/skeleton/caustic_glow.png");
        Sheet crust = new Sheet(64, 32, 9);
        crust.drip(CLOTHES[0], SULFUR, 1, 3, true);
        crust.drip(CLOTHES[1], CINNABAR, 2, 7, true);
        crust.drip(CLOTHES[2], SULFUR, 1, 5, true);
        crust.clearFace();
        crust.save("entity/skeleton/caustic_overlay.png");

        Sheet vinebound = new Sheet(IN + "skeleton.png", 33);
        vinebound.palette(new int[] { 0x55573A, 0x777A55, 0x9C9E76, 0xBFC09A, 0xDCDCBE });
        vinebound.rise(SKELETON[3], VINE, 1, 4);
        vinebound.save("entity/skeleton/vinebound.png");
        Sheet lianas = new Sheet(64, 32, 34);
        lianas.drip(CLOTHES[0], VINE, 1, 2, true);
        lianas.vines(CLOTHES[0], 9, 3, 8);
        lianas.vines(CLOTHES[1], 12, 5, 12);
        lianas.vines(CLOTHES[2], 6, 5, 12);
        lianas.clearFace();
        lianas.save("entity/skeleton/vinebound_overlay.png");

        Sheet drifter = new Sheet(IN + "skeleton.png", 35);
        drifter.palette(new int[] { 0x6B4630, 0x94694A, 0xBC9170, 0xD9B48F, 0xEFD6B8 });
        drifter.save("entity/skeleton/drifter.png");
        Sheet poncho = new Sheet(64, 32, 36);
        poncho.drip(CLOTHES[0], TERRACOTTA, 2, 3, true);
        poncho.drip(CLOTHES[1], TERRACOTTA, 7, 9, true);
        poncho.drip(CLOTHES[2], TERRACOTTA, 4, 6, true);
        poncho.strata(CLOTHES[1], 0.0);
        poncho.strata(CLOTHES[2], 0.0);
        poncho.clearFace();
        poncho.save("entity/skeleton/drifter_overlay.png");

        Sheet calcified = new Sheet(IN + "skeleton.png", 37);
        calcified.palette(new int[] { 0x3E3027, 0x5E4A3E, 0x806855, 0xA68A74, 0xCDB49C });
        calcified.drip(SKELETON[0], DRIPSTONE, 1, 3, true);
        calcified.patches(SKELETON[1], DRIPSTONE, 0.5);
        calcified.rise(SKELETON[3], DRIPSTONE, 3, 7);
        calcified.save("entity/skeleton/calcified.png");
    }

    private static void spiders() throws Exception {
        spider("dune", SAND, null, 0, 0x4DE0FF, 10);
        spider("marsh", new int[] { 0x1E2618, 0x2D3A22, 0x3E4E2D, 0x52663A, 0x6A8049 }, MUD, 0.55, 0xE8E04A, 11);
        spider("frost", ICE, new int[] { 0xDFF2F7, 0xF1FBFD, 0xFFFFFF }, 0.66, 0x2A6BFF, 12);
        spider("moss", new int[] { 0x2A2A1A, 0x3B3D22, 0x4F522D, 0x666A3A, 0x80854B }, MOSS, 0.42, berry, 13);
        Sheet ember = spider("ember", COAL, null, 0, LAVA[3], 14);
        Sheet glow = new Sheet(OUT + "entity/spider/ember_eyes.png", 14);
        ember.cracks(glow, SPIDER[0], 5);
        ember.cracks(glow, SPIDER[1], 4);
        ember.cracks(glow, SPIDER[2], 14);
        ember.cracks(glow, SPIDER[3], 6);
        ember.save("entity/spider/ember.png");
        glow.save("entity/spider/ember_eyes.png");
        spider("acid", new int[] { 0x54491C, 0x7D7428, 0xA59B38, 0xC9BE51, 0xE2DA7C }, CINNABAR, 0.6, 0xA8FF4A, 15);
        Sheet vine = spider("vine", new int[] { 0x1F2413, 0x2F351D, 0x424A29, 0x586136, 0x707A47 }, null, 0, 0xD8F05A,
            38);
        Sheet eyes = new Sheet(OUT + "entity/spider/vine_eyes.png", 38);
        for (int[] box : SPIDER) vine.vines(box, box[2], 3, 9);
        vine.cover(eyes);
        vine.save("entity/spider/vine.png");
        Sheet canyon = spider("canyon", TERRACOTTA, null, 0, 0xFFD24A, 39);
        Sheet yellow = new Sheet(OUT + "entity/spider/canyon_eyes.png", 39);
        canyon.strata(SPIDER[2], 0.0);
        canyon.strata(SPIDER[0], 0.5);
        canyon.cover(yellow);
        canyon.save("entity/spider/canyon.png");
        spider("dripstone", new int[] { 0x33271F, 0x4A382E, 0x65503F, 0x806855, 0x9C826C }, DRIPSTONE, 0.5, 0xBFE8F0, 40);
    }

    private static Sheet spider(String name, int[] body, int[] patches, double cover, int eyes, int seed) throws Exception {
        Sheet sheet = new Sheet(IN + "spider.png", seed);
        sheet.palette(body);
        if (patches != null) for (int[] box : SPIDER) sheet.patches(box, patches, cover);
        Sheet red = new Sheet(IN + "spider_eyes.png", seed);
        red.tint(eyes);
        sheet.cover(red);
        sheet.save("entity/spider/" + name + ".png");
        red.save("entity/spider/" + name + "_eyes.png");
        return sheet;
    }

    private static void creepers() throws Exception {
        creeper("sand", SAND, null, 0, 20).save("entity/creeper/sand.png");
        Sheet bog = creeper("bog", new int[] { 0x2C3A1F, 0x3F5129, 0x566B36, 0x6F8746, 0x8AA25A }, MUD, 0.58, 21);
        bog.rise(CREEPER[2], MUD, 2, 5);
        bog.save("entity/creeper/bog.png");
        Sheet frozen = creeper("frozen", ICE, null, 0, 22);
        frozen.drip(CREEPER[0], new int[] { 0xDFF2F7, 0xF1FBFD, 0xFFFFFF }, 1, 3, true);
        frozen.drip(CREEPER[1], new int[] { 0xDFF2F7, 0xF1FBFD, 0xFFFFFF }, 1, 4, true);
        frozen.creeperFace(0x16324A);
        frozen.save("entity/creeper/frozen.png");
        Sheet blooming = creeper("blooming", MOSS, null, 0, 23);
        for (int[] box : CREEPER) blooming.specks(box, new int[] { 0xF08CC0, 0xF7B4D8, 0xE0609E }, 9);
        Sheet berries = blooming.glow();
        for (int[] box : CREEPER) blooming.berries(berries, box, 4);
        blooming.creeperFace(0x141A0A);
        berries.eraseFace();
        blooming.save("entity/creeper/blooming.png");
        berries.save("entity/creeper/blooming_glow.png");
        Sheet magma = creeper("magma", COAL, null, 0, 24);
        Sheet embers = magma.glow();
        magma.cracks(embers, CREEPER[0], 9);
        magma.cracks(embers, CREEPER[1], 14);
        magma.cracks(embers, CREEPER[2], 6);
        embers.eraseFace();
        magma.creeperFace(LAVA[2]);
        embers.creeperFace(LAVA[2]);
        magma.save("entity/creeper/magma.png");
        embers.save("entity/creeper/magma_glow.png");
        creeper("sulfur", SULFUR, CINNABAR, 0.64, 25).save("entity/creeper/sulfur.png");
        Sheet vine = creeper("vine", new int[] { 0x33402A, 0x47583A, 0x5E714C, 0x778B61, 0x93A67B }, null, 0, 41);
        vine.vines(CREEPER[0], 14, 3, 8);
        vine.vines(CREEPER[1], 13, 6, 12);
        vine.vines(CREEPER[2], 7, 3, 6);
        vine.creeperFace(0x10180A);
        vine.save("entity/creeper/vine.png");
        Sheet canyon = creeper("canyon", TERRACOTTA, null, 0, 42);
        for (int[] box : CREEPER) canyon.strata(box, 0.0);
        canyon.creeperFace(0x26120B);
        canyon.save("entity/creeper/canyon.png");
        Sheet dripstone = creeper("dripstone", DRIPSTONE, null, 0, 43);
        dripstone.drip(CREEPER[0], new int[] { 0x806855, 0x9C826C, 0xBFA28A }, 1, 4, true);
        dripstone.drip(CREEPER[1], DRIPSTONE, 1, 8, true);
        dripstone.creeperFace(0x1C130E);
        dripstone.save("entity/creeper/dripstone.png");
    }

    private static void endermen() throws Exception {
        Sheet sand = enderman(new int[] { 0x2A2114, 0x4A3B25, 0x6B573A }, 50);
        sand.drip(ENDERMAN[0], SAND, 1, 3, true);
        sand.drip(ENDERMAN[1], SAND, 2, 7, true);
        sand.rise(ENDERMAN[2], SAND, 4, 12);
        saveEnderman(sand, "sand", 0x4DE0FF);
        Sheet bog = enderman(new int[] { 0x141A10, 0x222C1A, 0x334026 }, 51);
        for (int[] box : ENDERMAN) bog.patches(box, MUD, 0.55);
        bog.rise(ENDERMAN[2], MUD, 8, 16);
        saveEnderman(bog, "bog", 0xE8E04A);
        Sheet frozen = enderman(new int[] { 0x122433, 0x1F3B50, 0x31566F }, 52);
        frozen.drip(ENDERMAN[0], ICE, 1, 4, true);
        frozen.drip(ENDERMAN[1], ICE, 1, 6, true);
        frozen.drip(ENDERMAN[2], ICE, 2, 9, true);
        saveEnderman(frozen, "frozen", 0x7FE6FF);
        Sheet blooming = enderman(new int[] { 0x161E0C, 0x263316, 0x384A20 }, 53);
        blooming.drip(ENDERMAN[0], MOSS, 1, 3, true);
        blooming.drip(ENDERMAN[1], MOSS, 2, 6, true);
        blooming.rise(ENDERMAN[2], MOSS, 2, 9);
        for (int[] box : ENDERMAN) blooming.specks(box, new int[] { 0xF08CC0, 0xF7B4D8, 0xE0609E }, 12);
        saveEnderman(blooming, "blooming", 0xFF8AD0);
        Sheet magma = enderman(new int[] { 0x120E0D, 0x221B18, 0x362B26 }, 54);
        Sheet embers = magma.glow();
        magma.cracks(embers, ENDERMAN[0], 5);
        magma.cracks(embers, ENDERMAN[1], 9);
        magma.cracks(embers, ENDERMAN[2], 9);
        saveEnderman(magma, "magma", LAVA[3], embers);
        Sheet sulfur = enderman(new int[] { 0x2B2810, 0x454019, 0x635B26 }, 55);
        for (int[] box : ENDERMAN) sulfur.patches(box, SULFUR, 0.6);
        sulfur.rise(ENDERMAN[2], CINNABAR, 3, 10);
        saveEnderman(sulfur, "sulfur", 0xA8FF4A);
        Sheet vine = enderman(new int[] { 0x0F160B, 0x1B2712, 0x2A3A1C }, 56);
        vine.vines(ENDERMAN[0], 9, 3, 8);
        vine.vines(ENDERMAN[1], 12, 5, 12);
        vine.vines(ENDERMAN[2], 8, 12, 28);
        saveEnderman(vine, "vine", 0xD8F05A);
        Sheet canyon = enderman(new int[] { 0x26120B, 0x45231A, 0x633526 }, 57);
        canyon.strata(ENDERMAN[1], 0.35);
        canyon.strata(ENDERMAN[2], 0.45);
        canyon.strata(ENDERMAN[0], 0.55);
        saveEnderman(canyon, "canyon", 0xFFD24A);
        Sheet dripstone = enderman(new int[] { 0x1F1713, 0x35291F, 0x4C3C30 }, 58);
        dripstone.drip(ENDERMAN[0], DRIPSTONE, 1, 3, true);
        dripstone.drip(ENDERMAN[1], DRIPSTONE, 1, 8, true);
        dripstone.drip(ENDERMAN[2], DRIPSTONE, 2, 12, true);
        dripstone.rise(ENDERMAN[2], DRIPSTONE, 2, 8);
        saveEnderman(dripstone, "dripstone", 0xBFE8F0);
    }

    private static Sheet enderman(int[] body, int seed) throws Exception {
        Sheet sheet = new Sheet(IN + "enderman.png", seed);
        sheet.palette(body);
        return sheet;
    }

    private static void saveEnderman(Sheet sheet, String name, int eyes) throws Exception {
        saveEnderman(sheet, name, eyes, sheet.glow());
    }

    /** The eyes keep the two shades of the vanilla ones; {@code glow} holds what else shines. */
    private static void saveEnderman(Sheet sheet, String name, int color, Sheet glow) throws Exception {
        Sheet eyes = new Sheet(IN + "enderman_eyes.png", 1);
        eyes.tint(color);
        glow.cover(eyes);
        sheet.cover(eyes);
        sheet.save("entity/enderman/" + name + ".png");
        glow.save("entity/enderman/" + name + "_eyes.png");
    }

    private static Sheet creeper(String name, int[] body, int[] patches, double cover, int seed) throws Exception {
        Sheet sheet = new Sheet(IN + "creeper.png", seed);
        sheet.palette(body);
        if (patches != null) for (int[] box : CREEPER) sheet.patches(box, patches, cover);
        sheet.creeperFace(0x1A1612);
        return sheet;
    }

    private static Sheet zombie(int[] skin, int[] shirt, int[] trousers, int seed) throws Exception {
        Sheet sheet = new Sheet(IN + "zombie.png", seed);
        sheet.zombie(skin, shirt, trousers);
        return sheet;
    }

    // --- drawing -----------------------------------------------------------------------------------------------------

    private static final class Sheet {

        private final BufferedImage image;
        private final Random random;

        Sheet(String file, int seed) throws Exception {
            BufferedImage source = ImageIO.read(new File(file.startsWith(OUT) ? file(file) : file));
            this.image = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int x = 0; x < source.getWidth(); x++) {
                for (int y = 0; y < source.getHeight(); y++) this.image.setRGB(x, y, source.getRGB(x, y));
            }
            this.random = random(seed);
        }

        private static Random random(int seed) {
            return new Random((second ? seed + 500 : seed) * 7919L);
        }

        Sheet(int width, int height, int seed) {
            this.image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            this.random = random(seed);
        }

        Sheet glow() {
            return new Sheet(this.image.getWidth(), this.image.getHeight(), 1);
        }

        void save(String name) throws Exception {
            File file = new File(OUT + file(name));
            file.getParentFile()
                .mkdirs();
            ImageIO.write(this.image, "png", file);
        }

        private boolean isEmpty(int x, int y) {
            return this.image.getRGB(x, y) >>> 24 < 128;
        }

        private static double light(int color) {
            return (color >> 16 & 255) * 0.3 + (color >> 8 & 255) * 0.59 + (color & 255) * 0.11;
        }

        private void set(int x, int y, int color) {
            this.image.setRGB(x, y, 0xFF000000 | color);
        }

        /** Replaces every shade by the shade of the same rank in the palette. */
        void palette(int[] wanted) {
            int[] colors = second ? shift(wanted, 6, 0.95, 0.92) : wanted;
            double low = 255.0;
            double high = 0.0;
            java.util.List<Double> all = new java.util.ArrayList<>();
            for (int x = 0; x < this.image.getWidth(); x++) {
                for (int y = 0; y < this.image.getHeight(); y++) {
                    if (!isEmpty(x, y)) all.add(light(this.image.getRGB(x, y)));
                }
            }
            java.util.Collections.sort(all);
            low = all.get(all.size() / 33);
            high = all.get(all.size() - 1 - all.size() / 33);
            for (int x = 0; x < this.image.getWidth(); x++) {
                for (int y = 0; y < this.image.getHeight(); y++) {
                    if (isEmpty(x, y)) continue;
                    set(x, y, pick(colors, (light(this.image.getRGB(x, y)) - low) / Math.max(1.0, high - low)));
                }
            }
        }

        private static int pick(int[] colors, double value) {
            return colors[Math.max(0, Math.min(colors.length - 1, (int) (value * colors.length)))];
        }

        void zombie(int[] firstSkin, int[] firstShirt, int[] firstTrousers) {
            int[] skin = second ? shift(firstSkin, 10, 0.9, 1.06) : firstSkin;
            int[] shirt = second ? shift(firstShirt, -28, 1.1, 0.9) : firstShirt;
            int[] trousers = second ? shift(firstTrousers, 25, 1.1, 1.12) : firstTrousers;
            for (int x = 0; x < 64; x++) {
                for (int y = 0; y < 64; y++) {
                    if (isEmpty(x, y)) continue;
                    int color = this.image.getRGB(x, y);
                    int red = color >> 16 & 255;
                    int green = color >> 8 & 255;
                    int blue = color & 255;
                    double light = light(color);
                    // The eyes keep their darkness.
                    if (light < 22.0) continue;
                    if (blue > green * 1.35) set(x, y, pick(trousers, (light - 38.0) / 52.0));
                    else if (blue > red * 1.6 && green > red * 1.6) set(x, y, pick(shirt, (light - 80.0) / 75.0));
                    else if (green > blue * 1.15) set(x, y, pick(skin, (light - 55.0) / 85.0));
                    else set(x, y, pick(trousers, light / 200.0));
                }
            }
        }

        /** A palette for a part of the sheet that keeps its transparency. */
        void region(int left, int top, int width, int height, int[] wanted) {
            int[] colors = second ? shift(wanted, 5, 1.15, 0.9) : wanted;
            double low = 255.0;
            double high = 0.0;
            for (int x = left; x < left + width; x++) {
                for (int y = top; y < top + height; y++) {
                    if (isEmpty(x, y)) continue;
                    low = Math.min(low, light(this.image.getRGB(x, y)));
                    high = Math.max(high, light(this.image.getRGB(x, y)));
                }
            }
            for (int x = left; x < left + width; x++) {
                for (int y = top; y < top + height; y++) {
                    if (isEmpty(x, y)) continue;
                    int old = this.image.getRGB(x, y);
                    int color = pick(colors, (light(old) - low) / Math.max(1.0, high - low));
                    this.image.setRGB(x, y, old & 0xFF000000 | color);
                }
            }
        }

        void tint(int wanted) {
            int color = second ? shift(wanted, 24, 1.0, 1.0) : wanted;
            for (int x = 0; x < this.image.getWidth(); x++) {
                for (int y = 0; y < this.image.getHeight(); y++) {
                    if (isEmpty(x, y)) continue;
                    double part = Math.min(1.0, 0.45 + (this.image.getRGB(x, y) >> 16 & 255) / 400.0);
                    set(
                        x,
                        y,
                        (int) ((color >> 16 & 255) * part) << 16 | (int) ((color >> 8 & 255) * part) << 8
                            | (int) ((color & 255) * part));
                }
            }
        }

        void cover(Sheet other) {
            for (int x = 0; x < this.image.getWidth(); x++) {
                for (int y = 0; y < this.image.getHeight(); y++) {
                    if (!other.isEmpty(x, y)) this.image.setRGB(x, y, other.image.getRGB(x, y));
                }
            }
        }

        private int shade(int[] colors, int depth, int length) {
            // Light above, dark at the ragged edge, a little noise between them.
            double value = 0.85 - 0.6 * depth / Math.max(1, length) + (this.random.nextDouble() - 0.5) * 0.5;
            return pick(colors, value);
        }

        /** A coat that hangs down the four sides of a box with a ragged edge. */
        void drip(int[] box, int[] colors, int min, int max, boolean top) {
            int depth = box[4];
            int around = 2 * (box[2] + depth);
            if (top) {
                for (int x = 0; x < box[2]; x++) {
                    for (int y = 0; y < depth; y++) set(box[0] + depth + x, box[1] + y, shade(colors, y & 1, 3));
                }
            }
            int length = min + this.random.nextInt(max - min + 1);
            for (int x = 0; x < around; x++) {
                length = Math.max(min, Math.min(max, length + this.random.nextInt(5) - 2));
                for (int y = 0; y < Math.min(length, box[3]); y++) {
                    set(box[0] + x, box[1] + depth + y, shade(colors, y, length));
                }
            }
        }

        /** The same from the ground upwards, only over what is there. */
        void rise(int[] box, int[] colors, int min, int max) {
            int depth = box[4];
            int length = min + this.random.nextInt(max - min + 1);
            for (int x = 0; x < 2 * (box[2] + depth); x++) {
                length = Math.max(min, Math.min(max, length + this.random.nextInt(5) - 2));
                for (int y = 0; y < Math.min(length, box[3]); y++) {
                    int py = box[1] + depth + box[3] - 1 - y;
                    if (!isEmpty(box[0] + x, py)) set(box[0] + x, py, shade(colors, length - y, length));
                }
            }
            for (int x = 0; x < box[2]; x++) {
                for (int y = 0; y < depth; y++) {
                    int px = box[0] + depth + box[2] + x;
                    if (!isEmpty(px, box[1] + y)) set(px, box[1] + y, colors[this.random.nextInt(2)]);
                }
            }
        }

        /** Strands of a vine that hang over a box, with a leaf here and there. */
        void vines(int[] box, int count, int min, int max) {
            int around = 2 * (box[2] + box[4]);
            int bottom = box[1] + box[4] + box[3];
            for (int i = 0; i < count; i++) {
                int x = (i * around / count + this.random.nextInt(2)) % around;
                int y = box[1] + box[4] + this.random.nextInt(2);
                int length = min + this.random.nextInt(max - min + 1);
                for (int step = 0; step < length && y + step < bottom; step++) {
                    set(box[0] + x, y + step, VINE[1 + this.random.nextInt(3)]);
                    if (this.random.nextInt(3) == 0) {
                        set(box[0] + (x + (this.random.nextBoolean() ? 1 : around - 1)) % around, y + step,
                            VINE[2 + this.random.nextInt(3)]);
                    }
                    if (this.random.nextInt(4) == 0) x = (x + (this.random.nextBoolean() ? 1 : around - 1)) % around;
                }
            }
            for (int x = 0; x < box[2]; x++) {
                for (int y = 0; y < box[4]; y++) {
                    if (this.random.nextInt(3) == 0) set(box[0] + box[4] + x, box[1] + y, VINE[this.random.nextInt(5)]);
                }
            }
        }

        /** Layers of clay like in the hills of a mesa; {@code gaps} is the part that stays free. */
        void strata(int[] box, double gaps) {
            int wave = 0;
            for (int x = 0; x < 2 * (box[2] + box[4]); x++) {
                if (this.random.nextInt(4) == 0) wave = this.random.nextInt(2);
                for (int y = 0; y < box[3]; y++) {
                    int px = box[0] + x;
                    int py = box[1] + box[4] + y;
                    int band = (y + wave) / 2 % CLAY.length;
                    if (isEmpty(px, py) || band < gaps * CLAY.length) continue;
                    set(px, py, CLAY[band][this.random.nextInt(3) == 0 ? 0 : 1]);
                }
            }
        }

        private int[] place(int[] box) {
            int depth = box[4];
            for (int i = 0; i < 200; i++) {
                int x = box[0] + this.random.nextInt(2 * (box[2] + depth));
                int y = box[1] + this.random.nextInt(depth + box[3]);
                if (x < this.image.getWidth() && y < this.image.getHeight() && !isEmpty(x, y)) return new int[] { x, y };
            }
            return null;
        }

        void specks(int[] box, int[] colors, int count) {
            for (int i = 0; i < count; i++) {
                int[] at = place(box);
                if (at != null) set(at[0], at[1], colors[this.random.nextInt(colors.length)]);
            }
        }

        /** Glow berries: two pixels, the upper one brighter. */
        void berries(Sheet glow, int[] box, int count) {
            for (int i = 0; i < count; i++) {
                int[] at = place(box);
                if (at == null || at[1] + 1 >= this.image.getHeight() || isEmpty(at[0], at[1] + 1)) continue;
                set(at[0], at[1], 0xFFD36B);
                set(at[0], at[1] + 1, berry);
                glow.set(at[0], at[1], 0xFFD36B);
                glow.set(at[0], at[1] + 1, berry);
            }
        }

        /** Smooth noise with cells of three pixels decides where the patches lie. */
        void patches(int[] box, int[] colors, double cover) {
            int width = 2 * (box[2] + box[4]);
            int height = box[3] + box[4];
            double[][] noise = new double[width / 3 + 2][height / 3 + 2];
            for (double[] row : noise) for (int i = 0; i < row.length; i++) row[i] = this.random.nextDouble();
            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    int px = box[0] + x;
                    int py = box[1] + y;
                    if (px >= this.image.getWidth() || py >= this.image.getHeight() || isEmpty(px, py)) continue;
                    double fx = x % 3 / 3.0;
                    double fy = y % 3 / 3.0;
                    double value = (noise[x / 3][y / 3] * (1 - fx) + noise[x / 3 + 1][y / 3] * fx) * (1 - fy)
                        + (noise[x / 3][y / 3 + 1] * (1 - fx) + noise[x / 3 + 1][y / 3 + 1] * fx) * fy;
                    if (value > cover) set(px, py, pick(colors, (value - cover) * 2.2 + this.random.nextDouble() * 0.45));
                }
            }
        }

        /** Crooked lines of lava, hottest in the middle. */
        void cracks(Sheet glow, int[] box, int count) {
            for (int i = 0; i < count; i++) {
                int[] at = place(box);
                if (at == null) continue;
                int x = at[0];
                int y = at[1];
                int length = 3 + this.random.nextInt(4);
                for (int step = 0; step < length; step++) {
                    if (x < 0 || y < 0 || x >= this.image.getWidth() || y >= this.image.getHeight() || isEmpty(x, y)) break;
                    int heat = LAVA[Math.max(0, Math.min(3, 1 + Math.min(step, length - 1 - step)
                        - this.random.nextInt(2)))];
                    set(x, y, heat);
                    glow.set(x, y, heat);
                    if (this.random.nextInt(3) > 0) y++;
                    else x += this.random.nextBoolean() ? 1 : -1;
                }
            }
        }

        // --- faces ---------------------------------------------------------------------------------------------------

        /** The eyes of the zombie are two dark pixels each, at the same place as in 26.4. */
        void face(int color) {
            eyes(null, color);
        }

        void eyes(Sheet glow, int color) {
            for (int x : new int[] { 9, 10, 13, 14 }) {
                int shade = x == 10 || x == 13 ? 0x101010 : color;
                set(x, 12, shade);
                if (glow != null && shade == color) glow.set(x, 12, color);
            }
        }

        /** The eye sockets of the skeleton. */
        void sockets(Sheet glow, int color) {
            for (int x : new int[] { 9, 10, 13, 14 }) {
                set(x, 12, color);
                glow.set(x, 12, color);
            }
        }

        /** Clothes leave the face of the skeleton free. */
        void clearFace() {
            for (int x = 9; x < 15; x++) {
                for (int y = 10; y < 16; y++) this.image.setRGB(x, y, 0);
            }
        }

        void creeperFace(int color) {
            String[] face = { ".##..##.", ".##..##.", "...##...", "..####..", "..####..", "..#..#.." };
            for (int y = 0; y < face.length; y++) {
                for (int x = 0; x < 8; x++) if (face[y].charAt(x) == '#') set(8 + x, 10 + y, color);
            }
        }

        void eraseFace() {
            for (int x = 8; x < 16; x++) {
                for (int y = 8; y < 16; y++) this.image.setRGB(x, y, 0);
            }
        }
    }
}
