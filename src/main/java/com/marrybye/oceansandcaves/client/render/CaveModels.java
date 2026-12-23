package com.marrybye.oceansandcaves.client.render;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.TextureStitchEvent;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.marrybye.oceansandcaves.OceansAndCaves;
import com.marrybye.oceansandcaves.common.block.ModBlocks;
import com.marrybye.oceansandcaves.common.block.cave.ICaveModel;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Reads the 26.4 JSON block models that 1.7.10 cannot load by itself. Only the parts of the format that the cave
 * blocks use are supported. Resource packs can replace the models and the textures.
 */
@SideOnly(Side.CLIENT)
public final class CaveModels {

    private static final String[] NAMES = { "azalea", "flowering_azalea", "big_dripleaf", "big_dripleaf_partial_tilt",
        "big_dripleaf_full_tilt", "big_dripleaf_stem", "small_dripleaf_bottom", "small_dripleaf_top", "spore_blossom",
        "hanging_roots", "ice_crystal", "ember_crystal", "sulfur_crystal", "cave_vines", "cave_vines_lit",
        "cave_vines_plant", "cave_vines_plant_lit", "frogspawn" };
    private static final String[] THICKNESS = { "tip", "tip_merge", "frustum", "middle", "base" };
    private static final String[] SIDES = { "down", "up", "north", "south", "west", "east" };

    /** Corners of each side in 26.4 {@code FaceInfo} order: 0 takes the lower coordinate and 1 the higher one. */
    private static final int[][][] CORNERS = { { { 0, 0, 1 }, { 0, 0, 0 }, { 1, 0, 0 }, { 1, 0, 1 } },
        { { 0, 1, 0 }, { 0, 1, 1 }, { 1, 1, 1 }, { 1, 1, 0 } }, { { 1, 1, 0 }, { 1, 0, 0 }, { 0, 0, 0 }, { 0, 1, 0 } },
        { { 0, 1, 1 }, { 0, 0, 1 }, { 1, 0, 1 }, { 1, 1, 1 } }, { { 0, 1, 0 }, { 0, 0, 0 }, { 0, 0, 1 }, { 0, 1, 1 } },
        { { 1, 1, 1 }, { 1, 0, 1 }, { 1, 0, 0 }, { 1, 1, 0 } } };

    private static volatile Map<String, Quad[][]> models = new HashMap<>();

    /** One textured face: corner coordinates in blocks and texture coordinates in pixels. */
    static final class Quad {

        final double[] x = new double[4];
        final double[] y = new double[4];
        final double[] z = new double[4];
        final double[] u = new double[4];
        final double[] v = new double[4];
        IIcon icon;
        /** Side of the block that hides this face when it is covered, or -1. */
        int cull = -1;
        float shade;
        float normalX;
        float normalY;
        float normalZ;
    }

    /** Loads the models again whenever the block textures are put together. */
    public static final class Loader {

        @SubscribeEvent
        public void onTextures(TextureStitchEvent.Pre event) {
            if (event.map.getTextureType() == 0) load(event.map);
        }
    }

    private CaveModels() {}

    /** @return the faces of a model turned by the given blockstate rotation, or null */
    static Quad[] get(String name, int rotation) {
        Quad[][] rotations = models.get(name);
        return rotations == null ? null : rotations[rotation & 15];
    }

    private static void load(IIconRegister register) {
        List<String> names = new ArrayList<>();
        for (String name : NAMES) names.add(name);
        for (String thickness : THICKNESS) {
            names.add("pointed_dripstone_up_" + thickness);
            names.add("pointed_dripstone_down_" + thickness);
            names.add("pointed_red_dripstone_up_" + thickness);
            names.add("pointed_red_dripstone_down_" + thickness);
            names.add("icicle_" + thickness);
            names.add("icicle_base_" + thickness);
            names.add("sulfur_spike_up_" + thickness);
            names.add("sulfur_spike_down_" + thickness);
        }
        for (int meta = 0; meta < 12; meta++)
            names.add(((ICaveModel) ModBlocks.turtleEgg).getModel(null, 0, 0, 0, meta));
        Map<String, Quad[][]> loaded = new HashMap<>();
        for (String name : names) {
            try {
                loaded.put(name, bake(name, register));
            } catch (IOException | RuntimeException e) {
                OceansAndCaves.LOGGER.error("Could not load block model {}", name, e);
            }
        }
        models = loaded;
    }

    private static JsonObject read(String name) throws IOException {
        ResourceLocation location = new ResourceLocation(OceansAndCaves.MODID, "models/block/" + name + ".json");
        try (Reader reader = new InputStreamReader(
            Minecraft.getMinecraft()
                .getResourceManager()
                .getResource(location)
                .getInputStream(),
            StandardCharsets.UTF_8)) {
            return new JsonParser().parse(reader)
                .getAsJsonObject();
        }
    }

    private static Quad[][] bake(String name, IIconRegister register) throws IOException {
        Map<String, String> textures = new HashMap<>();
        JsonArray elements = null;
        String next = name;
        while (next != null) {
            JsonObject json = read(next);
            if (json.has("textures")) {
                for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject("textures")
                    .entrySet()) {
                    textures.putIfAbsent(
                        entry.getKey(),
                        entry.getValue()
                            .getAsString());
                }
            }
            if (elements == null && json.has("elements")) elements = json.getAsJsonArray("elements");
            next = json.has("parent") && elements == null ? shortName(
                json.get("parent")
                    .getAsString())
                : null;
        }
        List<Quad> quads = new ArrayList<>();
        if (elements != null) {
            for (JsonElement element : elements) addElement(element.getAsJsonObject(), textures, register, quads);
        }
        Quad[][] rotations = new Quad[16][];
        for (int rotation = 0; rotation < 16; rotation++) {
            rotations[rotation] = new Quad[quads.size()];
            for (int i = 0; i < quads.size(); i++) rotations[rotation][i] = turn(quads.get(i), rotation);
        }
        return rotations;
    }

    /** {@code minecraft:block/name} without the parts that are the same for every model. */
    private static String shortName(String name) {
        return name.substring(name.lastIndexOf('/') + 1);
    }

    private static void addElement(JsonObject element, Map<String, String> textures, IIconRegister register,
        List<Quad> quads) {
        double[] from = numbers(element.getAsJsonArray("from"));
        double[] to = numbers(element.getAsJsonArray("to"));
        boolean shadeUp = element.has("shade_direction_override");
        JsonObject faces = element.getAsJsonObject("faces");
        for (int side = 0; side < 6; side++) {
            if (!faces.has(SIDES[side])) continue;
            JsonObject face = faces.getAsJsonObject(SIDES[side]);
            String texture = face.get("texture")
                .getAsString();
            while (texture.startsWith("#")) texture = textures.get(texture.substring(1));
            double[] uv = face.has("uv") ? numbers(face.getAsJsonArray("uv")) : defaultUv(side, from, to);
            int shift = face.has("rotation") ? face.get("rotation")
                .getAsInt() / 90 : 0;

            Quad quad = new Quad();
            quad.icon = register.registerIcon(OceansAndCaves.MODID + ":" + shortName(texture));
            for (int i = 0; i < 4; i++) {
                double[] point = new double[3];
                for (int axis = 0; axis < 3; axis++) point[axis] = CORNERS[side][i][axis] == 0 ? from[axis] : to[axis];
                if (element.has("rotation")) rotateElement(point, element.getAsJsonObject("rotation"));
                quad.x[i] = point[0] / 16.0D;
                quad.y[i] = point[1] / 16.0D;
                quad.z[i] = point[2] / 16.0D;
                int corner = (i + shift) % 4;
                quad.u[i] = corner == 0 || corner == 1 ? uv[0] : uv[2];
                quad.v[i] = corner == 0 || corner == 3 ? uv[1] : uv[3];
            }
            if (face.has("cullface")) {
                String cull = face.get("cullface")
                    .getAsString();
                for (int i = 0; i < 6; i++) if (SIDES[i].equals(cull)) quad.cull = i;
            }
            quad.shade = shadeUp ? 1.0F : 0.0F;
            quads.add(quad);
        }
    }

    private static double[] numbers(JsonArray array) {
        double[] result = new double[array.size()];
        for (int i = 0; i < result.length; i++) result[i] = array.get(i)
            .getAsDouble();
        return result;
    }

    private static double[] defaultUv(int side, double[] from, double[] to) {
        return switch (side) {
            case 0 -> new double[] { from[0], 16.0D - to[2], to[0], 16.0D - from[2] };
            case 1 -> new double[] { from[0], from[2], to[0], to[2] };
            case 2 -> new double[] { 16.0D - to[0], 16.0D - to[1], 16.0D - from[0], 16.0D - from[1] };
            case 3 -> new double[] { from[0], 16.0D - to[1], to[0], 16.0D - from[1] };
            case 4 -> new double[] { from[2], 16.0D - to[1], to[2], 16.0D - from[1] };
            default -> new double[] { 16.0D - to[2], 16.0D - to[1], 16.0D - from[2], 16.0D - from[1] };
        };
    }

    private static void rotateElement(double[] point, JsonObject rotation) {
        double[] origin = numbers(rotation.getAsJsonArray("origin"));
        double angle = Math.toRadians(
            rotation.get("angle")
                .getAsDouble());
        int axis = rotation.get("axis")
            .getAsString()
            .charAt(0) - 'x';
        double scale = rotation.has("rescale") && rotation.get("rescale")
            .getAsBoolean() ? 1.0D / Math.cos(angle) : 1.0D;
        // The next two axes in cyclic order make the rotation counterclockwise around the third.
        int a = (axis + 1) % 3;
        int b = (axis + 2) % 3;
        double pa = point[a] - origin[a];
        double pb = point[b] - origin[b];
        point[a] = origin[a] + (pa * Math.cos(angle) - pb * Math.sin(angle)) * scale;
        point[b] = origin[b] + (pa * Math.sin(angle) + pb * Math.cos(angle)) * scale;
    }

    /** Turns a face around the middle of the block: first around X, then around Y, both clockwise like 26.4. */
    private static Quad turn(Quad source, int rotation) {
        Quad quad = new Quad();
        quad.icon = source.icon;
        for (int i = 0; i < 4; i++) {
            double[] point = turnPoint(source.x[i] - 0.5D, source.y[i] - 0.5D, source.z[i] - 0.5D, rotation);
            quad.x[i] = point[0] + 0.5D;
            quad.y[i] = point[1] + 0.5D;
            quad.z[i] = point[2] + 0.5D;
            quad.u[i] = source.u[i];
            quad.v[i] = source.v[i];
        }
        if (source.cull >= 0) {
            net.minecraftforge.common.util.ForgeDirection side = net.minecraftforge.common.util.ForgeDirection
                .getOrientation(source.cull);
            double[] out = turnPoint(side.offsetX, side.offsetY, side.offsetZ, rotation);
            quad.cull = sideOf(out[0], out[1], out[2]);
        }
        double ax = quad.x[1] - quad.x[0];
        double ay = quad.y[1] - quad.y[0];
        double az = quad.z[1] - quad.z[0];
        double bx = quad.x[2] - quad.x[0];
        double by = quad.y[2] - quad.y[0];
        double bz = quad.z[2] - quad.z[0];
        double nx = ay * bz - az * by;
        double ny = az * bx - ax * bz;
        double nz = ax * by - ay * bx;
        double length = Math.sqrt(nx * nx + ny * ny + nz * nz);
        quad.normalX = (float) (nx / length);
        quad.normalY = (float) (ny / length);
        quad.normalZ = (float) (nz / length);
        // The sides of vanilla blocks have fixed brightness: bottom, top, north and south, west and east.
        int side = sideOf(nx, ny, nz);
        quad.shade = source.shade > 0.0F ? source.shade : side == 0 ? 0.5F : side == 1 ? 1.0F : side < 4 ? 0.8F : 0.6F;
        return quad;
    }

    private static double[] turnPoint(double x, double y, double z, int rotation) {
        for (int i = 0; i < (rotation & 3); i++) {
            double old = y;
            y = z;
            z = -old;
        }
        for (int i = 0; i < (rotation >> 2 & 3); i++) {
            double old = x;
            x = -z;
            z = old;
        }
        return new double[] { x, y, z };
    }

    private static int sideOf(double x, double y, double z) {
        double ax = Math.abs(x);
        double ay = Math.abs(y);
        double az = Math.abs(z);
        if (ay >= ax && ay >= az) return y < 0.0D ? 0 : 1;
        if (az >= ax) return z < 0.0D ? 2 : 3;
        return x < 0.0D ? 4 : 5;
    }
}
