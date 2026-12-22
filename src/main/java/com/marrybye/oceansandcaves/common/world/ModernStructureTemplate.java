package com.marrybye.oceansandcaves.common.world;

import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.OceansAndCaves;
import com.marrybye.oceansandcaves.common.block.BlockBubbleColumn;
import com.marrybye.oceansandcaves.common.block.ModBlocks;
import com.marrybye.oceansandcaves.common.block.cave.BlockSpeleothem;
import com.marrybye.oceansandcaves.common.block.cave.CaveBlocks;
import com.marrybye.oceansandcaves.common.fluid.FluidlogManager;

/**
 * Loads official Minecraft 26.4 GZIP structure {@code .nbt} templates from {@code assets/oceansandcaves/structures/}
 * and places them into 1.7.10 chunks with full blockstate rotation, waterlogging, chunk clipping and marker callbacks.
 */
public final class ModernStructureTemplate {

    private static final Map<String, ModernStructureTemplate> CACHE = new ConcurrentHashMap<>();
    private static final Field TAG_LIST_FIELD = resolveTagListField();

    public final int sizeX;
    public final int sizeY;
    public final int sizeZ;
    private final List<List<PaletteState>> palettes;
    private final List<Entry> entries;

    private static Field resolveTagListField() {
        for (String name : new String[] { "tagList", "field_74747_a" }) {
            try {
                Field f = NBTTagList.class.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {}
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private static List<NBTBase> rawList(NBTTagList list) {
        if (list == null || TAG_LIST_FIELD == null) return Collections.emptyList();
        try {
            Object val = TAG_LIST_FIELD.get(list);
            return val instanceof List ? (List<NBTBase>) val : Collections.emptyList();
        } catch (IllegalAccessException e) {
            return Collections.emptyList();
        }
    }

    public interface MarkerHandler {

        void onMarker(World world, Random random, int wx, int wy, int wz, String marker, int rotation);
    }

    private static final class PaletteState {

        final String name;
        final Map<String, String> props;

        PaletteState(String name, Map<String, String> props) {
            this.name = name;
            this.props = props;
        }

        String prop(String key, String def) {
            String v = props.get(key);
            return v == null ? def : v;
        }
    }

    private static final class Entry {

        final int x, y, z;
        final int stateIdx;
        final String marker;

        Entry(int x, int y, int z, int stateIdx, String marker) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.stateIdx = stateIdx;
            this.marker = marker;
        }
    }

    private ModernStructureTemplate(int sizeX, int sizeY, int sizeZ, List<List<PaletteState>> palettes,
        List<Entry> entries) {
        this.sizeX = sizeX;
        this.sizeY = sizeY;
        this.sizeZ = sizeZ;
        this.palettes = palettes;
        this.entries = entries;
    }

    private static List<PaletteState> parsePalette(NBTTagList paletteTag) {
        List<PaletteState> palette = new ArrayList<>(paletteTag.tagCount());
        for (int i = 0; i < paletteTag.tagCount(); i++) {
            NBTTagCompound p = paletteTag.getCompoundTagAt(i);
            // Minecraft 26.4 structure .nbt files use lowercase "id" and "properties" instead of legacy "Name" and
            // "Properties". Support both so modern 26.4 and legacy 1.13-1.21 templates load identically.
            String name = p.hasKey("id", 8) ? p.getString("id") : p.getString("Name");
            Map<String, String> props = new HashMap<>();
            NBTTagCompound propTag = p.hasKey("properties", 10) ? p.getCompoundTag("properties")
                : (p.hasKey("Properties", 10) ? p.getCompoundTag("Properties") : null);
            if (propTag != null) {
                @SuppressWarnings("unchecked")
                java.util.Set<String> keys = propTag.func_150296_c();
                for (String k : keys) {
                    props.put(k, propTag.getString(k));
                }
            }
            palette.add(new PaletteState(name, props));
        }
        return palette;
    }

    public static ModernStructureTemplate load(String resourcePath) {
        ModernStructureTemplate cached = CACHE.get(resourcePath);
        if (cached != null) return cached;

        String fullPath = "/assets/oceansandcaves/structures/" + resourcePath + ".nbt";
        try (InputStream stream = ModernStructureTemplate.class.getResourceAsStream(fullPath)) {
            if (stream == null) {
                OceansAndCaves.LOGGER.warn("Missing structure template: {}", fullPath);
                return null;
            }
            NBTTagCompound root = CompressedStreamTools.readCompressed(stream);
            NBTTagList sizeTag = root.getTagList("size", 3);
            int sx = parseIntTag(sizeTag, 0);
            int sy = parseIntTag(sizeTag, 1);
            int sz = parseIntTag(sizeTag, 2);

            // Official 26.4 templates store either a single "palette" (list of compounds, e.g. underwater_ruin)
            // or "palettes" (list of lists of compounds, e.g. shipwreck wood variants).
            List<List<PaletteState>> palettes = new ArrayList<>();
            if (root.hasKey("palettes", 9)) {
                NBTTagList outer = root.getTagList("palettes", 9);
                for (NBTBase item : rawList(outer)) {
                    if (item instanceof NBTTagList) {
                        List<PaletteState> parsed = parsePalette((NBTTagList) item);
                        if (!parsed.isEmpty()) {
                            palettes.add(parsed);
                        }
                    }
                }
            }
            if (palettes.isEmpty() && root.hasKey("palette", 9)) {
                List<PaletteState> parsed = parsePalette(root.getTagList("palette", 10));
                if (!parsed.isEmpty()) {
                    palettes.add(parsed);
                }
            }
            if (palettes.isEmpty()) {
                OceansAndCaves.LOGGER.warn("Structure template has empty palette: {}", fullPath);
                return null;
            }

            List<PaletteState> firstPalette = palettes.get(0);
            NBTTagList blocksTag = root.getTagList("blocks", 10);
            // The sulfur springs clear the ground they stand on.
            boolean keepAir = resourcePath.startsWith("spring/");
            List<Entry> entries = new ArrayList<>(blocksTag.tagCount());
            for (int i = 0; i < blocksTag.tagCount(); i++) {
                NBTTagCompound b = blocksTag.getCompoundTagAt(i);
                int stateIdx = b.getInteger("state");
                if (stateIdx < 0 || stateIdx >= firstPalette.size()) continue;
                PaletteState state = firstPalette.get(stateIdx);
                if (!keepAir && "minecraft:air".equals(state.name) || "minecraft:structure_void".equals(state.name))
                    continue;

                NBTTagList pos = b.getTagList("pos", 3);
                int bx = parseIntTag(pos, 0);
                int by = parseIntTag(pos, 1);
                int bz = parseIntTag(pos, 2);
                String marker = null;
                if ("minecraft:structure_block".equals(state.name) && b.hasKey("nbt", 10)) {
                    NBTTagCompound nbt = b.getCompoundTag("nbt");
                    if (nbt.hasKey("metadata")) {
                        marker = nbt.getString("metadata");
                    }
                }
                entries.add(new Entry(bx, by, bz, stateIdx, marker));
            }

            ModernStructureTemplate tpl = new ModernStructureTemplate(sx, sy, sz, palettes, entries);
            CACHE.put(resourcePath, tpl);
            return tpl;
        } catch (Throwable t) {
            OceansAndCaves.LOGGER.error("Failed to load structure template: {}", fullPath, t);
            return null;
        }
    }

    private static int parseIntTag(NBTTagList list, int index) {
        List<NBTBase> raw = rawList(list);
        if (index >= 0 && index < raw.size()) {
            NBTBase base = raw.get(index);
            if (base instanceof NBTTagInt) {
                return ((NBTTagInt) base).func_150287_d();
            }
        }
        String s = list.getStringTagAt(index);
        if (s == null || s.isEmpty()) return 0;
        int end = s.length();
        while (end > 0 && !Character.isDigit(s.charAt(end - 1))) end--;
        try {
            return Integer.parseInt(s.substring(0, end));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    public int paletteCount() {
        return palettes.size();
    }

    public int rotatedSizeX(int rot) {
        return (rot & 1) == 0 ? sizeX : sizeZ;
    }

    public int rotatedSizeZ(int rot) {
        return (rot & 1) == 0 ? sizeZ : sizeX;
    }

    /**
     * Places the template clipped strictly to the chunk {@code [minX..maxX] x [minZ..maxZ]}.
     *
     * @param paletteIndex selects one of the template's {@code palettes} (e.g. wood variant in shipwrecks)
     * @param integrity    1.0F keeps all blocks; lower values randomly omit blocks (matching 26.4 BlockRotProcessor)
     * @return true if at least one block was placed inside this chunk
     */
    public boolean placeInChunk(World world, Random random, int originX, int originY, int originZ, int rotation,
        int paletteIndex, int chunkMinX, int chunkMaxX, int chunkMinZ, int chunkMaxZ, float integrity,
        boolean underwater, MarkerHandler markerHandler) {
        if (palettes.isEmpty()) return false;
        List<PaletteState> palette = palettes.get(Math.floorMod(paletteIndex, palettes.size()));
        boolean touched = false;
        int rot = rotation & 3;
        int rMaxX = rotatedSizeX(rot) - 1;
        int rMaxZ = rotatedSizeZ(rot) - 1;

        // Fast bounding-box reject before iterating entries.
        if (originX + rMaxX < chunkMinX || originX > chunkMaxX || originZ + rMaxZ < chunkMinZ || originZ > chunkMaxZ) {
            return false;
        }

        int seaLevel = OceanBlockPlacer.seaLevel(world);
        List<int[]> markerPositions = null;
        List<String> markerNames = null;
        List<int[]> chestPositions = null;
        List<int[]> magmaPositions = null;
        List<int[]> spikePositions = null;

        // Pass 1: place all solid/structure blocks first so marker callbacks always see the completed blocks beneath.
        for (Entry entry : entries) {
            if (entry.stateIdx < 0 || entry.stateIdx >= palette.size()) continue;
            PaletteState state = palette.get(entry.stateIdx);
            int rx;
            int rz;
            switch (rot) {
                case 1: // 90 deg CW
                    rx = (sizeZ - 1) - entry.z;
                    rz = entry.x;
                    break;
                case 2: // 180 deg
                    rx = (sizeX - 1) - entry.x;
                    rz = (sizeZ - 1) - entry.z;
                    break;
                case 3: // 270 deg CW
                    rx = entry.z;
                    rz = (sizeX - 1) - entry.x;
                    break;
                default:
                    rx = entry.x;
                    rz = entry.z;
                    break;
            }

            int wx = originX + rx;
            int wy = originY + entry.y;
            int wz = originZ + rz;
            if (wx < chunkMinX || wx > chunkMaxX || wz < chunkMinZ || wz > chunkMaxZ || wy <= 1 || wy >= 254) {
                continue;
            }

            if (entry.marker != null) {
                if (markerHandler != null) {
                    if (markerPositions == null) {
                        markerPositions = new ArrayList<>();
                        markerNames = new ArrayList<>();
                    }
                    markerPositions.add(new int[] { wx, wy, wz });
                    markerNames.add(entry.marker);
                }
                continue;
            }
            if ("minecraft:structure_block".equals(state.name)) {
                continue;
            }

            if (integrity < 1.0F && random.nextFloat() >= integrity) {
                continue;
            }

            MappedBlock mapped = mapState(state, rot);
            if (mapped == null) continue;

            if (OceanBlockPlacer.setBlockFast(world, wx, wy, wz, mapped.block, mapped.meta)) {
                touched = true;
                if (mapped.block == CaveBlocks.sulfurSpike) {
                    if (spikePositions == null) spikePositions = new ArrayList<>();
                    spikePositions.add(new int[] { wx, wy, wz });
                }
                if ("minecraft:sulfur_spike".equals(state.name) && "true".equals(state.prop("waterlogged", "false"))
                    && FluidlogManager.enabled()) {
                    FluidlogManager.setWaterloggedWorldgen(world, wx, wy, wz);
                }
                if (underwater && wy < seaLevel && FluidlogManager.isFluidloggable(mapped.block)) {
                    FluidlogManager.setWaterloggedWorldgen(world, wx, wy, wz);
                }
                if (underwater && wy < seaLevel - 1 && "minecraft:magma_block".equals(state.name)) {
                    if (magmaPositions == null) magmaPositions = new ArrayList<>();
                    magmaPositions.add(new int[] { wx, wy, wz });
                }
                if (mapped.block == Blocks.chest && markerHandler != null) {
                    if (chestPositions == null) chestPositions = new ArrayList<>();
                    chestPositions.add(new int[] { wx, wy, wz });
                }
            }
        }

        if (spikePositions != null) shapeSpikes(world, spikePositions);

        // Pass 1b: populate bubble columns only after all template blocks are placed, so an overwritten magma
        // cell never leaves a stale column behind. Magma creates a downward (drag down) column in 26.4.
        if (magmaPositions != null) {
            for (int[] mpos : magmaPositions) {
                if (!BlockBubbleColumn.isBubbleDownSource(world.getBlock(mpos[0], mpos[1], mpos[2]))) continue;
                for (int by = mpos[1] + 1; by < seaLevel; by++) {
                    if (!OceanBlockPlacer.isWaterLoaded(world, mpos[0], by, mpos[2])) break;
                    OceanBlockPlacer
                        .setBlockFast(world, mpos[0], by, mpos[2], ModBlocks.bubbleColumn, BlockBubbleColumn.DOWN);
                }
            }
        }

        // Pass 2: run named structure_block markers.
        if (markerPositions != null) {
            for (int i = 0; i < markerPositions.size(); i++) {
                int[] pos = markerPositions.get(i);
                markerHandler.onMarker(world, random, pos[0], pos[1], pos[2], markerNames.get(i), rot);
                touched = true;
            }
        }
        // Pass 3: fill any bare template chests that did not already have a structure_block marker at (x,y,z) or
        // (x,y+1,z).
        if (chestPositions != null) {
            for (int[] cpos : chestPositions) {
                boolean hasMarker = false;
                if (markerPositions != null) {
                    for (int[] mpos : markerPositions) {
                        if (mpos[0] == cpos[0] && mpos[2] == cpos[2]
                            && (mpos[1] == cpos[1] || mpos[1] == cpos[1] + 1)) {
                            hasMarker = true;
                            break;
                        }
                    }
                }
                if (!hasMarker) {
                    markerHandler.onMarker(world, random, cpos[0], cpos[1], cpos[2], "chest", rot);
                    touched = true;
                }
            }
        }
        return touched;
    }

    private static final class MappedBlock {

        final Block block;
        final int meta;

        MappedBlock(Block block, int meta) {
            this.block = block;
            this.meta = meta;
        }
    }

    private static MappedBlock mapState(PaletteState st, int rot) {
        String name = st.name;
        switch (name) {
            // Planks
            case "minecraft:oak_planks":
                return new MappedBlock(Blocks.planks, 0);
            case "minecraft:spruce_planks":
                return new MappedBlock(Blocks.planks, 1);
            case "minecraft:birch_planks":
                return new MappedBlock(Blocks.planks, 2);
            case "minecraft:jungle_planks":
                return new MappedBlock(Blocks.planks, 3);
            case "minecraft:acacia_planks":
                return new MappedBlock(Blocks.planks, 4);
            case "minecraft:dark_oak_planks":
                return new MappedBlock(Blocks.planks, 5);

            // Logs
            case "minecraft:oak_log":
                return new MappedBlock(Blocks.log, 0 | logAxisMeta(st.prop("axis", "y"), rot));
            case "minecraft:spruce_log":
                return new MappedBlock(Blocks.log, 1 | logAxisMeta(st.prop("axis", "y"), rot));
            case "minecraft:birch_log":
                return new MappedBlock(Blocks.log, 2 | logAxisMeta(st.prop("axis", "y"), rot));
            case "minecraft:jungle_log":
                return new MappedBlock(Blocks.log, 3 | logAxisMeta(st.prop("axis", "y"), rot));
            case "minecraft:acacia_log":
                return new MappedBlock(Blocks.log2, 0 | logAxisMeta(st.prop("axis", "y"), rot));
            case "minecraft:dark_oak_log":
                return new MappedBlock(Blocks.log2, 1 | logAxisMeta(st.prop("axis", "y"), rot));

            // Slabs
            case "minecraft:oak_slab":
                return woodSlab(0, st.prop("type", "bottom"));
            case "minecraft:spruce_slab":
                return woodSlab(1, st.prop("type", "bottom"));
            case "minecraft:birch_slab":
                return woodSlab(2, st.prop("type", "bottom"));
            case "minecraft:jungle_slab":
                return woodSlab(3, st.prop("type", "bottom"));
            case "minecraft:acacia_slab":
                return woodSlab(4, st.prop("type", "bottom"));
            case "minecraft:dark_oak_slab":
                return woodSlab(5, st.prop("type", "bottom"));

            // Stairs
            case "minecraft:oak_stairs":
                return new MappedBlock(Blocks.oak_stairs, stairMeta(st, rot));
            case "minecraft:spruce_stairs":
                return new MappedBlock(Blocks.spruce_stairs, stairMeta(st, rot));
            case "minecraft:birch_stairs":
                return new MappedBlock(Blocks.birch_stairs, stairMeta(st, rot));
            case "minecraft:jungle_stairs":
                return new MappedBlock(Blocks.jungle_stairs, stairMeta(st, rot));
            case "minecraft:dark_oak_stairs":
                return new MappedBlock(Blocks.dark_oak_stairs, stairMeta(st, rot));
            case "minecraft:sandstone_stairs":
                return new MappedBlock(Blocks.sandstone_stairs, stairMeta(st, rot));
            case "minecraft:stone_brick_stairs":
                return new MappedBlock(Blocks.stone_brick_stairs, stairMeta(st, rot));

            // Fences & Trapdoors & Doors
            case "minecraft:oak_fence":
            case "minecraft:spruce_fence":
            case "minecraft:birch_fence":
            case "minecraft:jungle_fence":
            case "minecraft:dark_oak_fence":
                return new MappedBlock(Blocks.fence, 0);

            case "minecraft:oak_trapdoor":
            case "minecraft:spruce_trapdoor":
            case "minecraft:birch_trapdoor":
            case "minecraft:jungle_trapdoor":
            case "minecraft:dark_oak_trapdoor":
                return new MappedBlock(Blocks.trapdoor, trapdoorMeta(st, rot));

            case "minecraft:oak_door":
            case "minecraft:spruce_door":
            case "minecraft:birch_door":
            case "minecraft:jungle_door":
            case "minecraft:dark_oak_door":
                return new MappedBlock(Blocks.wooden_door, doorMeta(st, rot));

            // Chest
            case "minecraft:chest":
                return new MappedBlock(Blocks.chest, chestFacingMeta(rotateFacing(st.prop("facing", "north"), rot)));

            // Sulfur springs
            case "minecraft:air":
                return new MappedBlock(Blocks.air, 0);
            case "minecraft:water":
                return new MappedBlock(Blocks.water, 0);
            case "minecraft:stone":
                return new MappedBlock(Blocks.stone, 0);
            case "minecraft:granite": {
                Block stones = cpw.mods.fml.common.registry.GameRegistry.findBlock("etfuturum", "stone");
                return stones != null ? new MappedBlock(stones, 1) : new MappedBlock(Blocks.hardened_clay, 0);
            }
            case "minecraft:tuff":
                return new MappedBlock(CaveBlocks.tuff, 0);
            case "minecraft:sulfur":
                return new MappedBlock(CaveBlocks.sulfur, 0);
            case "minecraft:cinnabar":
                return new MappedBlock(CaveBlocks.cinnabar, 0);
            case "minecraft:potent_sulfur":
                return new MappedBlock(CaveBlocks.potentSulfur, 0);
            case "minecraft:sulfur_spike":
                return new MappedBlock(CaveBlocks.sulfurSpike, BlockSpeleothem.UP);

            // Stone / Ruin / Ocean blocks
            case "minecraft:stone_bricks":
                return new MappedBlock(Blocks.stonebrick, 0);
            case "minecraft:mossy_stone_bricks":
                return new MappedBlock(Blocks.stonebrick, 1);
            case "minecraft:cracked_stone_bricks":
                return new MappedBlock(Blocks.stonebrick, 2);
            case "minecraft:chiseled_stone_bricks":
                return new MappedBlock(Blocks.stonebrick, 3);
            case "minecraft:cobblestone":
                return new MappedBlock(Blocks.cobblestone, 0);
            case "minecraft:mossy_cobblestone":
                return new MappedBlock(Blocks.mossy_cobblestone, 0);
            case "minecraft:bricks":
                return new MappedBlock(Blocks.brick_block, 0);
            case "minecraft:sand":
                return new MappedBlock(Blocks.sand, 0);
            case "minecraft:gravel":
                return new MappedBlock(Blocks.gravel, 0);
            case "minecraft:sandstone":
                return new MappedBlock(Blocks.sandstone, 0);
            case "minecraft:chiseled_sandstone":
                return new MappedBlock(Blocks.sandstone, 1);
            case "minecraft:cut_sandstone":
                return new MappedBlock(Blocks.sandstone, 2);
            case "minecraft:obsidian":
                return new MappedBlock(Blocks.obsidian, 0);
            case "minecraft:prismarine":
                return new MappedBlock(ModBlocks.prismarine, 0);
            case "minecraft:sea_lantern":
                return new MappedBlock(ModBlocks.seaLantern, 0);
            case "minecraft:magma_block": {
                Block magma = com.marrybye.oceansandcaves.common.block.BlockBubbleColumn.getPreferredMagmaBlock();
                return magma != null ? new MappedBlock(magma, 0) : new MappedBlock(Blocks.stonebrick, 0);
            }
            case "minecraft:light_blue_terracotta":
                return new MappedBlock(Blocks.stained_hardened_clay, 3);
            case "minecraft:purple_glazed_terracotta":
                return new MappedBlock(Blocks.stained_hardened_clay, 10);
            case "minecraft:polished_diorite":
                return new MappedBlock(Blocks.stonebrick, 0);
            case "minecraft:polished_granite":
                return new MappedBlock(Blocks.sandstone, 2);
            default:
                return null;
        }
    }

    private static MappedBlock woodSlab(int woodMeta, String type) {
        if ("double".equals(type)) {
            return new MappedBlock(Blocks.double_wooden_slab, woodMeta);
        }
        return new MappedBlock(Blocks.wooden_slab, woodMeta | ("top".equals(type) ? 8 : 0));
    }

    private static int logAxisMeta(String axis, int rot) {
        if ("y".equals(axis)) return 0;
        boolean swap = (rot & 1) != 0;
        if ("x".equals(axis)) return swap ? 8 : 4;
        if ("z".equals(axis)) return swap ? 4 : 8;
        return 0;
    }

    private static String rotateFacing(String facing, int rot) {
        int dir;
        if ("north".equals(facing)) dir = 0;
        else if ("east".equals(facing)) dir = 1;
        else if ("south".equals(facing)) dir = 2;
        else if ("west".equals(facing)) dir = 3;
        else return facing;
        switch ((dir + rot) & 3) {
            case 0:
                return "north";
            case 1:
                return "east";
            case 2:
                return "south";
            default:
                return "west";
        }
    }

    private static int stairMeta(PaletteState st, int rot) {
        String f = rotateFacing(st.prop("facing", "north"), rot);
        int meta;
        if ("east".equals(f)) meta = 0;
        else if ("west".equals(f)) meta = 1;
        else if ("south".equals(f)) meta = 2;
        else meta = 3; // north
        if ("top".equals(st.prop("half", "bottom"))) meta |= 4;
        return meta;
    }

    private static int trapdoorMeta(PaletteState st, int rot) {
        String f = rotateFacing(st.prop("facing", "north"), rot);
        // 1.7.10 BlockTrapDoor: 0=attached S (facing N), 1=attached N (facing S), 2=attached E (facing W), 3=attached W
        // (facing E).
        int meta;
        if ("north".equals(f)) meta = 0;
        else if ("south".equals(f)) meta = 1;
        else if ("west".equals(f)) meta = 2;
        else meta = 3;
        if ("true".equals(st.prop("open", "false"))) meta |= 4;
        if ("top".equals(st.prop("half", "bottom"))) meta |= 8;
        return meta;
    }

    private static int doorMeta(PaletteState st, int rot) {
        if ("upper".equals(st.prop("half", "lower"))) {
            return 8 | ("right".equals(st.prop("hinge", "left")) ? 1 : 0);
        }
        String f = rotateFacing(st.prop("facing", "north"), rot);
        int meta;
        if ("east".equals(f)) meta = 0;
        else if ("south".equals(f)) meta = 1;
        else if ("west".equals(f)) meta = 2;
        else meta = 3;
        if ("true".equals(st.prop("open", "false"))) meta |= 4;
        return meta;
    }

    /** Chest metadata for a marker-created chest at the given template rotation (base facing north). */
    public static int chestMetaForRotation(int rotation) {
        return chestFacingMeta(rotateFacing("north", rotation & 3));
    }

    private static int chestFacingMeta(String facing) {
        if ("north".equals(facing)) return 2;
        if ("south".equals(facing)) return 3;
        if ("west".equals(facing)) return 4;
        return 5; // east
    }

    /**
     * The templates only hold tips. Modern versions fit the shape of every placed block to its neighbours, from the tip
     * downwards.
     */
    private static void shapeSpikes(World world, List<int[]> spikes) {
        spikes.sort((a, b) -> b[1] - a[1]);
        BlockSpeleothem spike = (BlockSpeleothem) CaveBlocks.sulfurSpike;
        for (int[] pos : spikes) {
            if (world.getBlock(pos[0], pos[1], pos[2]) != spike) continue;
            int meta = spike.calculateMeta(world, pos[0], pos[1], pos[2], true, false);
            world.setBlockMetadataWithNotify(pos[0], pos[1], pos[2], meta, 2);
        }
    }
}
