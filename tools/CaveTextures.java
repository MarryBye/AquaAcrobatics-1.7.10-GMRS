import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;

/**
 * Makes the textures of the hot caves and of the sulfur crystal by recolouring Minecraft 26.4 textures; nothing is drawn by hand.
 * Run from the repository root: {@code java tools/CaveTextures.java}
 */
public class CaveTextures {

    private static final String ASSETS = "src/main/resources/assets/oceansandcaves/textures/";

    private interface Recolor {

        double[] apply(double red, double green, double blue);
    }

    public static void main(String[] args) throws Exception {
        Recolor red = (r, g, b) -> new double[] { r * 1.2, g * 0.52, b * 0.4 };
        // Ice is blue where fire is red.
        Recolor ember = (r, g, b) -> new double[] { b * 1.05, g * 0.68, r * 0.3 };
        Recolor scorched = (r, g, b) -> {
            double light = (r + g + b) / 3.0;
            return new double[] { light * 1.22 + 6.0, light * 0.86, light * 0.74 };
        };
        write("tools/texture_input/smooth_basalt.png", ASSETS + "blocks/scorched_stone.png", scorched);
        write(ASSETS + "blocks/dripstone_block.png", ASSETS + "blocks/red_dripstone_block.png", red);
        for (String part : new String[] { "tip", "tip_merge", "frustum", "middle", "base" }) {
            for (String side : new String[] { "up", "down" }) {
                String name = "dripstone_" + side + "_" + part + ".png";
                write(ASSETS + "blocks/pointed_" + name, ASSETS + "blocks/pointed_red_" + name, red);
            }
        }
        write(ASSETS + "items/pointed_dripstone.png", ASSETS + "items/pointed_red_dripstone.png", red);
        write(ASSETS + "blocks/ice_crystal.png", ASSETS + "blocks/ember_crystal.png", ember);
        write(ASSETS + "items/ice_crystal.png", ASSETS + "items/ember_crystal.png", ember);
        Recolor scorchedBricks = (r, g, b) -> {
            double light = ((r + g + b) / 3.0 - 178.0) * 1.1 + 76.0;
            return new double[] { light * 1.22 + 6.0, light * 0.86, light * 0.74 };
        };
        write(ASSETS + "blocks/packed_ice_bricks.png", ASSETS + "blocks/scorched_stone_bricks.png", scorchedBricks);
        write(ASSETS + "blocks/chiseled_packed_ice.png", ASSETS + "blocks/chiseled_scorched_stone.png", scorchedBricks);
        Recolor sulfur = (r, g, b) -> new double[] { g * 1.05, b * 0.95, r * 0.35 };
        write(ASSETS + "blocks/ice_crystal.png", ASSETS + "blocks/sulfur_crystal.png", sulfur);
        write(ASSETS + "items/ice_crystal.png", ASSETS + "items/sulfur_crystal.png", sulfur);
        // A block texture smaller than 16 pixels would lower the mipmap level of every block.
        enlarge("tools/texture_input/bubble_white.png", ASSETS + "blocks/particle/bubble_white.png");
        for (int age = 0; age < 4; age++) {
            write(ASSETS + "blocks/brittle_ice_" + age + ".png", ASSETS + "blocks/brittle_crust_" + age + ".png",
                (r, g, b) -> new double[] { b * 0.72, g * 0.38, r * 0.2, 255.0 });
        }
    }

    private static void enlarge(String from, String to) throws Exception {
        BufferedImage source = ImageIO.read(new File(from));
        BufferedImage result = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < 16; x++) {
            for (int y = 0; y < 16; y++) result.setRGB(x, y, source.getRGB(x / 2, y / 2));
        }
        ImageIO.write(result, "png", new File(to));
    }

    private static void write(String from, String to, Recolor recolor) throws Exception {
        BufferedImage source = ImageIO.read(new File(from));
        BufferedImage result = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < source.getWidth(); x++) {
            for (int y = 0; y < source.getHeight(); y++) {
                int color = source.getRGB(x, y);
                double[] out = recolor.apply(color >> 16 & 255, color >> 8 & 255, color & 255);
                int argb = out.length > 3 ? 255 : color >>> 24;
                for (int i = 0; i < 3; i++) {
                    argb = argb << 8 | (int) Math.max(0, Math.min(255, Math.round(out[i])));
                }
                result.setRGB(x, y, argb);
            }
        }
        ImageIO.write(result, "png", new File(to));
    }
}
