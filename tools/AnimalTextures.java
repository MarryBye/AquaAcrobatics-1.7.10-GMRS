import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import javax.imageio.ImageIO;

/**
 * Makes the textures of the animals for climates, biomes and caves out of the textures in {@code tools/texture_input/animal} (26.4, the bat is
 * from 1.7.10). The models of 1.7.10 have no muzzle, no fur layer and no warm or cold horns, so these parts are painted
 * onto the body. The second look of a climate is a recoloured first one. Run it from the project folder:
 * {@code java tools/AnimalTextures.java}.
 */
public class AnimalTextures {

    private static final String IN = "tools/texture_input/animal/";
    private static final String OUT = "src/main/resources/assets/oceansandcaves/textures/entity/";

    /** Decides by hue in degrees, saturation and brightness which pixels get new colours. */
    private interface Pick {

        boolean test(float hue, float saturation, float brightness);
    }

    public static void main(String[] args) throws Exception {
        cows();
        pigs();
        chickens();
        sheep();
        wolves();
        squid();
        bats();
        turtles();
        frogs();
        tadpoles();
    }

    /** Something that lies on the skin of an animal of a biome or a cave. */
    private enum Marks {
        NONE,
        SPECKS,
        PATCHES,
        VINES,
        LAYERS,
        CRACKS
    }

    private record Place(String name, Marks marks, int[] markColors, int... colors) {}

    private static final Place[] PLACES = {
        new Place("desert", Marks.SPECKS, new int[] { 0x8C6F3E, 0xF1E2B8 }, 0x7A5A2E, 0xA37D45, 0xC9A466, 0xE6CB93),
        new Place("desert_2", Marks.NONE, null, 0x7A3F1C, 0xA65C2C, 0xCB8148, 0xE6AD76),
        new Place("swamp", Marks.PATCHES, new int[] { 0x3A3433, 0x4A4240 }, 0x2B351D, 0x46562F, 0x647646, 0x86965F),
        new Place("swamp_2", Marks.PATCHES, new int[] { 0x475C22, 0x5D7A2C }, 0x2B2620, 0x443C30, 0x5F5541, 0x7C7056),
        new Place("jungle", Marks.VINES, new int[] { 0x1B3512, 0x2A4F1A }, 0x205A24, 0x358033, 0x55A544, 0x84CB62),
        new Place("jungle_2", Marks.SPECKS, new int[] { 0xE8D040, 0xF08A2A }, 0x0F3B3A, 0x16605A, 0x2A8C78, 0x55B89A),
        new Place("mesa", Marks.LAYERS, new int[] { 0xD6B5A2, 0x74301F, 0xC08A2C }, 0x5A2C1B, 0x8A4A2F, 0xB67250,
            0xD9A07A),
        new Place("mesa_2", Marks.LAYERS, new int[] { 0x43291C, 0xE0AC6E }, 0x6B3A1E, 0x935628, 0xBC7A38, 0xDFA45C),
        new Place("lush", Marks.SPECKS, new int[] { 0xF08CC0, 0xFFB12E }, 0x3B5020, 0x5D7A2C, 0x82A43E, 0xAECB64),
        new Place("lush_2", Marks.PATCHES, new int[] { 0x475C22, 0x5D7A2C, 0x7A9A3A }, 0x5B3348, 0x8C5070, 0xC27A9C,
            0xEDB4CF),
        new Place("hot", Marks.CRACKS, new int[] { 0xD4500E, 0xF5821F, 0xFFC24A }, 0x151211, 0x2A2320, 0x463A35,
            0x62524A),
        new Place("hot_2", Marks.PATCHES, new int[] { 0x221D1B, 0x322A27 }, 0x3A0E08, 0x6E1C0E, 0xA83A18, 0xDB6A28),
        new Place("sulfur", Marks.PATCHES, new int[] { 0x8E3B3A, 0xAF5450 }, 0x7D7428, 0xA59B38, 0xCFC457, 0xF0E89A),
        new Place("sulfur_2", Marks.PATCHES, new int[] { 0xC9BE51, 0xE2DA7C }, 0x4A1D1F, 0x75302F, 0xA14C46, 0xC97A6C),
        new Place("dripstone", Marks.LAYERS, new int[] { 0x5E4A3E, 0xBFA28A }, 0x3E3027, 0x5E4A3E, 0x866D5C, 0xB0957F),
        new Place("dripstone_2", Marks.SPECKS, new int[] { 0x4A4A48, 0xD8D5CC }, 0x4A4A48, 0x6E6D69, 0x96948E,
            0xC2BFB6) };

    /** Without the caves, where neither squid nor turtles live. */
    private static final Place[] SURFACE = Arrays.copyOf(PLACES, 8);

    /** Draws the marks of a place over the pixels that belong to the skin. */
    private static void mark(BufferedImage image, List<int[]> skin, Place place, int seed) {
        Random random = new Random((place.name.hashCode() + seed) * 7919L);
        boolean[][] free = new boolean[image.getWidth()][image.getHeight()];
        for (int[] at : skin) free[at[0]][at[1]] = true;
        int[] colors = place.markColors;
        switch (place.marks) {
            case NONE -> {}
            case SPECKS -> {
                for (int i = 0; i < skin.size() / 14; i++) {
                    int[] at = skin.get(random.nextInt(skin.size()));
                    image.setRGB(at[0], at[1], 0xFF000000 | colors[random.nextInt(colors.length)]);
                }
            }
            case PATCHES -> {
                double[][] noise = new double[image.getWidth() / 4 + 2][image.getHeight() / 4 + 2];
                for (double[] row : noise) for (int i = 0; i < row.length; i++) row[i] = random.nextDouble();
                for (int[] at : skin) {
                    double fx = at[0] % 4 / 4.0;
                    double fy = at[1] % 4 / 4.0;
                    int x = at[0] / 4;
                    int y = at[1] / 4;
                    double value = (noise[x][y] * (1 - fx) + noise[x + 1][y] * fx) * (1 - fy)
                        + (noise[x][y + 1] * (1 - fx) + noise[x + 1][y + 1] * fx) * fy;
                    if (value > 0.62) image.setRGB(at[0], at[1], 0xFF000000 | colors[random.nextInt(colors.length)]);
                }
            }
            case LAYERS -> {
                for (int[] at : skin) {
                    int layer = (at[1] + (at[0] % 7 == 3 ? 1 : 0)) % (3 * colors.length);
                    if (layer % 3 == 0) {
                        image.setRGB(at[0], at[1], 0xFF000000 | mix(image.getRGB(at[0], at[1]), colors[layer / 3], 0.7));
                    }
                }
            }
            case VINES, CRACKS -> {
                for (int i = 0; i < Math.max(3, skin.size() / 45); i++) {
                    int[] at = skin.get(random.nextInt(skin.size()));
                    int x = at[0];
                    int y = at[1];
                    int length = place.marks == Marks.VINES ? 5 + random.nextInt(6) : 3 + random.nextInt(4);
                    for (int step = 0; step < length; step++) {
                        if (x < 0 || y >= image.getHeight() || x >= image.getWidth() || !free[x][y]) break;
                        image.setRGB(x, y, 0xFF000000 | colors[random.nextInt(colors.length)]);
                        if (random.nextInt(4) > 0) y++;
                        else x += random.nextBoolean() ? 1 : -1;
                    }
                }
            }
        }
    }

    private static int mix(int below, int above, double part) {
        return blend(new int[] { below & 0xFFFFFF, above }, part);
    }

    /** Only the green parts; the shell of the grown turtle carries the marks. */
    private static void turtles() throws Exception {
        save(read("turtle"), "turtle/turtle");
        save(read("turtle_baby"), "turtle/turtle_baby");
        List<Place> looks = new ArrayList<>(List.of(SURFACE));
        looks.add(new Place("temperate", Marks.NONE, null, 0x1F4A46, 0x2F7066, 0x4C9A84, 0x7CC4A4));
        looks.add(new Place("cold", Marks.NONE, null, 0x2F4A63, 0x4F7391, 0x86A8C2, 0xC3D9E6));
        looks.add(new Place("cold_2", Marks.SPECKS, new int[] { 0xE8F2F7 }, 0x20262F, 0x343E4B, 0x4F5C6C, 0x73828F));
        looks.add(new Place("warm", Marks.NONE, null, 0x6B4A16, 0x977022, 0xC29A38, 0xE4C868));
        looks.add(new Place("warm_2", Marks.NONE, null, 0x4A2412, 0x7C3F1E, 0xB0622F, 0xDB9858));
        for (Place look : looks) {
            BufferedImage image = read("turtle");
            Pick green = (h, s, b) -> h > 75 && h < 175 && s > 0.3F;
            recolor(image, 0, 0, 128, 37, green, look.colors);
            mark(image, recolor(image, 0, 37, 128, 27, green, look.colors), look, 1);
            save(image, "turtle/turtle_" + look.name);
            BufferedImage baby = read("turtle_baby");
            recolor(baby, 0, 0, 16, 16, green, look.colors);
            save(baby, "turtle/turtle_baby_" + look.name);
        }
    }

    /** 26.4 has an orange, a white and a green frog. The orange one lives in its swamps, the white one in mangroves. */
    private static void frogs() throws Exception {
        save(read("frog_temperate"), "frog/frog");
        save(read("frog_temperate"), "frog/frog_swamp");
        save(read("frog_cold"), "frog/frog_cold");
        save(read("frog_warm"), "frog/frog_warm");
        List<Place> looks = new ArrayList<>(List.of(PLACES));
        looks.removeIf(place -> place.name.equals("swamp"));
        looks.add(new Place("temperate", Marks.NONE, null, 0x4A3A1E, 0x735C30, 0x9E8248, 0xC7AB6C));
        looks.add(new Place("cold_2", Marks.NONE, null, 0x2B4A52, 0x44707A, 0x699BA4, 0x9CC8CC));
        looks.add(new Place("warm_2", Marks.SPECKS, new int[] { 0x3A3A34, 0x55554C }, 0x7A7A66, 0x9C9C86, 0xBDBDA6,
            0xDCDCC8));
        for (Place look : looks) {
            BufferedImage image = read("frog_cold");
            Place marks = look.name.equals("swamp_2")
                ? new Place("swamp_2", Marks.PATCHES, new int[] { 0x3A4A22, 0x4B5E2C }, 0x3B4520, 0x5C6A32, 0x808E4A,
                    0xA6B26A)
                : look;
            mark(image, recolor(image, 0, 0, 48, 48, (h, s, b) -> h > 60 && h < 140, marks.colors), marks, 2);
            save(image, "frog/frog_" + look.name);
        }
    }

    /** Too small for marks. */
    private static void tadpoles() throws Exception {
        save(read("tadpole"), "tadpole/tadpole");
        List<Place> looks = new ArrayList<>(List.of(PLACES));
        looks.add(new Place("temperate", Marks.NONE, null, 0x33291A, 0x54432B, 0x755F3F));
        looks.add(new Place("cold", Marks.NONE, null, 0x25331A, 0x3C522A, 0x56733D));
        looks.add(new Place("cold_2", Marks.NONE, null, 0x24383E, 0x3A5860, 0x557B84));
        looks.add(new Place("warm", Marks.NONE, null, 0x55554C, 0x7A7A6C, 0xA0A090));
        looks.add(new Place("warm_2", Marks.NONE, null, 0x3A3A34, 0x5C5C52, 0x828274));
        for (Place look : looks) {
            BufferedImage image = read("tadpole");
            recolor(image, 0, 0, 16, 16, (h, s, b) -> b > 0.12F, look.colors);
            save(image, "tadpole/tadpole_" + look.name);
        }
    }

    private static void cows() throws Exception {
        BufferedImage temperate = cow("temperate", 2);
        BufferedImage cold = cow("cold", 10);
        BufferedImage warm = cow("warm", 2);
        // Fur of the cold cow lies half a pixel over the body.
        cover(cold, read("cow_cold"), 20, 32, 18, 4, 44, 28);
        recolor(temperate, 0, 0, 64, 32, (h, s, b) -> s > 0.2F && b < 0.35F, 0x4E2A14, 0x6B3C1C, 0x885227, 0xA06536);
        save(temperate, "cow/cow_temperate");
        save(cold, "cow/cow_cold");
        recolor(cold, 0, 0, 64, 32, (h, s, b) -> s > 0.38F, 0x2B2A2E, 0x45444B, 0x605F68, 0x7F7E88, 0xA5A4AE);
        save(cold, "cow/cow_cold_2");
        save(warm, "cow/cow_warm");
        recolor(warm, 0, 0, 64, 32, (h, s, b) -> s > 0.48F, 0x7D603D, 0xA07E52, 0xBF9E6E, 0xDABF92);
        save(warm, "cow/cow_warm_2");
    }

    /** The upper half of the texture is that of 1.7.10; muzzle and horns are painted on. */
    private static BufferedImage cow(String climate, int muzzleX) throws Exception {
        BufferedImage source = read("cow_" + climate);
        BufferedImage image = crop(source);
        cover(image, source, muzzleX, 34, 7, 11, 6, 3);
        BufferedImage horns = read("cow_temperate");
        for (int x = 22; x < 26; x++) for (int y = 0; y < 4; y++) image.setRGB(x, y, horns.getRGB(x, y));
        return image;
    }

    private static void pigs() throws Exception {
        BufferedImage temperate = crop(read("pig_temperate"));
        BufferedImage face = crop(temperate);
        patches(temperate, 28, 8, 36, 24, 0.56, 3, 0x33292C, 0x43373B, 0x54474B);
        patches(temperate, 0, 0, 32, 16, 0.6, 4, 0x33292C, 0x43373B, 0x54474B);
        cover(temperate, face, 8, 8, 8, 8, 8, 8);
        save(temperate, "pig/pig_temperate");
        BufferedImage cold = crop(read("pig_cold"));
        cover(cold, read("pig_cold"), 28, 32, 28, 8, 36, 24);
        save(cold, "pig/pig_cold");
        recolor(cold, 0, 0, 64, 32, (h, s, b) -> h > 15 && h < 60 && s > 0.15F, 0x2E2724, 0x473C37, 0x62544C, 0x85766A);
        save(cold, "pig/pig_cold_2");
        BufferedImage warm = crop(read("pig_warm"));
        save(warm, "pig/pig_warm");
        recolor(warm, 0, 0, 64, 32, (h, s, b) -> h > 12 && h < 60 && s > 0.4F, 0x231815, 0x3A2923, 0x523C33, 0x6E5446);
        save(warm, "pig/pig_warm_2");
    }

    private static void chickens() throws Exception {
        BufferedImage temperate = read("chicken_temperate");
        feathers(temperate, (h, s, b) -> s < 0.2F && b > 0.4F, 0x6B3A1C, 0x8C5429, 0xAC7040, 0xC99560);
        save(temperate, "chicken/chicken_temperate");
        BufferedImage cold = read("chicken_cold");
        save(cold, "chicken/chicken_cold");
        feathers(cold, (h, s, b) -> s < 0.5F && b > 0.15F, 0x8FA3B5, 0xB3C4D2, 0xD3DFE8, 0xF4F8FB);
        save(cold, "chicken/chicken_cold_2");
        BufferedImage warm = read("chicken_warm");
        save(warm, "chicken/chicken_warm");
        feathers(warm, (h, s, b) -> h > 15 && s > 0.2F, 0x1E2B28, 0x33483F, 0x7E3518, 0xC05C26);
        save(warm, "chicken/chicken_warm_2");
    }

    /** Head, body and wings without beak, wattle and legs. */
    private static void feathers(BufferedImage image, Pick pick, int... colors) {
        recolor(image, 0, 0, 14, 9, pick, colors);
        recolor(image, 0, 9, 38, 14, pick, colors);
    }

    /** Only the skin differs: the wool has the colour of its dye. */
    private static void sheep() throws Exception {
        sheep("temperate", 0x1F1C1B, 0x2F2B29, 0x403B38);
        sheep("cold", 0x5E626D, 0x7A7E8A, 0x9A9EA9);
        sheep("cold_2", 0x35251D, 0x4C362B, 0x644A3C);
        sheep("warm", 0x7C4322, 0x9C5A31, 0xBA7646);
        BufferedImage spotted = sheep("warm_2", 0xB79A74, 0xCFB48E, 0xE3CDAB);
        patches(spotted, 8, 8, 8, 8, 0.62, 7, 0x6B4A33, 0x7E5A40);
        patches(spotted, 0, 22, 16, 8, 0.6, 8, 0x6B4A33, 0x7E5A40);
        BufferedImage eyes = read("sheep");
        cover(spotted, eyes, 8, 10, 8, 10, 8, 1);
        save(spotted, "sheep/sheep_warm_2");
    }

    private static BufferedImage sheep(String name, int... skin) throws Exception {
        BufferedImage image = read("sheep");
        recolor(image, 0, 0, 64, 32, (h, s, b) -> s > 0.14F, skin);
        save(image, "sheep/sheep_" + name);
        return image;
    }

    /** 26.4 has wolves for every climate, with their tame and angry faces. */
    private static void wolves() throws Exception {
        String[][] looks = { { "woods", "temperate" }, { "snowy", "cold" }, { "ashen", "cold_2" }, { "rusty", "warm" },
            { "spotted", "warm_2" } };
        for (String[] look : looks) {
            for (String mood : new String[] { "", "_tame", "_angry" }) {
                File target = new File(OUT + "wolf/wolf_" + look[1] + mood + ".png");
                target.getParentFile()
                    .mkdirs();
                Files.copy(
                    new File(IN + "wolf_" + look[0] + mood + ".png").toPath(),
                    target.toPath(),
                    StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    private static void squid() throws Exception {
        squid("temperate", 0x221A33, 0x3A2E55, 0x5A4A7C, 0x8172A3);
        squid("cold", 0x3D6377, 0x6592A6, 0x94BCCB, 0xC6E0E8);
        squid("cold_2", 0x141B26, 0x232F40, 0x38485C, 0x586B80);
        squid("warm", 0x5A1D16, 0x8C3423, 0xBD5636, 0xE08A60);
        squid("warm_2", 0x4A3A14, 0x7C6322, 0xAE9040, 0xDCC27A);
        for (Place place : SURFACE) {
            BufferedImage image = read("squid");
            mark(image, recolor(image, 0, 0, 64, 32, SQUID_SKIN, place.colors), place, 3);
            save(image, "squid/squid_" + place.name);
        }
    }

    private static final Pick SQUID_SKIN = (h, s, b) -> h > 180 && h < 250 && s > 0.1F;
    private static final Pick BAT_FUR = (h, s, b) -> s > 0.2F && b > 0.08F;

    private static void squid(String name, int... colors) throws Exception {
        BufferedImage image = read("squid");
        recolor(image, 0, 0, 64, 32, SQUID_SKIN, colors);
        save(image, "squid/squid_" + name);
    }

    private static void bats() throws Exception {
        bat("temperate", 0x2B1510, 0x4A2519, 0x6E3A27, 0x935640);
        bat("cold", 0x6F7680, 0x969EA8, 0xBEC5CC, 0xE8ECEF);
        bat("cold_2", 0x151A22, 0x262E3A, 0x3B4656, 0x5B6879);
        bat("warm", 0x5A2C0C, 0x8A4A16, 0xB86C24, 0xDC9444);
        bat("warm_2", 0x5C4A33, 0x85704F, 0xAE9770, 0xD3BF98);
        for (Place place : PLACES) {
            BufferedImage image = read("bat");
            mark(image, recolor(image, 0, 0, 64, 64, BAT_FUR, place.colors), place, 4);
            save(image, "bat/bat_" + place.name);
        }
    }

    private static void bat(String name, int... colors) throws Exception {
        BufferedImage image = read("bat");
        recolor(image, 0, 0, 64, 64, BAT_FUR, colors);
        save(image, "bat/bat_" + name);
    }

    // --- drawing -----------------------------------------------------------------------------------------------------

    private static BufferedImage read(String name) throws Exception {
        BufferedImage source = ImageIO.read(new File(IN + name + ".png"));
        BufferedImage image = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < image.getWidth(); x++) {
            for (int y = 0; y < image.getHeight(); y++) image.setRGB(x, y, source.getRGB(x, y));
        }
        return image;
    }

    private static void save(BufferedImage image, String name) throws Exception {
        File file = new File(OUT + name + ".png");
        file.getParentFile()
            .mkdirs();
        ImageIO.write(image, "png", file);
    }

    private static BufferedImage crop(BufferedImage source) {
        BufferedImage image = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < 64; x++) for (int y = 0; y < 32; y++) image.setRGB(x, y, source.getRGB(x, y));
        return image;
    }

    private static boolean isEmpty(int color) {
        return color >>> 24 < 128;
    }

    private static void cover(BufferedImage image, BufferedImage source, int fromX, int fromY, int toX, int toY,
        int width, int height) {
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (toX + x >= image.getWidth() || toY + y >= image.getHeight()) continue;
                int color = source.getRGB(fromX + x, fromY + y);
                if (!isEmpty(color)) image.setRGB(toX + x, toY + y, color);
            }
        }
    }

    private static double light(int color) {
        return (color >> 16 & 255) * 0.3 + (color >> 8 & 255) * 0.59 + (color & 255) * 0.11;
    }

    /** Gives the picked pixels the colours of a palette in the order of their brightness, with smooth steps. */
    private static List<int[]> recolor(BufferedImage image, int left, int top, int width, int height, Pick pick,
        int... colors) {
        List<int[]> picked = new ArrayList<>();
        List<Double> lights = new ArrayList<>();
        for (int x = left; x < left + width; x++) {
            for (int y = top; y < top + height; y++) {
                int color = image.getRGB(x, y);
                if (isEmpty(color)) continue;
                float[] hsb = Color.RGBtoHSB(color >> 16 & 255, color >> 8 & 255, color & 255, null);
                if (!pick.test(hsb[0] * 360.0F, hsb[1], hsb[2])) continue;
                picked.add(new int[] { x, y });
                lights.add(light(color));
            }
        }
        if (picked.isEmpty()) throw new IllegalStateException("Nothing to recolour");
        List<Double> sorted = new ArrayList<>(lights);
        Collections.sort(sorted);
        double low = sorted.get(sorted.size() / 33);
        double high = sorted.get(sorted.size() - 1 - sorted.size() / 33);
        for (int i = 0; i < picked.size(); i++) {
            double value = (lights.get(i) - low) / Math.max(1.0, high - low);
            image.setRGB(picked.get(i)[0], picked.get(i)[1], 0xFF000000 | blend(colors, value));
        }
        return picked;
    }

    private static int blend(int[] colors, double value) {
        double at = Math.max(0.0, Math.min(1.0, value)) * (colors.length - 1);
        int index = Math.min(colors.length - 2, (int) at);
        double part = at - index;
        int result = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            double mixed = (colors[index] >> shift & 255) * (1 - part) + (colors[index + 1] >> shift & 255) * part;
            result |= (int) Math.round(mixed) << shift;
        }
        return result;
    }

    /** Patches from smooth noise with cells of four pixels. */
    private static void patches(BufferedImage image, int left, int top, int width, int height, double cover, int seed,
        int... colors) {
        Random random = new Random(seed * 7919L);
        double[][] noise = new double[width / 4 + 2][height / 4 + 2];
        for (double[] row : noise) for (int i = 0; i < row.length; i++) row[i] = random.nextDouble();
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (isEmpty(image.getRGB(left + x, top + y))) continue;
                double fx = x % 4 / 4.0;
                double fy = y % 4 / 4.0;
                double value = (noise[x / 4][y / 4] * (1 - fx) + noise[x / 4 + 1][y / 4] * fx) * (1 - fy)
                    + (noise[x / 4][y / 4 + 1] * (1 - fx) + noise[x / 4 + 1][y / 4 + 1] * fx) * fy;
                if (value > cover) image.setRGB(left + x, top + y, 0xFF000000 | colors[random.nextInt(colors.length)]);
            }
        }
    }
}
