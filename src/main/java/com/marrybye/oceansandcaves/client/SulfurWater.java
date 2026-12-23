package com.marrybye.oceansandcaves.client;

import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.WorldEvent;

import com.marrybye.oceansandcaves.common.block.cave.CaveBlocks;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Green water of the sulfur caves. The client of 1.7.10 only knows one biome for a whole column, so the sulfur around
 * the water decides instead of the cave biome. Chunk builders of other mods see no further than two blocks beyond their
 * section; therefore every chunk with sulfur gets a map in advance, which any thread can read.
 */
public final class SulfurWater {

    /** Water colours of the 26.4 biome {@code sulfur_caves}. */
    private static final int COLOR = 0x34BF89;
    private static final int FOG_COLOR = 0x17543C;

    /** Blocks around the sulfur where the water has the full colour, and where the last of it is gone. */
    private static final double FULL = 6.0D;
    private static final double NONE = 13.0D;
    /** How far the colour rises above a floor of sulfur. */
    private static final int MAX_RISE = 56;

    /** A bit for each cube of four blocks: 4 by 4 of them on each of the 64 levels, by chunk. */
    private static final Map<Long, short[]> MAPS = new ConcurrentHashMap<>();
    private static final Set<Long> CHANGED = ConcurrentHashMap.newKeySet();

    // --- colour ------------------------------------------------------------------------------------------------------

    public static int tint(int color, int x, int y, int z) {
        return mix(color, COLOR, share(x, y, z));
    }

    public static int tintFog(int color, int x, int y, int z) {
        return mix(color, FOG_COLOR, share(x, y, z));
    }

    public static boolean isTinted(int x, int y, int z) {
        return share(x, y, z) > 0.0D;
    }

    private static int mix(int from, int to, double share) {
        if (share <= 0.0D) return from;
        int color = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int start = from >> shift & 255;
            color |= (int) Math.round(start + ((to >> shift & 255) - start) * share) << shift;
        }
        return color;
    }

    /** From 0 for ordinary water to 1 for that of the sulfur caves. */
    static double share(int x, int y, int z) {
        if (MAPS.isEmpty() || y < 0 || y > 255) return 0.0D;
        int reach = (int) NONE;
        double nearest = NONE * NONE;
        for (int chunkX = x - reach >> 4; chunkX <= x + reach >> 4; chunkX++) {
            for (int chunkZ = z - reach >> 4; chunkZ <= z + reach >> 4; chunkZ++) {
                short[] map = MAPS.get(key(chunkX, chunkZ));
                if (map == null || map[y >> 2] == 0) continue;
                for (int cell = 0; cell < 16; cell++) {
                    if ((map[y >> 2] >> cell & 1) == 0) continue;
                    double dx = distance(x, (chunkX << 4) + (cell >> 2 << 2));
                    double dz = distance(z, (chunkZ << 4) + ((cell & 3) << 2));
                    nearest = Math.min(nearest, dx * dx + dz * dz);
                }
            }
        }
        if (nearest <= FULL * FULL) return 1.0D;
        return Math.max(0.0D, (NONE - Math.sqrt(nearest)) / (NONE - FULL));
    }

    private static int distance(int position, int cellStart) {
        return position < cellStart ? cellStart - position : Math.max(0, position - cellStart - 3);
    }

    // --- maps --------------------------------------------------------------------------------------------------------

    private static long key(int chunkX, int chunkZ) {
        return (long) chunkX << 32 | chunkZ & 0xFFFFFFFFL;
    }

    private static boolean isSulfur(Block block) {
        return block == CaveBlocks.sulfur || block == CaveBlocks.potentSulfur
            || block == CaveBlocks.sulfurSpike
            || block == CaveBlocks.cinnabar;
    }

    /** Called for every block that changes on the client. */
    public static void onBlockChange(Chunk chunk, Block old, Block now) {
        long key = key(chunk.xPosition, chunk.zPosition);
        if (isSulfur(old) || isSulfur(now) || old.isOpaqueCube() != now.isOpaqueCube() && MAPS.containsKey(key)) {
            CHANGED.add(key);
        }
    }

    /** Builds the map of a chunk whose blocks just arrived. */
    public static void onChunkFilled(Chunk chunk) {
        update(chunk);
    }

    private static void update(Chunk chunk) {
        long key = key(chunk.xPosition, chunk.zPosition);
        short[] map = create(chunk);
        short[] old = map == null ? MAPS.remove(key) : MAPS.put(key, map);
        if (Arrays.equals(old, map)) return;
        int reach = (int) NONE;
        int x = chunk.xPosition << 4;
        int z = chunk.zPosition << 4;
        chunk.worldObj.markBlockRangeForRenderUpdate(x - reach, 0, z - reach, x + 15 + reach, 255, z + 15 + reach);
    }

    /** @return null for a chunk without sulfur */
    static short[] create(Chunk chunk) {
        ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();
        short[] map = null;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int cell = 1 << (x >> 2 << 2 | z >> 2);
                int floor = -1;
                for (int y = 0; y < 256; y++) {
                    ExtendedBlockStorage section = sections[y >> 4];
                    if (section == null) {
                        // Only air: the colour of the floor ends somewhere in here at the latest.
                        floor = -1;
                        y |= 15;
                        continue;
                    }
                    Block block = section.getBlockByExtId(x, y & 15, z);
                    if (isSulfur(block)) floor = y;
                    else if (floor < 0 || y - floor > MAX_RISE || block.isOpaqueCube()) {
                        floor = -1;
                        continue;
                    }
                    if (map == null) map = new short[64];
                    map[y >> 2] |= (short) cell;
                }
            }
        }
        return map;
    }

    // --- events ------------------------------------------------------------------------------------------------------

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || CHANGED.isEmpty()) return;
        World world = Minecraft.getMinecraft().theWorld;
        for (Long key : CHANGED) {
            CHANGED.remove(key);
            if (world == null) continue;
            int chunkX = (int) (key >> 32);
            int chunkZ = key.intValue();
            if (world.getChunkProvider()
                .chunkExists(chunkX, chunkZ)) update(world.getChunkFromChunkCoords(chunkX, chunkZ));
        }
    }

    @SubscribeEvent
    public void onChunkUnload(ChunkEvent.Unload event) {
        if (event.world.isRemote) MAPS.remove(key(event.getChunk().xPosition, event.getChunk().zPosition));
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (!event.world.isRemote) return;
        MAPS.clear();
        CHANGED.clear();
    }
}
