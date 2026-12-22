package com.marrybye.oceansandcaves.common.item;

import net.minecraft.block.material.MapColor;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemMap;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.Packet;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.storage.MapData;

import com.marrybye.oceansandcaves.common.AquaCreativeTab;
import com.marrybye.oceansandcaves.common.world.AquaBiomes;

/**
 * Buried treasure explorer map. Uses the vanilla filled-map rendering and network sync, with its own localized name
 * (the vanilla map does not have one) and a persistent treasure marker whose position is computed from the target
 * coordinates stored in the stack NBT. The marker is re-applied every server tick so it also survives a save reload,
 * because 1.7.10 MapData does not serialize its decoration list.
 */
public class ItemTreasureMap extends ItemMap {

    public static final String TAG_TARGET_X = "TreasureX";
    public static final String TAG_TARGET_Z = "TreasureZ";
    private static final String MARKER_KEY = "aqua_treasure";
    /** Map icons.png tile used for the buried treasure target. */
    private static final int MARKER_ICON = 4;
    private static final int MAP_SIZE = 128;

    public ItemTreasureMap() {
        setMaxStackSize(1);
        setTextureName("map_filled");
        setUnlocalizedName("oceansandcaves.treasure_map");
        setCreativeTab(AquaCreativeTab.INSTANCE);
    }

    @Override
    public void onUpdate(ItemStack stack, World worldIn, Entity entityIn, int slot, boolean held) {
        super.onUpdate(stack, worldIn, entityIn, slot, held);
        if (!worldIn.isRemote) {
            ensureMarker(stack, worldIn);
        }
    }

    /** Centre of the map grid cell that contains the coordinate, as in 26.4 {@code MapItemSavedData.createFresh}. */
    public static int mapCenter(int coordinate, int scale) {
        int size = MAP_SIZE << scale;
        return Math.floorDiv(coordinate + 64, size) * size + size / 2 - 64;
    }

    /**
     * 26.4 {@code MapItem.renderBiomePreviewMap}: outlines of oceans, rivers and swamps on a map nobody has walked yet.
     * Reads only the biome layers and loads no chunks.
     */
    public static void drawBiomePreview(MapData data, World world) {
        int blocks = 1 << data.scale;
        int startX = data.xCenter - (MAP_SIZE / 2) * blocks;
        int startZ = data.zCenter - (MAP_SIZE / 2) * blocks;
        // The generation layer has one cell per 4 blocks.
        int cells = MAP_SIZE * blocks / 4 + 1;
        BiomeGenBase[] biomes = world.getWorldChunkManager()
            .getBiomesForGeneration(null, startX >> 2, startZ >> 2, cells, cells);
        boolean[] watery = new boolean[MAP_SIZE * MAP_SIZE];
        for (int z = 0; z < MAP_SIZE; z++) {
            for (int x = 0; x < MAP_SIZE; x++) {
                int cellX = (startX + x * blocks >> 2) - (startX >> 2);
                int cellZ = (startZ + z * blocks >> 2) - (startZ >> 2);
                watery[z * MAP_SIZE + x] = isWateryOnMap(biomes[cellZ * cells + cellX]);
            }
        }
        for (int x = 1; x < MAP_SIZE - 1; x++) {
            for (int z = 1; z < MAP_SIZE - 1; z++) {
                int water = 0;
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if ((dx != 0 || dz != 0) && watery[(z + dz) * MAP_SIZE + x + dx]) water++;
                    }
                }
                int color = previewColor(watery[z * MAP_SIZE + x], water, x, z);
                if (color != 0) data.colors[z * MAP_SIZE + x] = (byte) color;
            }
        }
    }

    private static boolean isWateryOnMap(BiomeGenBase biome) {
        return AquaBiomes.isOcean(biome) || AquaBiomes.isRiver(biome)
            || AquaBiomes.isMangroveSwamp(biome)
            || biome == BiomeGenBase.swampland;
    }

    /** Packed map colour: colour index * 4 + shade, where the shades are 0 low, 1 normal, 2 high and 3 lowest. */
    private static int previewColor(boolean isWater, int waterAround, int x, int z) {
        int orange = MapColor.adobeColor.colorIndex * 4;
        int brown = MapColor.brownColor.colorIndex * 4;
        if (!isWater) {
            if (waterAround == 0) return 0;
            return waterAround > 3 ? brown + 1 : brown + 3;
        }
        if (waterAround > 7) {
            if (z % 2 != 0) return 0;
            switch ((x + (int) (MathHelper.sin(z) * 7.0F)) / 8 % 5) {
                case 0:
                case 4:
                    return orange;
                case 1:
                case 3:
                    return orange + 1;
                case 2:
                    return orange + 2;
                default:
                    return orange + 3;
            }
        }
        if (waterAround > 5) return orange + 1;
        return waterAround > 1 ? orange : orange + 3;
    }

    @Override
    public Packet func_150911_c(ItemStack stack, World worldIn, EntityPlayer player) {
        if (!worldIn.isRemote) {
            ensureMarker(stack, worldIn);
        }
        return super.func_150911_c(stack, worldIn, player);
    }

    public static void ensureMarker(ItemStack stack, World world) {
        if (stack == null || !(stack.getItem() instanceof ItemTreasureMap)) return;
        ItemTreasureMap item = (ItemTreasureMap) stack.getItem();
        MapData data = item.getMapData(stack, world);
        ensureMarker(data, stack);
    }

    public static void ensureMarker(MapData data, ItemStack stack) {
        if (data == null || stack == null) return;
        int targetX = data.xCenter;
        int targetZ = data.zCenter;
        NBTTagCompound tag = stack.getTagCompound();
        if (tag != null && tag.hasKey(TAG_TARGET_X) && tag.hasKey(TAG_TARGET_Z)) {
            targetX = tag.getInteger(TAG_TARGET_X);
            targetZ = tag.getInteger(TAG_TARGET_Z);
        }
        int blockPerPixel = 1 << data.scale;
        float relX = (float) (targetX - data.xCenter) / (float) blockPerPixel;
        float relZ = (float) (targetZ - data.zCenter) / (float) blockPerPixel;
        int centerXInt = (int) ((double) (relX * 2.0F) + 0.5D);
        int centerZInt = (int) ((double) (relZ * 2.0F) + 0.5D);
        if (centerXInt < -128) centerXInt = -128;
        if (centerXInt > 126) centerXInt = 126;
        if (centerZInt < -128) centerZInt = -128;
        if (centerZInt > 126) centerZInt = 126;
        byte centerX = (byte) centerXInt;
        byte centerZ = (byte) centerZInt;
        MapData.MapCoord existing = data.playersVisibleOnMap.get(MARKER_KEY);
        if (existing == null || existing.iconSize != (byte) MARKER_ICON
            || existing.centerX != centerX
            || existing.centerZ != centerZ
            || existing.iconRotation != 0) {
            data.playersVisibleOnMap.put(MARKER_KEY, data.new MapCoord((byte) MARKER_ICON, centerX, centerZ, (byte) 0));
        }
    }
}
