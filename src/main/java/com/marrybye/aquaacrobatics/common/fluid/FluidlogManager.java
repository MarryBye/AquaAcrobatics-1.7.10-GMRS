package com.marrybye.aquaacrobatics.common.fluid;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

import net.minecraft.block.Block;
import net.minecraft.block.BlockAnvil;
import net.minecraft.block.BlockBasePressurePlate;
import net.minecraft.block.BlockBush;
import net.minecraft.block.BlockButton;
import net.minecraft.block.BlockCactus;
import net.minecraft.block.BlockCake;
import net.minecraft.block.BlockCarpet;
import net.minecraft.block.BlockCauldron;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockDragonEgg;
import net.minecraft.block.BlockEnchantmentTable;
import net.minecraft.block.BlockEndPortalFrame;
import net.minecraft.block.BlockEnderChest;
import net.minecraft.block.BlockFarmland;
import net.minecraft.block.BlockFence;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockFire;
import net.minecraft.block.BlockLadder;
import net.minecraft.block.BlockLeavesBase;
import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockLilyPad;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.BlockPane;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.block.BlockPistonExtension;
import net.minecraft.block.BlockPistonMoving;
import net.minecraft.block.BlockPortal;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.BlockRedstoneWire;
import net.minecraft.block.BlockReed;
import net.minecraft.block.BlockSign;
import net.minecraft.block.BlockSkull;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockSnow;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.BlockTorch;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.BlockTripWire;
import net.minecraft.block.BlockTripWireHook;
import net.minecraft.block.BlockVine;
import net.minecraft.block.BlockWall;
import net.minecraft.block.BlockWeb;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;

import com.marrybye.aquaacrobatics.config.ConfigHandler;
import com.marrybye.aquaacrobatics.network.NetworkHandler;
import com.marrybye.aquaacrobatics.network.message.PacketFluidlog;

public final class FluidlogManager {

    private static final String DATA_NAME = "aqua_fluidlog";
    private static final Map<Integer, FluidlogData> CLIENT_DATA = new ConcurrentHashMap<>();
    private static final Set<String> EXTRA_BLOCKS = ConcurrentHashMap.newKeySet();
    private static final Map<Block, Boolean> FLUIDLOGGABLE_CACHE = new ConcurrentHashMap<>();
    private static final Queue<ClientUpdate> CLIENT_UPDATES = new ConcurrentLinkedQueue<>();
    /** Pending flow ticks per dimension, keyed by block key. */
    private static final Map<Integer, Map<Long, Long>> SCHEDULED_TICKS = new ConcurrentHashMap<>();
    private static final java.util.Map<World, FluidlogData> SERVER_CACHE = java.util.Collections
        .synchronizedMap(new java.util.WeakHashMap<>());
    private static volatile World lastServerWorld;
    private static volatile FluidlogData lastServerData;
    private static volatile World lastClientWorld;
    private static volatile int lastClientDim = Integer.MIN_VALUE;
    private static volatile FluidlogData lastClientData;
    private static volatile boolean extrasParsed;

    private FluidlogManager() {}

    public static void init() {}

    public static void resetExtras() {
        extrasParsed = false;
        EXTRA_BLOCKS.clear();
        FLUIDLOGGABLE_CACHE.clear();
    }

    public static boolean enabled() {
        return ConfigHandler.fluidlogConfig == null || ConfigHandler.fluidlogConfig.enabled;
    }

    public static FluidlogData getData(World world) {
        if (world.isRemote) {
            int dimId = world.provider != null ? world.provider.dimensionId : 0;
            if (world == lastClientWorld && dimId == lastClientDim) {
                FluidlogData cached = lastClientData;
                if (cached != null) return cached;
            }
            if (world != lastClientWorld) {
                synchronized (FluidlogManager.class) {
                    if (world != lastClientWorld) {
                        CLIENT_DATA.clear();
                        lastClientWorld = world;
                        lastClientDim = Integer.MIN_VALUE;
                        lastClientData = null;
                    }
                }
            }
            FluidlogData data = CLIENT_DATA.computeIfAbsent(dimId, id -> new FluidlogData(DATA_NAME));
            lastClientDim = dimId;
            lastClientData = data;
            return data;
        }
        if (world == lastServerWorld) {
            FluidlogData cached = lastServerData;
            if (cached != null) return cached;
        }
        FluidlogData cached = SERVER_CACHE.get(world);
        if (cached != null) {
            lastServerWorld = world;
            lastServerData = cached;
            return cached;
        }
        MapStorage storage = world.perWorldStorage;
        if (storage == null) {
            return new FluidlogData(DATA_NAME);
        }
        FluidlogData data = (FluidlogData) storage.loadData(FluidlogData.class, DATA_NAME);
        if (data == null) {
            data = new FluidlogData(DATA_NAME);
            storage.setData(DATA_NAME, data);
        }
        SERVER_CACHE.put(world, data);
        lastServerWorld = world;
        lastServerData = data;
        return data;
    }

    public static boolean isWaterlogged(World world, int x, int y, int z) {
        return enabled() && getData(world).contains(FluidlogData.key(x, y, z));
    }

    /**
     * Drops a water entry without touching the world. Used to discard data left behind by an older save or by a
     * block that no longer exists.
     */
    public static void discardWaterlog(World world, int x, int y, int z) {
        if (!enabled()) return;
        if (getData(world).remove(FluidlogData.key(x, y, z)) && !world.isRemote) {
            sendUpdate(world, x, y, z, -1);
        }
    }

    /**
     * Returns the liquid metadata stored in a waterloggable block, or -1 when the block has no water.
     */
    public static int getWaterLevel(World world, int x, int y, int z) {
        if (world == null || !enabled()) return -1;
        return getData(world).level(FluidlogData.key(x, y, z));
    }

    /**
     * Chunk rendering and entity code usually receive a {@link IBlockAccess}, not a {@link World}.
     */
    public static int getWaterLevel(IBlockAccess access, int x, int y, int z) {
        if (access instanceof World) return getWaterLevel((World) access, x, y, z);
        if (!cpw.mods.fml.relauncher.FMLLaunchHandler.side()
            .isClient()) return -1;
        net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getMinecraft();
        World world = minecraft == null ? null : minecraft.theWorld;
        return world == null ? -1 : getWaterLevel(world, x, y, z);
    }

    /**
     * Liquid metadata of a cell, including water plants and waterlogged blocks.
     */
    public static int getLiquidLevel(IBlockAccess access, int x, int y, int z) {
        if (access == null) return -1;
        Block block = access.getBlock(x, y, z);
        if (block.getMaterial() == Material.water) {
            return block instanceof BlockLiquid ? access.getBlockMetadata(x, y, z) : 0;
        }
        return getWaterLevel(access, x, y, z);
    }

    /**
     * Liquid metadata with falling water collapsed to a source level, as used by the vanilla flow algorithm.
     */
    public static int getEffectiveLiquidLevel(IBlockAccess access, int x, int y, int z) {
        int level = getLiquidLevel(access, x, y, z);
        if (level < 0) return -1;
        return level >= 8 ? 0 : level;
    }

    /**
     * Vanilla {@code BlockLiquid.getFlowVector}, but waterlogged cells count as water blocks with their stored
     * level. Used for the animated flow texture and for the movement of entities in waterlogged blocks.
     */
    public static Vec3 getFlowVector(IBlockAccess access, int x, int y, int z) {
        Vec3 vector = Vec3.createVectorHelper(0.0D, 0.0D, 0.0D);
        int self = getEffectiveLiquidLevel(access, x, y, z);
        if (self < 0) self = 0;

        for (int side = 0; side < 4; side++) {
            int nx = x;
            int nz = z;
            if (side == 0) nx = x - 1;
            if (side == 1) nz = z - 1;
            if (side == 2) nx = x + 1;
            if (side == 3) nz = z + 1;

            int level = getEffectiveLiquidLevel(access, nx, y, nz);
            if (level < 0) {
                if (!access.getBlock(nx, y, nz)
                    .getMaterial()
                    .blocksMovement()) {
                    int below = getEffectiveLiquidLevel(access, nx, y - 1, nz);
                    if (below >= 0) {
                        int difference = below - (self - 8);
                        vector = vector.addVector((nx - x) * difference, 0.0D, (nz - z) * difference);
                    }
                }
            } else {
                int difference = level - self;
                vector = vector.addVector((nx - x) * difference, 0.0D, (nz - z) * difference);
            }
        }

        int raw = getLiquidLevel(access, x, y, z);
        if (raw >= 8) {
            boolean falling = false;
            if (isSolid(access, x, y, z - 1) || isSolid(access, x, y, z + 1)
                || isSolid(access, x - 1, y, z)
                || isSolid(access, x + 1, y, z)
                || isSolid(access, x, y + 1, z - 1)
                || isSolid(access, x, y + 1, z + 1)
                || isSolid(access, x - 1, y + 1, z)
                || isSolid(access, x + 1, y + 1, z)) {
                falling = true;
            }
            if (falling) vector = vector.normalize()
                .addVector(0.0D, -6.0D, 0.0D);
        }

        return vector.normalize();
    }

    private static boolean isSolid(IBlockAccess access, int x, int y, int z) {
        Block block = access.getBlock(x, y, z);
        return block.getMaterial() != Material.water && block.getMaterial()
            .isSolid();
    }

    public static double getFlowAngle(IBlockAccess access, int x, int y, int z) {
        Vec3 vector = getFlowVector(access, x, y, z);
        return vector.xCoord == 0.0D && vector.zCoord == 0.0D ? -1000.0D
            : Math.atan2(vector.zCoord, vector.xCoord) - (Math.PI / 2.0D);
    }

    /**
     * Queues a client update received on the network thread. Updates are applied from the client tick.
     */
    public static void queueClientUpdate(int x, int y, int z, int level) {
        CLIENT_UPDATES.add(new ClientUpdate(x, y, z, level));
    }

    /**
     * Drops updates that were queued for the previous client world.
     */
    public static void clearClientUpdates() {
        CLIENT_UPDATES.clear();
    }

    /**
     * Applies queued client updates on the game thread.
     */
    public static void applyClientUpdates(World world) {
        if (world == null || !world.isRemote) return;
        ClientUpdate update;
        while ((update = CLIENT_UPDATES.poll()) != null) {
            setWaterLevel(world, update.x, update.y, update.z, update.level);
        }
    }

    public static void setWaterlogged(World world, int x, int y, int z, boolean waterlogged) {
        setWaterLevel(world, x, y, z, waterlogged ? 0 : -1);
    }

    /**
     * World-generation helper: marks a waterloggable block as source-waterlogged without triggering neighbor block
     * updates or fluid tick cascades during chunk population. Clients receive entries on {@code ChunkWatchEvent}.
     */
    public static void setWaterloggedWorldgen(World world, int x, int y, int z) {
        if (!enabled() || world == null || world.isRemote) return;
        getData(world).setLevel(FluidlogData.key(x, y, z), 0);
    }

    public static void syncChunkTo(EntityPlayerMP player, int chunkX, int chunkZ) {
        if (!enabled() || NetworkHandler.INSTANCE == null || player == null || player.worldObj == null) return;
        Map<Long, Byte> entries = getData(player.worldObj).chunkEntries(chunkX, chunkZ);
        if (entries.isEmpty()) return;
        for (Map.Entry<Long, Byte> entry : entries.entrySet()) {
            long key = entry.getKey();
            send(player, FluidlogData.x(key), FluidlogData.y(key), FluidlogData.z(key), entry.getValue() & 0xFF);
        }
    }

    /**
     * Pre-marks a cell in {@link FluidlogData} before {@code Chunk.setBlock} triggers chunk mesh compilation, so the
     * client never renders a 1-tick dry frame when placing a waterloggable block into water.
     */
    public static void preMarkWaterlogged(World world, int x, int y, int z, int level) {
        if (!enabled() || world == null) return;
        getData(world).setLevel(FluidlogData.key(x, y, z), level);
    }

    /**
     * Called on the server when a cell becomes air: if adjacent water cells are non-liquid water blocks
     * ({@code BlockBubbleColumn}, {@code BlockKelp}, {@code BlockSeagrass}, coral plants) which vanilla
     * {@code BlockStaticLiquid} cannot wake up, trigger normal water refill into the opened air cell.
     */
    public static void onAirOpened(World world, int x, int y, int z) {
        if (!enabled() || world == null || world.isRemote) return;
        int horizSources = 0;
        boolean hasCustomWaterNeighbor = false;
        int[][] horiz = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };
        for (int[] d : horiz) {
            int nx = x + d[0];
            int nz = z + d[1];
            if (!world.blockExists(nx, y, nz)) continue;
            Block nb = world.getBlock(nx, y, nz);
            if (nb instanceof com.marrybye.aquaacrobatics.common.block.IWaterCellBlock) {
                horizSources++;
                hasCustomWaterNeighbor = true;
            } else if ((nb == Blocks.water || nb == Blocks.flowing_water) && world.getBlockMetadata(nx, y, nz) == 0) {
                horizSources++;
            } else if (getWaterLevel(world, nx, y, nz) == 0) {
                horizSources++;
                hasCustomWaterNeighbor = true;
            }
        }
        boolean aboveIsCustomWater = y < 254 && world.blockExists(x, y + 1, z)
            && world.getBlock(x, y + 1, z) instanceof com.marrybye.aquaacrobatics.common.block.IWaterCellBlock;
        if (!hasCustomWaterNeighbor && !aboveIsCustomWater) return;

        if (horizSources >= 2) {
            world.setBlock(x, y, z, Blocks.flowing_water, 0, 3);
        } else if (aboveIsCustomWater) {
            world.setBlock(x, y, z, Blocks.flowing_water, 8, 3);
        }
    }

    /**
     * Stores the liquid metadata for a waterloggable block. A negative level removes the water.
     */
    public static void setWaterLevel(World world, int x, int y, int z, int level) {
        if (!enabled()) return;
        if (!world.isRemote && level >= 0 && !isFluidloggable(world.getBlock(x, y, z))) return;
        long key = FluidlogData.key(x, y, z);
        FluidlogData data = getData(world);
        boolean changed = level < 0 ? data.remove(key) : data.setLevel(key, level);
        if (!changed) {
            // Even when preMarkWaterlogged already wrote the level, the server still needs to sync the client and
            // schedule neighbor liquid ticks.
            if (!world.isRemote && level >= 0) {
                sendUpdate(world, x, y, z, level);
                scheduleFluidTick(world, key, 5);
            }
            return;
        }

        if (world.isRemote) {
            // The client changes the water cell without changing the block, so the chunk has to be rebuilt explicitly.
            world.markBlockRangeForRenderUpdate(x - 1, y - 1, z - 1, x + 1, y + 1, z + 1);
            return;
        }

        sendUpdate(world, x, y, z, level);
        world.notifyBlocksOfNeighborChange(x, y, z, Blocks.water);
        scheduleNeighborLiquids(world, x, y, z);
        scheduleAround(world, x, y, z);
        if (level >= 0) scheduleFluidTick(world, key, 5);
    }

    private static void scheduleNeighborLiquids(World world, int x, int y, int z) {
        scheduleLiquid(world, x - 1, y, z);
        scheduleLiquid(world, x + 1, y, z);
        scheduleLiquid(world, x, y - 1, z);
        scheduleLiquid(world, x, y + 1, z);
        scheduleLiquid(world, x, y, z - 1);
        scheduleLiquid(world, x, y, z + 1);
    }

    private static void scheduleLiquid(World world, int x, int y, int z) {
        if (!world.blockExists(x, y, z)) return;
        Block block = world.getBlock(x, y, z);
        if (block == Blocks.flowing_water) world.scheduleBlockUpdate(x, y, z, block, 5);
    }

    /**
     * Called before a liquid block is placed into a waterloggable cell. Returns true when the flow was handled here.
     */
    public static boolean onWaterFlow(World world, int x, int y, int z, int level) {
        if (!enabled()) return false;
        Block block = world.getBlock(x, y, z);
        if (!isFluidloggable(block) || block.getMaterial() == Material.water) return false;
        if (isWaterlogged(world, x, y, z)) {
            // A cell that already contains water is updated by its own tick, exactly like a real liquid block.
            scheduleFluidTick(world, FluidlogData.key(x, y, z), 5);
            return true;
        }
        setWaterLevel(world, x, y, z, level);
        return true;
    }

    public static boolean isFluidloggable(Block block) {
        if (block == null) return false;
        Boolean cached = FLUIDLOGGABLE_CACHE.get(block);
        if (cached != null) return cached;
        boolean result = computeFluidloggable(block);
        FLUIDLOGGABLE_CACHE.put(block, result);
        return result;
    }

    private static boolean computeFluidloggable(Block block) {
        Material material = block.getMaterial();
        if (material == Material.water || material == Material.lava) return false;
        if (block == Blocks.double_stone_slab || block == Blocks.double_wooden_slab) return false;

        // Vanilla blocks that hold water in Java Edition (plus requested underwater decor/redstone blocks).
        if (block instanceof BlockSlab || block instanceof BlockStairs
            || block instanceof BlockFence
            || block instanceof BlockFenceGate
            || block instanceof BlockDoor
            || block instanceof BlockTrapDoor
            || block instanceof BlockChest
            || block instanceof BlockEnderChest
            || block instanceof BlockEnchantmentTable
            || block instanceof BlockLadder
            || block instanceof BlockPane
            || block instanceof BlockWall
            || block instanceof BlockSign
            || block instanceof BlockAnvil
            || block instanceof BlockBasePressurePlate
            || block instanceof BlockLeavesBase
            || block instanceof BlockSkull
            || block instanceof BlockVine
            || block instanceof BlockEndPortalFrame
            || block instanceof BlockLever
            || block instanceof BlockButton
            || block instanceof BlockPistonBase
            || block instanceof BlockPistonExtension
            || block instanceof BlockPistonMoving
            || block instanceof com.marrybye.aquaacrobatics.common.block.BlockConduit) return true;
        if (block == Blocks.iron_bars || block == Blocks.chest
            || block == Blocks.trapped_chest
            || block == Blocks.enchanting_table
            || block == Blocks.end_portal
            || block == Blocks.end_portal_frame) return true;

        String name = Block.blockRegistry.getNameForObject(block);
        if (name != null) {
            if (name.contains("lectern")) return true;
            parseExtras();
            if (EXTRA_BLOCKS.contains(name)) return true;
        }
        return isCustomShapedWaterloggable(block);
    }

    /**
     * Picks up blocks that use a custom, non-cube model and have a solid body. Fences, walls, slabs and stairs are
     * already matched by their base class; this catches anvils, pressure plates, hoppers and modded equivalents
     * without a per-block list. Decorations that water destroys or ignores in 1.7.10 stay out.
     */
    private static boolean isCustomShapedWaterloggable(Block block) {
        if (!block.getMaterial()
            .isSolid()) return false;
        if (block.renderAsNormalBlock()) return false;
        return !(block instanceof BlockBush || block instanceof BlockCactus
            || block instanceof BlockCake
            || block instanceof BlockCarpet
            || block instanceof BlockCauldron
            || block instanceof BlockDragonEgg
            || block instanceof BlockFarmland
            || block instanceof BlockPortal
            || block instanceof BlockTorch
            || block instanceof BlockRedstoneWire
            || block instanceof BlockRailBase
            || block instanceof BlockTripWire
            || block instanceof BlockTripWireHook
            || block instanceof BlockFire
            || block instanceof BlockReed
            || block instanceof BlockLilyPad
            || block instanceof BlockSnow
            || block instanceof BlockWeb);
    }

    private static void parseExtras() {
        if (extrasParsed) return;
        extrasParsed = true;
        if (ConfigHandler.fluidlogConfig == null) return;
        for (String name : ConfigHandler.fluidlogConfig.extraBlocks) {
            if (name != null && !name.trim()
                .isEmpty()) EXTRA_BLOCKS.add(name.trim());
        }
    }

    public static Set<Long> getPositions(World world) {
        return getData(world).positions();
    }

    public static boolean isAnyWaterloggedInAABB(World world, AxisAlignedBB box) {
        if (!enabled()) return false;
        FluidlogData data = getData(world);
        if (data.isEmpty()) return false;
        int minX = (int) Math.floor(box.minX);
        int maxX = (int) Math.floor(box.maxX);
        int minY = (int) Math.floor(box.minY);
        int maxY = (int) Math.floor(box.maxY);
        int minZ = (int) Math.floor(box.minZ);
        int maxZ = (int) Math.floor(box.maxZ);
        int minCx = minX >> 4;
        int maxCx = maxX >> 4;
        int minCz = minZ >> 4;
        int maxCz = maxZ >> 4;
        boolean anyChunk = false;
        for (int cx = minCx; cx <= maxCx && !anyChunk; cx++) {
            for (int cz = minCz; cz <= maxCz; cz++) {
                if (data.hasChunk(cx, cz)) {
                    anyChunk = true;
                    break;
                }
            }
        }
        if (!anyChunk) return false;
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    if (data.contains(FluidlogData.key(x, y, z))) return true;
                }
            }
        }
        return false;
    }

    /**
     * Runs pending water flow ticks for waterlogged blocks. The vanilla liquid block cannot tick them, because the
     * actual block at the position is a fence or a slab, so the manager calls the liquid update directly.
     */
    public static void tickWorld(World world) {
        if (!enabled() || world.isRemote) return;

        if (world.getTotalWorldTime() % 100 == 0) {
            removeStaleEntries(world);
        }

        Map<Long, Long> scheduled = SCHEDULED_TICKS.get(world.provider.dimensionId);
        if (scheduled == null || scheduled.isEmpty()) return;

        long now = world.getTotalWorldTime();
        List<Long> due = new ArrayList<>();
        for (Map.Entry<Long, Long> entry : scheduled.entrySet()) {
            if (entry.getValue() <= now) due.add(entry.getKey());
        }

        for (Long key : due) {
            scheduled.remove(key);
            FluidlogData data = getData(world);
            if (!data.contains(key)) continue;

            int x = FluidlogData.x(key);
            int y = FluidlogData.y(key);
            int z = FluidlogData.z(key);
            if (!world.blockExists(x, y, z)) continue;
            Block block = world.getBlock(x, y, z);
            if (!isFluidloggable(block)) {
                data.remove(key);
                sendUpdate(world, x, y, z, -1);
                continue;
            }

            int level = data.level(key);
            Blocks.flowing_water.updateTick(world, x, y, z, world.rand);

            if (data.contains(key)) {
                int newLevel = data.level(key);
                // Keep ticking while the level is still changing. Stable cells are re-scheduled by a neighbour
                // change, so they do not have to tick every five ticks forever.
                if (newLevel > 0 && newLevel != level) {
                    scheduleFluidTick(world, key, 5);
                } else if (newLevel == 0 && level != 0) {
                    scheduleAround(world, x, y, z);
                }
            }
        }
    }

    public static void validateWorld(World world) {
        if (!enabled() || world.isRemote) return;
        removeStaleEntries(world);
    }

    private static final int CLEANUP_CHUNKS_PER_PASS = 32;
    private static final Map<Integer, Integer> CLEANUP_CURSORS = new ConcurrentHashMap<>();

    private static void removeStaleEntries(World world) {
        FluidlogData data = getData(world);
        Set<Long> keys = data.chunkKeys();
        if (keys.isEmpty()) return;

        List<Long> chunkList = new ArrayList<>(keys);
        int dim = world.provider.dimensionId;
        int cursor = CLEANUP_CURSORS.getOrDefault(dim, 0);
        if (cursor >= chunkList.size()) cursor = 0;

        int scanned = 0;
        List<Long> remove = new ArrayList<>();
        int total = chunkList.size();
        for (int i = 0; i < total && scanned < CLEANUP_CHUNKS_PER_PASS; i++) {
            long cKey = chunkList.get(cursor);
            cursor = (cursor + 1) % total;
            int cx = FluidlogData.chunkX(cKey);
            int cz = FluidlogData.chunkZ(cKey);
            if (!world.getChunkProvider()
                .chunkExists(cx, cz)) {
                continue;
            }
            scanned++;
            for (Long key : data.chunkEntries(cKey)
                .keySet()) {
                int x = FluidlogData.x(key);
                int y = FluidlogData.y(key);
                int z = FluidlogData.z(key);
                Block block = world.getBlock(x, y, z);
                if (!isFluidloggable(block)) remove.add(key);
            }
        }
        CLEANUP_CURSORS.put(dim, cursor);
        for (Long key : remove) {
            data.remove(key);
            sendUpdate(world, FluidlogData.x(key), FluidlogData.y(key), FluidlogData.z(key), -1);
        }
    }

    public static void scheduleAround(World world, int x, int y, int z) {
        if (world.isRemote || !enabled()) return;
        FluidlogData data = getData(world);
        if (data.isEmpty()) return;
        int lx = x & 15;
        int lz = z & 15;
        if (lx > 0 && lx < 15 && lz > 0 && lz < 15 && !data.hasChunk(x >> 4, z >> 4)) {
            return;
        }
        scheduleIfWaterlogged(world, data, x, y, z);
        scheduleIfWaterlogged(world, data, x - 1, y, z);
        scheduleIfWaterlogged(world, data, x + 1, y, z);
        scheduleIfWaterlogged(world, data, x, y - 1, z);
        scheduleIfWaterlogged(world, data, x, y + 1, z);
        scheduleIfWaterlogged(world, data, x, y, z - 1);
        scheduleIfWaterlogged(world, data, x, y, z + 1);
    }

    private static void scheduleIfWaterlogged(World world, FluidlogData data, int x, int y, int z) {
        long key = FluidlogData.key(x, y, z);
        if (data.contains(key)) scheduleFluidTick(world, key, 5);
    }

    public static void scheduleFluidTick(World world, long key, int delay) {
        if (world.isRemote) return;
        Map<Long, Long> scheduled = SCHEDULED_TICKS
            .computeIfAbsent(world.provider.dimensionId, id -> new ConcurrentHashMap<>());
        long due = world.getTotalWorldTime() + delay;
        scheduled.compute(key, (ignored, previous) -> previous == null ? due : Math.min(previous, due));
    }

    public static void syncTo(EntityPlayerMP player) {
        if (!enabled() || NetworkHandler.INSTANCE == null) return;
        World world = player.worldObj;
        FluidlogData data = getData(world);
        int pcx = ((int) Math.floor(player.posX)) >> 4;
        int pcz = ((int) Math.floor(player.posZ)) >> 4;
        for (int cx = pcx - 16; cx <= pcx + 16; cx++) {
            for (int cz = pcz - 16; cz <= pcz + 16; cz++) {
                Map<Long, Byte> entries = data.chunkEntries(cx, cz);
                if (entries.isEmpty()) continue;
                for (Map.Entry<Long, Byte> entry : entries.entrySet()) {
                    long key = entry.getKey();
                    send(
                        player,
                        FluidlogData.x(key),
                        FluidlogData.y(key),
                        FluidlogData.z(key),
                        entry.getValue() & 0xFF);
                }
            }
        }
    }

    private static void sendUpdate(World world, int x, int y, int z, int level) {
        if (NetworkHandler.INSTANCE == null) return;
        for (Object object : world.playerEntities) {
            EntityPlayer player = (EntityPlayer) object;
            if (player.getDistanceSq(x + 0.5D, y + 0.5D, z + 0.5D) > 128.0D * 128.0D) continue;
            if (player instanceof EntityPlayerMP) send((EntityPlayerMP) player, x, y, z, level);
        }
    }

    private static void send(EntityPlayerMP player, int x, int y, int z, int level) {
        NetworkHandler.INSTANCE.sendTo(new PacketFluidlog(x, y, z, level), player);
    }

    private static final class ClientUpdate {

        private final int x;
        private final int y;
        private final int z;
        private final int level;

        private ClientUpdate(int x, int y, int z, int level) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.level = level;
        }
    }
}
