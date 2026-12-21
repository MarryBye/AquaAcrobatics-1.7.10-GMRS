package com.marrybye.aquaacrobatics.common.item;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemMap;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.Packet;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapData;

import com.marrybye.aquaacrobatics.common.AquaCreativeTab;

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

    public ItemTreasureMap() {
        setMaxStackSize(1);
        setTextureName("map_filled");
        setUnlocalizedName("aquaacrobatics.treasure_map");
        setCreativeTab(AquaCreativeTab.INSTANCE);
    }

    @Override
    public void onUpdate(ItemStack stack, World worldIn, Entity entityIn, int slot, boolean held) {
        super.onUpdate(stack, worldIn, entityIn, slot, held);
        if (!worldIn.isRemote) {
            ensureMarker(stack, worldIn);
        }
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
