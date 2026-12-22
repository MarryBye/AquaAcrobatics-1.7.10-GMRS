import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;

import javax.imageio.ImageIO;

/**
 * Draws the textures of the mobs that 26.4 does not have. The shapes and the shading come from the 26.4 zombie, skeleton,
 * spider and creeper in {@code tools/texture_input/mob}, the colours from short palettes. Run it from the project folder:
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
    private static final int BERRY = 0xFFB12E;

    private static final int[][] BIPED = { { 0, 0, 8, 8, 8 }, { 16, 16, 8, 12, 4 }, { 40, 16, 4, 12, 4 },
        { 0, 16, 4, 12, 4 } };
    private static final int[][] SKELETON = { { 0, 0, 8, 8, 8 }, { 16, 16, 8, 12, 4 }, { 40, 16, 2, 12, 2 },
        { 0, 16, 2, 12, 2 } };
    /** The same boxes one more time, a little larger: clothes of four pixel limbs over the bones. */
    private static final int[][] CLOTHES = BIPED;
    private static final int[][] SPIDER = { { 32, 4, 8, 8, 8 }, { 0, 0, 6, 6, 6 }, { 0, 12, 10, 8, 12 },
        { 18, 0, 16, 2, 2 } };
    private static final int[][] CREEPER = { { 0, 0, 8, 8, 8 }, { 16, 16, 8, 12, 4 }, { 0, 16, 4, 6, 4 } };

    public static void main(String[] args) throws Exception {
        zombies();
        skeletons();
        spiders();
        creepers();
        eggs();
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
    }

    private static void spiders() throws Exception {
        spider("dune", SAND, null, 0, 0x4DE0FF, 10);
        spider("marsh", new int[] { 0x1E2618, 0x2D3A22, 0x3E4E2D, 0x52663A, 0x6A8049 }, MUD, 0.55, 0xE8E04A, 11);
        spider("frost", ICE, new int[] { 0xDFF2F7, 0xF1FBFD, 0xFFFFFF }, 0.66, 0x2A6BFF, 12);
        spider("moss", new int[] { 0x2A2A1A, 0x3B3D22, 0x4F522D, 0x666A3A, 0x80854B }, MOSS, 0.42, BERRY, 13);
        Sheet ember = spider("ember", COAL, null, 0, LAVA[3], 14);
        Sheet glow = new Sheet(OUT + "entity/spider/ember_eyes.png", 14);
        ember.cracks(glow, SPIDER[0], 5);
        ember.cracks(glow, SPIDER[1], 4);
        ember.cracks(glow, SPIDER[2], 14);
        ember.cracks(glow, SPIDER[3], 6);
        ember.save("entity/spider/ember.png");
        glow.save("entity/spider/ember_eyes.png");
        spider("acid", new int[] { 0x54491C, 0x7D7428, 0xA59B38, 0xC9BE51, 0xE2DA7C }, CINNABAR, 0.6, 0xA8FF4A, 15);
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
    }

    private static Sheet creeper(String name, int[] body, int[] patches, double cover, int seed) throws Exception {
        Sheet sheet = new Sheet(IN + "creeper.png", seed);
        sheet.palette(body);
        if (patches != null) for (int[] box : CREEPER) sheet.patches(box, patches, cover);
        sheet.creeperFace(0x1A1612);
        return sheet;
    }

    /** The eggs of 26.4 carry the colours and the look of the mob, so they take the palette of its body. */
    private static void eggs() throws Exception {
        egg("zombie", "mired", new int[] { 0x2B2726, 0x4A4240, 0x55613F, 0x6C7A4E, 0x87935F });
        egg("zombie", "overgrown", new int[] { 0x33281E, 0x475C22, 0x7C5A3E, 0x7A9A3A, 0xFFB12E });
        egg("zombie", "scorched", new int[] { 0x151211, 0x322A27, 0x542B22, 0xD4500E, 0xFFC24A });
        egg("zombie", "corroded", new int[] { 0x4A1D1F, 0x8E3B3A, 0xA19F4B, 0xC9BE51, 0xF4F0AE });
        egg("skeleton", "sprouted", new int[] { 0x33421A, 0x5D7A2C, 0xA1A675, 0xC2C596, 0xDADCB4 });
        egg("skeleton", "charred", new int[] { 0x14110F, 0x26201D, 0x51443C, 0xD4500E, 0xF5821F });
        egg("skeleton", "caustic", new int[] { 0x4A1D1F, 0x857B3C, 0xAFA459, 0xD0C67E, 0xE8E1A8 });
        egg("spider", "dune_spider", SAND);
        egg("spider", "marsh_spider", new int[] { 0x1E2618, 0x2D3A22, 0x4A4240, 0x52663A, 0x6A8049 });
        egg("spider", "frost_spider", ICE);
        egg("spider", "moss_spider", MOSS);
        egg("spider", "ember_spider", new int[] { 0x151211, 0x322A27, 0x463A35, 0xD4500E, 0xFFC24A });
        egg("spider", "acid_spider", new int[] { 0x4A1D1F, 0x7D7428, 0xA59B38, 0xC9BE51, 0xE2DA7C });
        egg("creeper", "sand_creeper", SAND);
        egg("creeper", "bog_creeper", new int[] { 0x2B2726, 0x3F5129, 0x566B36, 0x6F8746, 0x8AA25A });
        egg("creeper", "frozen_creeper", ICE);
        egg("creeper", "blooming_creeper", new int[] { 0x33421A, 0x5D7A2C, 0x7A9A3A, 0xE0609E, 0xF7B4D8 });
        egg("creeper", "magma_creeper", new int[] { 0x151211, 0x322A27, 0x5C4C44, 0xD4500E, 0xFFC24A });
        egg("creeper", "sulfur_creeper", new int[] { 0x6B2A2B, 0xA59B38, 0xC9BE51, 0xE2DA7C, 0xF4F0AE });
    }

    private static void egg(String from, String to, int[] palette) throws Exception {
        Sheet sheet = new Sheet(IN + from + "_spawn_egg.png", to.hashCode());
        sheet.spread(palette);
        sheet.save("items/spawn_egg/" + to + ".png");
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
            BufferedImage source = ImageIO.read(new File(file));
            this.image = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int x = 0; x < source.getWidth(); x++) {
                for (int y = 0; y < source.getHeight(); y++) this.image.setRGB(x, y, source.getRGB(x, y));
            }
            this.random = new Random(seed * 7919L);
        }

        Sheet(int width, int height, int seed) {
            this.image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            this.random = new Random(seed * 7919L);
        }

        Sheet glow() {
            return new Sheet(this.image.getWidth(), this.image.getHeight(), 1);
        }

        void save(String name) throws Exception {
            File file = new File(OUT + name);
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
        void palette(int[] colors) {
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

        /** Like {@link #palette}, but smooth: icons have more shades than a palette. */
        void spread(int[] colors) {
            for (int x = 0; x < this.image.getWidth(); x++) {
                for (int y = 0; y < this.image.getHeight(); y++) {
                    if (isEmpty(x, y)) continue;
                    double at = Math.max(0.0, Math.min(0.999, light(this.image.getRGB(x, y)) / 190.0)) * (colors.length - 1);
                    int from = colors[(int) at];
                    int to = colors[(int) at + 1];
                    double part = at - (int) at;
                    int color = 0;
                    for (int shift = 16; shift >= 0; shift -= 8) {
                        color |= (int) ((from >> shift & 255) * (1.0 - part) + (to >> shift & 255) * part) << shift;
                    }
                    set(x, y, color);
                }
            }
        }

        private static int pick(int[] colors, double value) {
            return colors[Math.max(0, Math.min(colors.length - 1, (int) (value * colors.length)))];
        }

        void zombie(int[] skin, int[] shirt, int[] trousers) {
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

        void tint(int color) {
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
                set(at[0], at[1] + 1, BERRY);
                glow.set(at[0], at[1], 0xFFD36B);
                glow.set(at[0], at[1] + 1, BERRY);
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
