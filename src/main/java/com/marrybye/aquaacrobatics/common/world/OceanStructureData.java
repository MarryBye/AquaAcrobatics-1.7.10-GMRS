package com.marrybye.aquaacrobatics.common.world;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.storage.MapStorage;

/**
 * Per-world record of generated ocean monuments and buried treasures, so ongoing guardian respawning and treasure map
 * target selection operate on structures that really exist in this save.
 */
public class OceanStructureData extends WorldSavedData {

    public static final String DATA_NAME = "aqua_ocean_structures";

    private final List<int[]> monuments = new ArrayList<>();
    private final List<int[]> buriedTreasures = new ArrayList<>();
    private final List<int[]> claimedTreasureTargets = new ArrayList<>();
    private final Map<Long, Integer> shipwreckAnchors = new LinkedHashMap<>();

    public OceanStructureData(String name) {
        super(name);
    }

    public static OceanStructureData get(World world) {
        if (world == null || world.perWorldStorage == null) {
            return new OceanStructureData(DATA_NAME);
        }
        MapStorage storage = world.perWorldStorage;
        OceanStructureData data = (OceanStructureData) storage.loadData(OceanStructureData.class, DATA_NAME);
        if (data == null) {
            data = new OceanStructureData(DATA_NAME);
            storage.setData(DATA_NAME, data);
        }
        return data;
    }

    public void addMonument(int originX, int baseY, int originZ) {
        for (int[] entry : monuments) {
            if (entry[0] == originX && entry[1] == baseY && entry[2] == originZ) return;
        }
        monuments.add(new int[] { originX, baseY, originZ });
        markDirty();
    }

    public void addBuriedTreasure(int x, int y, int z) {
        for (int[] entry : buriedTreasures) {
            if (entry[0] == x && entry[1] == y && entry[2] == z) return;
        }
        buriedTreasures.add(new int[] { x, y, z });
        markDirty();
    }

    public boolean isTreasureTargetClaimed(int x, int z) {
        for (int[] entry : claimedTreasureTargets) {
            if (entry[0] == x && entry[1] == z) return true;
        }
        return false;
    }

    public void claimTreasureTarget(int x, int z) {
        if (isTreasureTargetClaimed(x, z)) return;
        claimedTreasureTargets.add(new int[] { x, z });
        markDirty();
    }

    public Integer getShipwreckBaseY(long regionKey) {
        return shipwreckAnchors.get(regionKey);
    }

    public void putShipwreckBaseY(long regionKey, int baseY) {
        Integer existing = shipwreckAnchors.get(regionKey);
        if (existing != null && existing.intValue() == baseY) return;
        shipwreckAnchors.put(regionKey, baseY);
        markDirty();
    }

    public int[] findNearestMonument(int blockX, int blockZ, int maxDistBlocks) {
        return findNearest(monuments, blockX, blockZ, maxDistBlocks);
    }

    public int[] findNearestBuriedTreasure(int blockX, int blockZ, int maxDistBlocks) {
        return findNearest(buriedTreasures, blockX, blockZ, maxDistBlocks);
    }

    private static int[] findNearest(List<int[]> entries, int blockX, int blockZ, int maxDistBlocks) {
        long maxSq = (long) maxDistBlocks * (long) maxDistBlocks;
        int[] best = null;
        long bestDist = Long.MAX_VALUE;
        for (int[] entry : entries) {
            long dx = entry[0] - blockX;
            long dz = entry[2] - blockZ;
            long dist = dx * dx + dz * dz;
            if (dist <= maxSq && dist < bestDist) {
                bestDist = dist;
                best = entry;
            }
        }
        return best;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        monuments.clear();
        buriedTreasures.clear();
        claimedTreasureTargets.clear();
        shipwreckAnchors.clear();
        readList(tag.getTagList("monuments", 10), monuments);
        readList(tag.getTagList("buriedTreasures", 10), buriedTreasures);
        readXZList(tag.getTagList("claimedTreasureTargets", 10), claimedTreasureTargets);
        NBTTagList anchors = tag.getTagList("shipwreckAnchors", 10);
        for (int i = 0; i < anchors.tagCount(); i++) {
            NBTTagCompound entry = anchors.getCompoundTagAt(i);
            if (entry.hasKey("key") && entry.hasKey("y")) {
                shipwreckAnchors.put(entry.getLong("key"), entry.getInteger("y"));
            }
        }
    }

    private static void readList(NBTTagList list, List<int[]> out) {
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            out.add(new int[] { entry.getInteger("x"), entry.getInteger("y"), entry.getInteger("z") });
        }
    }

    private static void readXZList(NBTTagList list, List<int[]> out) {
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            out.add(new int[] { entry.getInteger("x"), entry.getInteger("z") });
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        tag.setTag("monuments", writeList(monuments));
        tag.setTag("buriedTreasures", writeList(buriedTreasures));
        tag.setTag("claimedTreasureTargets", writeXZList(claimedTreasureTargets));
        NBTTagList anchors = new NBTTagList();
        for (Map.Entry<Long, Integer> entry : shipwreckAnchors.entrySet()) {
            NBTTagCompound value = new NBTTagCompound();
            value.setLong(
                "key",
                entry.getKey()
                    .longValue());
            value.setInteger(
                "y",
                entry.getValue()
                    .intValue());
            anchors.appendTag(value);
        }
        tag.setTag("shipwreckAnchors", anchors);
    }

    private static NBTTagList writeXZList(List<int[]> entries) {
        NBTTagList list = new NBTTagList();
        for (int[] entry : entries) {
            NBTTagCompound value = new NBTTagCompound();
            value.setInteger("x", entry[0]);
            value.setInteger("z", entry[1]);
            list.appendTag(value);
        }
        return list;
    }

    private static NBTTagList writeList(List<int[]> entries) {
        NBTTagList list = new NBTTagList();
        for (int[] entry : entries) {
            NBTTagCompound value = new NBTTagCompound();
            value.setInteger("x", entry[0]);
            value.setInteger("y", entry[1]);
            value.setInteger("z", entry[2]);
            list.appendTag(value);
        }
        return list;
    }
}
