package com.marrybye.oceansandcaves.common.world;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.block.BlockSponge;
import com.marrybye.oceansandcaves.common.block.ModBlocks;
import com.marrybye.oceansandcaves.common.entity.EntityGuardian;

/**
 * Direct port of Minecraft 26.4 {@code net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces}.
 *
 * <p>
 * Preserves the exact 58x23x58 monument footprint, wings, entrance arches, stepped roof, penthouse, 3-floor randomized
 * room graph, core gold chamber, wet-sponge top rooms, seabed support pillars and three Elder Guardians. All block
 * writes are clipped to the current chunk bounding box and go through {@link OceanBlockPlacer} to prevent cascading
 * world generation and lighting stalls.
 */
public final class OceanMonumentPieces {

    static final int DIR_DOWN = 0;
    static final int DIR_UP = 1;
    static final int DIR_NORTH = 2;
    static final int DIR_SOUTH = 3;
    static final int DIR_WEST = 4;
    static final int DIR_EAST = 5;

    private static final int[] STEP_X = { 0, 0, 0, 0, -1, 1 };
    private static final int[] STEP_Y = { -1, 1, 0, 0, 0, 0 };
    private static final int[] STEP_Z = { 0, 0, -1, 1, 0, 0 };
    private static final int[] OPPOSITE = { DIR_UP, DIR_DOWN, DIR_SOUTH, DIR_NORTH, DIR_EAST, DIR_WEST };

    private static final BlockSpec BASE_GRAY = new BlockSpec(0, 0);
    private static final BlockSpec BASE_LIGHT = new BlockSpec(0, 1);
    private static final BlockSpec BASE_BLACK = new BlockSpec(0, 2);
    private static final BlockSpec DOT_DECO_DATA = BASE_LIGHT;
    private static final BlockSpec LAMP_BLOCK = new BlockSpec(1, 0);
    private static final BlockSpec FILL_BLOCK = new BlockSpec(2, 0);
    private static final BlockSpec AIR_BLOCK = new BlockSpec(3, 0);
    private static final BlockSpec GOLD_BLOCK = new BlockSpec(4, 0);
    private static final BlockSpec WET_SPONGE = new BlockSpec(5, BlockSponge.WET);

    private static final int GRIDROOM_SOURCE_INDEX = getRoomIndex(2, 0, 0);
    private static final int GRIDROOM_TOP_CONNECT_INDEX = getRoomIndex(2, 2, 0);
    private static final int GRIDROOM_LEFTWING_CONNECT_INDEX = getRoomIndex(0, 1, 0);
    private static final int GRIDROOM_RIGHTWING_CONNECT_INDEX = getRoomIndex(4, 1, 0);

    private OceanMonumentPieces() {}

    static int getRoomIndex(int roomX, int roomY, int roomZ) {
        return roomY * 25 + roomZ * 5 + roomX;
    }

    private static final class BlockSpec {

        final int kind;
        final int meta;

        BlockSpec(int kind, int meta) {
            this.kind = kind;
            this.meta = meta;
        }

        Block block() {
            switch (kind) {
                case 0:
                    return ModBlocks.prismarine;
                case 1:
                    return ModBlocks.seaLantern;
                case 2:
                    return Blocks.water;
                case 3:
                    return Blocks.air;
                case 4:
                    return Blocks.gold_block;
                case 5:
                    return ModBlocks.sponge;
                default:
                    return Blocks.air;
            }
        }
    }

    public static final class BBox {

        public int minX, minY, minZ, maxX, maxY, maxZ;

        public BBox(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
            this.minX = minX;
            this.minY = minY;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxY = maxY;
            this.maxZ = maxZ;
        }

        static BBox fromCorners(int x1, int y1, int z1, int x2, int y2, int z2) {
            return new BBox(
                Math.min(x1, x2),
                Math.min(y1, y2),
                Math.min(z1, z2),
                Math.max(x1, x2),
                Math.max(y1, y2),
                Math.max(z1, z2));
        }

        static BBox orient(int x, int y, int z, int dir, int width, int height, int depth) {
            if (dir == DIR_WEST || dir == DIR_EAST) {
                return new BBox(x, y, z, x + depth - 1, y + height - 1, z + width - 1);
            }
            return new BBox(x, y, z, x + width - 1, y + height - 1, z + depth - 1);
        }

        void move(int dx, int dy, int dz) {
            minX += dx;
            minY += dy;
            minZ += dz;
            maxX += dx;
            maxY += dy;
            maxZ += dz;
        }

        public boolean intersectsXZ(BBox other) {
            return maxX >= other.minX && minX <= other.maxX && maxZ >= other.minZ && minZ <= other.maxZ;
        }

        boolean intersectsXZ(int x0, int z0, int x1, int z1) {
            return maxX >= x0 && minX <= x1 && maxZ >= z0 && minZ <= z1;
        }

        boolean isInsideXZ(int x, int z) {
            return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
        }
    }

    private interface MonumentRoomFitter {

        boolean fits(RoomDefinition def);

        OceanMonumentPiece create(int orientation, RoomDefinition def, Random random);
    }

    private static final class RoomDefinition {

        final int index;
        final RoomDefinition[] connections = new RoomDefinition[6];
        final boolean[] hasOpening = new boolean[6];
        boolean claimed;
        boolean isSource;
        int scanIndex;

        RoomDefinition(int index) {
            this.index = index;
        }

        void setConnection(int dir, RoomDefinition other) {
            connections[dir] = other;
            other.connections[OPPOSITE[dir]] = this;
        }

        void updateOpenings() {
            for (int i = 0; i < 6; i++) {
                hasOpening[i] = connections[i] != null;
            }
        }

        boolean findSource(int scan) {
            if (isSource) return true;
            scanIndex = scan;
            for (int i = 0; i < 6; i++) {
                if (connections[i] != null && hasOpening[i]
                    && connections[i].scanIndex != scan
                    && connections[i].findSource(scan)) {
                    return true;
                }
            }
            return false;
        }

        boolean isSpecial() {
            return index >= 75;
        }

        int countOpenings() {
            int c = 0;
            for (int i = 0; i < 6; i++) {
                if (hasOpening[i]) c++;
            }
            return c;
        }
    }

    protected abstract static class OceanMonumentPiece {

        final int orientation;
        final BBox bb;
        final RoomDefinition roomDefinition;

        OceanMonumentPiece(int orientation, BBox bb) {
            this.orientation = orientation;
            this.bb = bb;
            this.roomDefinition = null;
        }

        OceanMonumentPiece(int orientation, RoomDefinition def, int roomW, int roomH, int roomD) {
            this.orientation = orientation;
            this.roomDefinition = def;
            this.bb = makeRoomBox(orientation, def, roomW, roomH, roomD);
        }

        private static BBox makeRoomBox(int dir, RoomDefinition def, int w, int h, int d) {
            int idx = def.index;
            int rx = idx % 5;
            int rz = (idx / 5) % 5;
            int ry = idx / 25;
            BBox box = BBox.orient(0, 0, 0, dir, w * 8, h * 4, d * 8);
            switch (dir) {
                case DIR_NORTH:
                    box.move(rx * 8, ry * 4, -(rz + d) * 8 + 1);
                    break;
                case DIR_SOUTH:
                    box.move(rx * 8, ry * 4, rz * 8);
                    break;
                case DIR_WEST:
                    box.move(-(rz + d) * 8 + 1, ry * 4, rx * 8);
                    break;
                case DIR_EAST:
                default:
                    box.move(rz * 8, ry * 4, rx * 8);
                    break;
            }
            return box;
        }

        public abstract void postProcess(World world, Random random, BBox chunkBB);

        int getWorldX(int x, int z) {
            switch (orientation) {
                case DIR_NORTH:
                case DIR_SOUTH:
                    return bb.minX + x;
                case DIR_WEST:
                    return bb.maxX - z;
                case DIR_EAST:
                default:
                    return bb.minX + z;
            }
        }

        int getWorldY(int y) {
            return bb.minY + y;
        }

        int getWorldZ(int x, int z) {
            switch (orientation) {
                case DIR_NORTH:
                    return bb.maxZ - z;
                case DIR_SOUTH:
                    return bb.minZ + z;
                case DIR_WEST:
                case DIR_EAST:
                default:
                    return bb.minZ + x;
            }
        }

        boolean chunkIntersects(BBox chunkBB, int x0, int z0, int x1, int z1) {
            int wx0 = getWorldX(x0, z0);
            int wz0 = getWorldZ(x0, z0);
            int wx1 = getWorldX(x1, z1);
            int wz1 = getWorldZ(x1, z1);
            return chunkBB.intersectsXZ(Math.min(wx0, wx1), Math.min(wz0, wz1), Math.max(wx0, wx1), Math.max(wz0, wz1));
        }

        void placeBlock(World world, BlockSpec spec, int x, int y, int z, BBox chunkBB) {
            int wx = getWorldX(x, z);
            int wy = getWorldY(y);
            int wz = getWorldZ(x, z);
            if (chunkBB.isInsideXZ(wx, wz) && wy > 1 && wy < 254) {
                OceanBlockPlacer.setBlockFast(world, wx, wy, wz, spec.block(), spec.meta);
            }
        }

        Block getBlock(World world, int x, int y, int z, BBox chunkBB) {
            int wx = getWorldX(x, z);
            int wy = getWorldY(y);
            int wz = getWorldZ(x, z);
            if (!chunkBB.isInsideXZ(wx, wz) || wy <= 0 || wy >= 255) return Blocks.air;
            Block b = OceanBlockPlacer.getBlockLoaded(world, wx, wy, wz);
            return b == null ? Blocks.air : b;
        }

        void generateBox(World world, BBox chunkBB, int x0, int y0, int z0, int x1, int y1, int z1, BlockSpec edge,
            BlockSpec fill) {
            for (int y = y0; y <= y1; y++) {
                for (int x = x0; x <= x1; x++) {
                    for (int z = z0; z <= z1; z++) {
                        boolean isEdge = y == y0 || y == y1 || x == x0 || x == x1 || z == z0 || z == z1;
                        placeBlock(world, isEdge ? edge : fill, x, y, z, chunkBB);
                    }
                }
            }
        }

        void generateWaterBox(World world, BBox chunkBB, int x0, int y0, int z0, int x1, int y1, int z1) {
            for (int y = y0; y <= y1; y++) {
                int wy = getWorldY(y);
                for (int x = x0; x <= x1; x++) {
                    for (int z = z0; z <= z1; z++) {
                        int wx = getWorldX(x, z);
                        int wz = getWorldZ(x, z);
                        if (!chunkBB.isInsideXZ(wx, wz) || wy <= 1 || wy >= 254) continue;
                        Block existing = OceanBlockPlacer.getBlockLoaded(world, wx, wy, wz);
                        if (existing == null || existing == Blocks.ice
                            || existing == Blocks.packed_ice
                            || existing == Blocks.water) {
                            continue;
                        }
                        if (wy >= OceanBlockPlacer.seaLevel(world)) {
                            OceanBlockPlacer.setBlockFast(world, wx, wy, wz, AIR_BLOCK.block(), 0);
                        } else {
                            OceanBlockPlacer.setBlockFast(world, wx, wy, wz, FILL_BLOCK.block(), 0);
                        }
                    }
                }
            }
        }

        void generateDefaultFloor(World world, BBox chunkBB, int xOff, int zOff, boolean downOpening) {
            if (downOpening) {
                generateBox(world, chunkBB, xOff, 0, zOff, xOff + 2, 0, zOff + 7, BASE_GRAY, BASE_GRAY);
                generateBox(world, chunkBB, xOff + 5, 0, zOff, xOff + 7, 0, zOff + 7, BASE_GRAY, BASE_GRAY);
                generateBox(world, chunkBB, xOff + 3, 0, zOff, xOff + 4, 0, zOff + 2, BASE_GRAY, BASE_GRAY);
                generateBox(world, chunkBB, xOff + 3, 0, zOff + 5, xOff + 4, 0, zOff + 7, BASE_GRAY, BASE_GRAY);
                generateBox(world, chunkBB, xOff + 3, 0, zOff + 2, xOff + 4, 0, zOff + 2, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, xOff + 3, 0, zOff + 5, xOff + 4, 0, zOff + 5, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, xOff + 2, 0, zOff + 3, xOff + 2, 0, zOff + 4, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, xOff + 5, 0, zOff + 3, xOff + 5, 0, zOff + 4, BASE_LIGHT, BASE_LIGHT);
            } else {
                generateBox(world, chunkBB, xOff, 0, zOff, xOff + 7, 0, zOff + 7, BASE_GRAY, BASE_GRAY);
            }
        }

        void generateBoxOnFillOnly(World world, BBox chunkBB, int x0, int y0, int z0, int x1, int y1, int z1,
            BlockSpec target) {
            for (int y = y0; y <= y1; y++) {
                for (int x = x0; x <= x1; x++) {
                    for (int z = z0; z <= z1; z++) {
                        if (getBlock(world, x, y, z, chunkBB) == Blocks.water) {
                            placeBlock(world, target, x, y, z, chunkBB);
                        }
                    }
                }
            }
        }

        void fillColumnDown(World world, BlockSpec spec, int x, int y, int z, BBox chunkBB) {
            int wx = getWorldX(x, z);
            int wz = getWorldZ(x, z);
            if (!chunkBB.isInsideXZ(wx, wz)) return;
            for (int wy = getWorldY(y); wy > 1; wy--) {
                Block existing = OceanBlockPlacer.getBlockLoaded(world, wx, wy, wz);
                if (existing == null) break;
                Material mat = existing.getMaterial();
                if (mat != Material.water && mat != Material.air && !mat.isReplaceable()) {
                    break;
                }
                OceanBlockPlacer.setBlockFast(world, wx, wy, wz, spec.block(), spec.meta);
            }
        }

        void spawnElder(World world, BBox chunkBB, int x, int y, int z) {
            if (world.isRemote) return;
            if (world.difficultySetting == net.minecraft.world.EnumDifficulty.PEACEFUL) return;
            if (!com.marrybye.oceansandcaves.config.ConfigHandler.OceanConfig.spawnGuardians) {
                return;
            }
            int wx = getWorldX(x, z);
            int wy = getWorldY(y);
            int wz = getWorldZ(x, z);
            if (chunkBB.isInsideXZ(wx, wz)) {
                EntityGuardian elder = new EntityGuardian(world);
                elder.setElder(true);
                elder.setHealth(elder.getMaxHealth());
                elder.setLocationAndAngles(wx + 0.5D, wy, wz + 0.5D, 0.0F, 0.0F);
                world.spawnEntityInWorld(elder);
                // Populate accompanying regular guardians strictly inside this chunk in open water.
                int[][] offsets = { { -2, 0 }, { 2, 0 }, { 0, -2 }, { 0, 2 } };
                int spawned = 0;
                for (int[] off : offsets) {
                    if (spawned >= 2) break;
                    int gx = wx + off[0];
                    int gz = wz + off[1];
                    if (!chunkBB.isInsideXZ(gx, gz)) continue;
                    if (!OceanBlockPlacer.isWaterLoaded(world, gx, wy, gz)) continue;
                    EntityGuardian guard = new EntityGuardian(world);
                    guard.setLocationAndAngles(gx + 0.5D, wy, gz + 0.5D, world.rand.nextFloat() * 360.0F, 0.0F);
                    world.spawnEntityInWorld(guard);
                    spawned++;
                }
            }
        }
    }

    public static final class MonumentBuilding extends OceanMonumentPiece {

        private RoomDefinition sourceRoom;
        private RoomDefinition coreRoom;
        private final List<OceanMonumentPiece> childPieces = new ArrayList<>();

        public MonumentBuilding(Random random, int west, int north, int direction) {
            super(direction, BBox.orient(west, 39, north, direction, 58, 23, 58));
            List<RoomDefinition> defs = generateRoomGraph(random);
            sourceRoom.claimed = true;
            childPieces.add(new OceanMonumentEntryRoom(direction, sourceRoom));
            childPieces.add(new OceanMonumentCoreRoom(direction, coreRoom));

            List<MonumentRoomFitter> fitters = new ArrayList<>();
            fitters.add(new FitDoubleXYRoom());
            fitters.add(new FitDoubleYZRoom());
            fitters.add(new FitDoubleZRoom());
            fitters.add(new FitDoubleXRoom());
            fitters.add(new FitDoubleYRoom());
            fitters.add(new FitSimpleTopRoom());
            fitters.add(new FitSimpleRoom());

            for (RoomDefinition def : defs) {
                if (!def.claimed && !def.isSpecial()) {
                    for (MonumentRoomFitter fitter : fitters) {
                        if (fitter.fits(def)) {
                            childPieces.add(fitter.create(direction, def, random));
                            break;
                        }
                    }
                }
            }

            int offX = getWorldX(9, 22);
            int offY = getWorldY(0);
            int offZ = getWorldZ(9, 22);
            for (OceanMonumentPiece child : childPieces) {
                child.bb.move(offX, offY, offZ);
            }

            BBox leftWing = BBox.fromCorners(
                getWorldX(1, 1),
                getWorldY(1),
                getWorldZ(1, 1),
                getWorldX(23, 21),
                getWorldY(8),
                getWorldZ(23, 21));
            BBox rightWing = BBox.fromCorners(
                getWorldX(34, 1),
                getWorldY(1),
                getWorldZ(34, 1),
                getWorldX(56, 21),
                getWorldY(8),
                getWorldZ(56, 21));
            BBox penthouse = BBox.fromCorners(
                getWorldX(22, 22),
                getWorldY(13),
                getWorldZ(22, 22),
                getWorldX(35, 35),
                getWorldY(17),
                getWorldZ(35, 35));
            int wingRandom = random.nextInt();
            childPieces.add(new OceanMonumentWingRoom(direction, leftWing, wingRandom++));
            childPieces.add(new OceanMonumentWingRoom(direction, rightWing, wingRandom++));
            childPieces.add(new OceanMonumentPenthouse(direction, penthouse));
        }

        /** Moves the whole monument, including every child room, to the actual sea-floor height. */
        public void moveY(int dy) {
            if (dy == 0) {
                return;
            }
            bb.move(0, dy, 0);
            for (OceanMonumentPiece child : childPieces) {
                child.bb.move(0, dy, 0);
            }
        }

        private List<RoomDefinition> generateRoomGraph(Random random) {
            RoomDefinition[] grid = new RoomDefinition[75];
            for (int x = 0; x < 5; x++) {
                for (int z = 0; z < 4; z++) {
                    int p0 = getRoomIndex(x, 0, z);
                    grid[p0] = new RoomDefinition(p0);
                    int p1 = getRoomIndex(x, 1, z);
                    grid[p1] = new RoomDefinition(p1);
                }
            }
            for (int x = 1; x < 4; x++) {
                for (int z = 0; z < 2; z++) {
                    int p2 = getRoomIndex(x, 2, z);
                    grid[p2] = new RoomDefinition(p2);
                }
            }

            sourceRoom = grid[GRIDROOM_SOURCE_INDEX];
            for (int x = 0; x < 5; x++) {
                for (int z = 0; z < 5; z++) {
                    for (int y = 0; y < 3; y++) {
                        int pos = getRoomIndex(x, y, z);
                        if (grid[pos] == null) continue;
                        for (int dir = 0; dir < 6; dir++) {
                            int nx = x + STEP_X[dir];
                            int ny = y + STEP_Y[dir];
                            int nz = z + STEP_Z[dir];
                            if (nx >= 0 && nx < 5 && nz >= 0 && nz < 5 && ny >= 0 && ny < 3) {
                                int npos = getRoomIndex(nx, ny, nz);
                                if (grid[npos] != null) {
                                    if (nz == z) {
                                        grid[pos].setConnection(dir, grid[npos]);
                                    } else {
                                        grid[pos].setConnection(OPPOSITE[dir], grid[npos]);
                                    }
                                }
                            }
                        }
                    }
                }
            }

            RoomDefinition roofRoom = new RoomDefinition(1003);
            RoomDefinition leftWing = new RoomDefinition(1001);
            RoomDefinition rightWing = new RoomDefinition(1002);
            grid[GRIDROOM_TOP_CONNECT_INDEX].setConnection(DIR_UP, roofRoom);
            grid[GRIDROOM_LEFTWING_CONNECT_INDEX].setConnection(DIR_SOUTH, leftWing);
            grid[GRIDROOM_RIGHTWING_CONNECT_INDEX].setConnection(DIR_SOUTH, rightWing);
            roofRoom.claimed = true;
            leftWing.claimed = true;
            rightWing.claimed = true;
            sourceRoom.isSource = true;

            coreRoom = grid[getRoomIndex(random.nextInt(4), 0, 2)];
            coreRoom.claimed = true;
            coreRoom.connections[DIR_EAST].claimed = true;
            coreRoom.connections[DIR_NORTH].claimed = true;
            coreRoom.connections[DIR_EAST].connections[DIR_NORTH].claimed = true;
            coreRoom.connections[DIR_UP].claimed = true;
            coreRoom.connections[DIR_EAST].connections[DIR_UP].claimed = true;
            coreRoom.connections[DIR_NORTH].connections[DIR_UP].claimed = true;
            coreRoom.connections[DIR_EAST].connections[DIR_NORTH].connections[DIR_UP].claimed = true;

            List<RoomDefinition> roomDefs = new ArrayList<>();
            for (RoomDefinition def : grid) {
                if (def != null) {
                    def.updateOpenings();
                    roomDefs.add(def);
                }
            }
            roofRoom.updateOpenings();
            Collections.shuffle(roomDefs, random);

            int scanIndex = 1;
            for (RoomDefinition def : roomDefs) {
                int closeCount = 0;
                int attemptCount = 0;
                while (closeCount < 2 && attemptCount < 5) {
                    attemptCount++;
                    int f = random.nextInt(6);
                    if (def.hasOpening[f]) {
                        int of = OPPOSITE[f];
                        def.hasOpening[f] = false;
                        def.connections[f].hasOpening[of] = false;
                        if (def.findSource(scanIndex++) && def.connections[f].findSource(scanIndex++)) {
                            closeCount++;
                        } else {
                            def.hasOpening[f] = true;
                            def.connections[f].hasOpening[of] = true;
                        }
                    }
                }
            }

            roomDefs.add(roofRoom);
            roomDefs.add(leftWing);
            roomDefs.add(rightWing);
            return roomDefs;
        }

        @Override
        public void postProcess(World world, Random random, BBox chunkBB) {
            int waterHeight = (OceanBlockPlacer.seaLevel(world) + 1) - bb.minY;
            generateWaterBox(world, chunkBB, 0, 0, 0, 58, waterHeight, 58);
            generateWing(false, 0, world, chunkBB);
            generateWing(true, 33, world, chunkBB);
            generateEntranceArchs(world, chunkBB);
            generateEntranceWall(world, chunkBB);
            generateRoofPiece(world, chunkBB);
            generateLowerWall(world, chunkBB);
            generateMiddleWall(world, chunkBB);
            generateUpperWall(world, chunkBB);

            for (int pillarX = 0; pillarX < 7; pillarX++) {
                int pillarZ = 0;
                while (pillarZ < 7) {
                    if (pillarZ == 0 && pillarX == 3) pillarZ = 6;
                    int bx = pillarX * 9;
                    int bz = pillarZ * 9;
                    for (int w = 0; w < 4; w++) {
                        for (int d = 0; d < 4; d++) {
                            placeBlock(world, BASE_LIGHT, bx + w, 0, bz + d, chunkBB);
                            fillColumnDown(world, BASE_LIGHT, bx + w, -1, bz + d, chunkBB);
                        }
                    }
                    if (pillarX != 0 && pillarX != 6) pillarZ += 6;
                    else pillarZ++;
                }
            }

            for (int i = 0; i < 5; i++) {
                generateWaterBox(world, chunkBB, -1 - i, i * 2, -1 - i, -1 - i, 23, 58 + i);
                generateWaterBox(world, chunkBB, 58 + i, i * 2, -1 - i, 58 + i, 23, 58 + i);
                generateWaterBox(world, chunkBB, -i, i * 2, -1 - i, 57 + i, 23, -1 - i);
                generateWaterBox(world, chunkBB, -i, i * 2, 58 + i, 57 + i, 23, 58 + i);
            }

            for (OceanMonumentPiece child : childPieces) {
                if (child.bb.intersectsXZ(chunkBB)) {
                    child.postProcess(world, random, chunkBB);
                }
            }
        }

        private void generateWing(boolean isFlipped, int xoff, World world, BBox chunkBB) {
            if (!chunkIntersects(chunkBB, xoff, 0, xoff + 23, 20)) return;
            generateBox(world, chunkBB, xoff, 0, 0, xoff + 24, 0, 20, BASE_GRAY, BASE_GRAY);
            generateWaterBox(world, chunkBB, xoff, 1, 0, xoff + 24, 10, 20);
            for (int i = 0; i < 4; i++) {
                generateBox(world, chunkBB, xoff + i, i + 1, i, xoff + i, i + 1, 20, BASE_LIGHT, BASE_LIGHT);
                generateBox(
                    world,
                    chunkBB,
                    xoff + i + 7,
                    i + 5,
                    i + 7,
                    xoff + i + 7,
                    i + 5,
                    20,
                    BASE_LIGHT,
                    BASE_LIGHT);
                generateBox(
                    world,
                    chunkBB,
                    xoff + 17 - i,
                    i + 5,
                    i + 7,
                    xoff + 17 - i,
                    i + 5,
                    20,
                    BASE_LIGHT,
                    BASE_LIGHT);
                generateBox(world, chunkBB, xoff + 24 - i, i + 1, i, xoff + 24 - i, i + 1, 20, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, xoff + i + 1, i + 1, i, xoff + 23 - i, i + 1, i, BASE_LIGHT, BASE_LIGHT);
                generateBox(
                    world,
                    chunkBB,
                    xoff + i + 8,
                    i + 5,
                    i + 7,
                    xoff + 16 - i,
                    i + 5,
                    i + 7,
                    BASE_LIGHT,
                    BASE_LIGHT);
            }
            generateBox(world, chunkBB, xoff + 4, 4, 4, xoff + 6, 4, 20, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, xoff + 7, 4, 4, xoff + 17, 4, 6, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, xoff + 18, 4, 4, xoff + 20, 4, 20, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, xoff + 11, 8, 11, xoff + 13, 8, 20, BASE_GRAY, BASE_GRAY);
            placeBlock(world, DOT_DECO_DATA, xoff + 12, 9, 12, chunkBB);
            placeBlock(world, DOT_DECO_DATA, xoff + 12, 9, 15, chunkBB);
            placeBlock(world, DOT_DECO_DATA, xoff + 12, 9, 18, chunkBB);
            int leftPos = xoff + (isFlipped ? 19 : 5);
            int rightPos = xoff + (isFlipped ? 5 : 19);
            for (int z = 20; z >= 5; z -= 3) placeBlock(world, DOT_DECO_DATA, leftPos, 5, z, chunkBB);
            for (int z = 19; z >= 7; z -= 3) placeBlock(world, DOT_DECO_DATA, rightPos, 5, z, chunkBB);
            for (int i = 0; i < 4; i++) {
                int pos = isFlipped ? xoff + 24 - (17 - i * 3) : xoff + 17 - i * 3;
                placeBlock(world, DOT_DECO_DATA, pos, 5, 5, chunkBB);
            }
            placeBlock(world, DOT_DECO_DATA, rightPos, 5, 5, chunkBB);
            generateBox(world, chunkBB, xoff + 11, 1, 12, xoff + 13, 7, 12, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, xoff + 12, 1, 11, xoff + 12, 7, 13, BASE_GRAY, BASE_GRAY);
        }

        private void generateEntranceArchs(World world, BBox chunkBB) {
            if (!chunkIntersects(chunkBB, 22, 5, 35, 17)) return;
            generateWaterBox(world, chunkBB, 25, 0, 0, 32, 8, 20);
            for (int i = 0; i < 4; i++) {
                generateBox(world, chunkBB, 24, 2, 5 + i * 4, 24, 4, 5 + i * 4, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 22, 4, 5 + i * 4, 23, 4, 5 + i * 4, BASE_LIGHT, BASE_LIGHT);
                placeBlock(world, BASE_LIGHT, 25, 5, 5 + i * 4, chunkBB);
                placeBlock(world, BASE_LIGHT, 26, 6, 5 + i * 4, chunkBB);
                placeBlock(world, LAMP_BLOCK, 26, 5, 5 + i * 4, chunkBB);
                generateBox(world, chunkBB, 33, 2, 5 + i * 4, 33, 4, 5 + i * 4, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 34, 4, 5 + i * 4, 35, 4, 5 + i * 4, BASE_LIGHT, BASE_LIGHT);
                placeBlock(world, BASE_LIGHT, 32, 5, 5 + i * 4, chunkBB);
                placeBlock(world, BASE_LIGHT, 31, 6, 5 + i * 4, chunkBB);
                placeBlock(world, LAMP_BLOCK, 31, 5, 5 + i * 4, chunkBB);
                generateBox(world, chunkBB, 27, 6, 5 + i * 4, 30, 6, 5 + i * 4, BASE_GRAY, BASE_GRAY);
            }
        }

        private void generateEntranceWall(World world, BBox chunkBB) {
            if (!chunkIntersects(chunkBB, 15, 20, 42, 21)) return;
            generateBox(world, chunkBB, 15, 0, 21, 42, 0, 21, BASE_GRAY, BASE_GRAY);
            generateWaterBox(world, chunkBB, 26, 1, 21, 31, 3, 21);
            generateBox(world, chunkBB, 21, 12, 21, 36, 12, 21, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 17, 11, 21, 40, 11, 21, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 16, 10, 21, 41, 10, 21, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 15, 7, 21, 42, 9, 21, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 16, 6, 21, 41, 6, 21, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 17, 5, 21, 40, 5, 21, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 21, 4, 21, 36, 4, 21, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 22, 3, 21, 26, 3, 21, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 31, 3, 21, 35, 3, 21, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 23, 2, 21, 25, 2, 21, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 32, 2, 21, 34, 2, 21, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 28, 4, 20, 29, 4, 21, BASE_LIGHT, BASE_LIGHT);
            placeBlock(world, BASE_LIGHT, 27, 3, 21, chunkBB);
            placeBlock(world, BASE_LIGHT, 30, 3, 21, chunkBB);
            placeBlock(world, BASE_LIGHT, 26, 2, 21, chunkBB);
            placeBlock(world, BASE_LIGHT, 31, 2, 21, chunkBB);
            placeBlock(world, BASE_LIGHT, 25, 1, 21, chunkBB);
            placeBlock(world, BASE_LIGHT, 32, 1, 21, chunkBB);
            for (int i = 0; i < 7; i++) {
                placeBlock(world, BASE_BLACK, 28 - i, 6 + i, 21, chunkBB);
                placeBlock(world, BASE_BLACK, 29 + i, 6 + i, 21, chunkBB);
            }
            for (int i = 0; i < 4; i++) {
                placeBlock(world, BASE_BLACK, 28 - i, 9 + i, 21, chunkBB);
                placeBlock(world, BASE_BLACK, 29 + i, 9 + i, 21, chunkBB);
            }
            placeBlock(world, BASE_BLACK, 28, 12, 21, chunkBB);
            placeBlock(world, BASE_BLACK, 29, 12, 21, chunkBB);
            for (int i = 0; i < 3; i++) {
                placeBlock(world, BASE_BLACK, 22 - i * 2, 8, 21, chunkBB);
                placeBlock(world, BASE_BLACK, 22 - i * 2, 9, 21, chunkBB);
                placeBlock(world, BASE_BLACK, 35 + i * 2, 8, 21, chunkBB);
                placeBlock(world, BASE_BLACK, 35 + i * 2, 9, 21, chunkBB);
            }
            generateWaterBox(world, chunkBB, 15, 13, 21, 42, 15, 21);
            generateWaterBox(world, chunkBB, 15, 1, 21, 15, 6, 21);
            generateWaterBox(world, chunkBB, 16, 1, 21, 16, 5, 21);
            generateWaterBox(world, chunkBB, 17, 1, 21, 20, 4, 21);
            generateWaterBox(world, chunkBB, 21, 1, 21, 21, 3, 21);
            generateWaterBox(world, chunkBB, 22, 1, 21, 22, 2, 21);
            generateWaterBox(world, chunkBB, 23, 1, 21, 24, 1, 21);
            generateWaterBox(world, chunkBB, 42, 1, 21, 42, 6, 21);
            generateWaterBox(world, chunkBB, 41, 1, 21, 41, 5, 21);
            generateWaterBox(world, chunkBB, 37, 1, 21, 40, 4, 21);
            generateWaterBox(world, chunkBB, 36, 1, 21, 36, 3, 21);
            generateWaterBox(world, chunkBB, 33, 1, 21, 34, 1, 21);
            generateWaterBox(world, chunkBB, 35, 1, 21, 35, 2, 21);
        }

        private void generateRoofPiece(World world, BBox chunkBB) {
            if (!chunkIntersects(chunkBB, 21, 21, 36, 36)) return;
            generateBox(world, chunkBB, 21, 0, 22, 36, 0, 36, BASE_GRAY, BASE_GRAY);
            generateWaterBox(world, chunkBB, 21, 1, 22, 36, 23, 36);
            for (int i = 0; i < 4; i++) {
                generateBox(world, chunkBB, 21 + i, 13 + i, 21 + i, 36 - i, 13 + i, 21 + i, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 21 + i, 13 + i, 36 - i, 36 - i, 13 + i, 36 - i, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 21 + i, 13 + i, 22 + i, 21 + i, 13 + i, 35 - i, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 36 - i, 13 + i, 22 + i, 36 - i, 13 + i, 35 - i, BASE_LIGHT, BASE_LIGHT);
            }
            generateBox(world, chunkBB, 25, 16, 25, 32, 16, 32, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 25, 17, 25, 25, 19, 25, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 32, 17, 25, 32, 19, 25, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 25, 17, 32, 25, 19, 32, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 32, 17, 32, 32, 19, 32, BASE_LIGHT, BASE_LIGHT);
            placeBlock(world, BASE_LIGHT, 26, 20, 26, chunkBB);
            placeBlock(world, BASE_LIGHT, 27, 21, 27, chunkBB);
            placeBlock(world, LAMP_BLOCK, 27, 20, 27, chunkBB);
            placeBlock(world, BASE_LIGHT, 26, 20, 31, chunkBB);
            placeBlock(world, BASE_LIGHT, 27, 21, 30, chunkBB);
            placeBlock(world, LAMP_BLOCK, 27, 20, 30, chunkBB);
            placeBlock(world, BASE_LIGHT, 31, 20, 31, chunkBB);
            placeBlock(world, BASE_LIGHT, 30, 21, 30, chunkBB);
            placeBlock(world, LAMP_BLOCK, 30, 20, 30, chunkBB);
            placeBlock(world, BASE_LIGHT, 31, 20, 26, chunkBB);
            placeBlock(world, BASE_LIGHT, 30, 21, 27, chunkBB);
            placeBlock(world, LAMP_BLOCK, 30, 20, 27, chunkBB);
            generateBox(world, chunkBB, 28, 21, 27, 29, 21, 27, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 27, 21, 28, 27, 21, 29, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 28, 21, 30, 29, 21, 30, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 30, 21, 28, 30, 21, 29, BASE_GRAY, BASE_GRAY);
        }

        private void generateLowerWall(World world, BBox chunkBB) {
            if (chunkIntersects(chunkBB, 0, 21, 6, 58)) {
                generateBox(world, chunkBB, 0, 0, 21, 6, 0, 57, BASE_GRAY, BASE_GRAY);
                generateWaterBox(world, chunkBB, 0, 1, 21, 6, 7, 57);
                generateBox(world, chunkBB, 4, 4, 21, 6, 4, 53, BASE_GRAY, BASE_GRAY);
                for (int i = 0; i < 4; i++) {
                    generateBox(world, chunkBB, i, i + 1, 21, i, i + 1, 57 - i, BASE_LIGHT, BASE_LIGHT);
                }
                for (int z = 23; z < 53; z += 3) placeBlock(world, DOT_DECO_DATA, 5, 5, z, chunkBB);
                placeBlock(world, DOT_DECO_DATA, 5, 5, 52, chunkBB);
                generateBox(world, chunkBB, 4, 1, 52, 6, 3, 52, BASE_GRAY, BASE_GRAY);
                generateBox(world, chunkBB, 5, 1, 51, 5, 3, 53, BASE_GRAY, BASE_GRAY);
            }
            if (chunkIntersects(chunkBB, 51, 21, 58, 58)) {
                generateBox(world, chunkBB, 51, 0, 21, 57, 0, 57, BASE_GRAY, BASE_GRAY);
                generateWaterBox(world, chunkBB, 51, 1, 21, 57, 7, 57);
                generateBox(world, chunkBB, 51, 4, 21, 53, 4, 53, BASE_GRAY, BASE_GRAY);
                for (int i = 0; i < 4; i++) {
                    generateBox(world, chunkBB, 57 - i, i + 1, 21, 57 - i, i + 1, 57 - i, BASE_LIGHT, BASE_LIGHT);
                }
                for (int z = 23; z < 53; z += 3) placeBlock(world, DOT_DECO_DATA, 52, 5, z, chunkBB);
                placeBlock(world, DOT_DECO_DATA, 52, 5, 52, chunkBB);
                generateBox(world, chunkBB, 51, 1, 52, 53, 3, 52, BASE_GRAY, BASE_GRAY);
                generateBox(world, chunkBB, 52, 1, 51, 52, 3, 53, BASE_GRAY, BASE_GRAY);
            }
            if (chunkIntersects(chunkBB, 0, 51, 57, 57)) {
                generateBox(world, chunkBB, 7, 0, 51, 50, 0, 57, BASE_GRAY, BASE_GRAY);
                generateWaterBox(world, chunkBB, 7, 1, 51, 50, 10, 57);
                for (int i = 0; i < 4; i++) {
                    generateBox(world, chunkBB, i + 1, i + 1, 57 - i, 56 - i, i + 1, 57 - i, BASE_LIGHT, BASE_LIGHT);
                }
            }
        }

        private void generateMiddleWall(World world, BBox chunkBB) {
            if (chunkIntersects(chunkBB, 7, 21, 13, 50)) {
                generateBox(world, chunkBB, 7, 0, 21, 13, 0, 50, BASE_GRAY, BASE_GRAY);
                generateWaterBox(world, chunkBB, 7, 1, 21, 13, 10, 50);
                generateBox(world, chunkBB, 11, 8, 21, 13, 8, 53, BASE_GRAY, BASE_GRAY);
                for (int i = 0; i < 4; i++) {
                    generateBox(world, chunkBB, i + 7, i + 5, 21, i + 7, i + 5, 54, BASE_LIGHT, BASE_LIGHT);
                }
                for (int z = 21; z <= 45; z += 3) placeBlock(world, DOT_DECO_DATA, 12, 9, z, chunkBB);
            }
            if (chunkIntersects(chunkBB, 44, 21, 50, 54)) {
                generateBox(world, chunkBB, 44, 0, 21, 50, 0, 50, BASE_GRAY, BASE_GRAY);
                generateWaterBox(world, chunkBB, 44, 1, 21, 50, 10, 50);
                generateBox(world, chunkBB, 44, 8, 21, 46, 8, 53, BASE_GRAY, BASE_GRAY);
                for (int i = 0; i < 4; i++) {
                    generateBox(world, chunkBB, 50 - i, i + 5, 21, 50 - i, i + 5, 54, BASE_LIGHT, BASE_LIGHT);
                }
                for (int z = 21; z <= 45; z += 3) placeBlock(world, DOT_DECO_DATA, 45, 9, z, chunkBB);
            }
            if (chunkIntersects(chunkBB, 8, 44, 49, 54)) {
                generateBox(world, chunkBB, 14, 0, 44, 43, 0, 50, BASE_GRAY, BASE_GRAY);
                generateWaterBox(world, chunkBB, 14, 1, 44, 43, 10, 50);
                for (int x = 12; x <= 45; x += 3) {
                    placeBlock(world, DOT_DECO_DATA, x, 9, 45, chunkBB);
                    placeBlock(world, DOT_DECO_DATA, x, 9, 52, chunkBB);
                    if (x == 12 || x == 18 || x == 24 || x == 33 || x == 39 || x == 45) {
                        placeBlock(world, DOT_DECO_DATA, x, 9, 47, chunkBB);
                        placeBlock(world, DOT_DECO_DATA, x, 9, 50, chunkBB);
                        placeBlock(world, DOT_DECO_DATA, x, 10, 45, chunkBB);
                        placeBlock(world, DOT_DECO_DATA, x, 10, 46, chunkBB);
                        placeBlock(world, DOT_DECO_DATA, x, 10, 51, chunkBB);
                        placeBlock(world, DOT_DECO_DATA, x, 10, 52, chunkBB);
                        placeBlock(world, DOT_DECO_DATA, x, 11, 47, chunkBB);
                        placeBlock(world, DOT_DECO_DATA, x, 11, 50, chunkBB);
                        placeBlock(world, DOT_DECO_DATA, x, 12, 48, chunkBB);
                        placeBlock(world, DOT_DECO_DATA, x, 12, 49, chunkBB);
                    }
                }
                for (int i = 0; i < 3; i++) {
                    generateBox(world, chunkBB, 8 + i, 5 + i, 54, 49 - i, 5 + i, 54, BASE_GRAY, BASE_GRAY);
                }
                generateBox(world, chunkBB, 11, 8, 54, 46, 8, 54, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 14, 8, 44, 43, 8, 53, BASE_GRAY, BASE_GRAY);
            }
        }

        private void generateUpperWall(World world, BBox chunkBB) {
            if (chunkIntersects(chunkBB, 14, 21, 20, 43)) {
                generateBox(world, chunkBB, 14, 0, 21, 20, 0, 43, BASE_GRAY, BASE_GRAY);
                generateWaterBox(world, chunkBB, 14, 1, 22, 20, 14, 43);
                generateBox(world, chunkBB, 18, 12, 22, 20, 12, 39, BASE_GRAY, BASE_GRAY);
                generateBox(world, chunkBB, 18, 12, 21, 20, 12, 21, BASE_LIGHT, BASE_LIGHT);
                for (int i = 0; i < 4; i++) {
                    generateBox(world, chunkBB, i + 14, i + 9, 21, i + 14, i + 9, 43 - i, BASE_LIGHT, BASE_LIGHT);
                }
                for (int z = 23; z <= 39; z += 3) placeBlock(world, DOT_DECO_DATA, 19, 13, z, chunkBB);
            }
            if (chunkIntersects(chunkBB, 37, 21, 43, 43)) {
                generateBox(world, chunkBB, 37, 0, 21, 43, 0, 43, BASE_GRAY, BASE_GRAY);
                generateWaterBox(world, chunkBB, 37, 1, 22, 43, 14, 43);
                generateBox(world, chunkBB, 37, 12, 22, 39, 12, 39, BASE_GRAY, BASE_GRAY);
                generateBox(world, chunkBB, 37, 12, 21, 39, 12, 21, BASE_LIGHT, BASE_LIGHT);
                for (int i = 0; i < 4; i++) {
                    generateBox(world, chunkBB, 43 - i, i + 9, 21, 43 - i, i + 9, 43 - i, BASE_LIGHT, BASE_LIGHT);
                }
                for (int z = 23; z <= 39; z += 3) placeBlock(world, DOT_DECO_DATA, 38, 13, z, chunkBB);
            }
            if (chunkIntersects(chunkBB, 15, 37, 42, 43)) {
                generateBox(world, chunkBB, 21, 0, 37, 36, 0, 43, BASE_GRAY, BASE_GRAY);
                generateWaterBox(world, chunkBB, 21, 1, 37, 36, 14, 43);
                generateBox(world, chunkBB, 21, 12, 37, 36, 12, 39, BASE_GRAY, BASE_GRAY);
                for (int i = 0; i < 4; i++) {
                    generateBox(world, chunkBB, 15 + i, i + 9, 43 - i, 42 - i, i + 9, 43 - i, BASE_LIGHT, BASE_LIGHT);
                }
                for (int x = 21; x <= 36; x += 3) placeBlock(world, DOT_DECO_DATA, x, 13, 38, chunkBB);
            }
        }
    }

    private static final class FitDoubleXRoom implements MonumentRoomFitter {

        @Override
        public boolean fits(RoomDefinition def) {
            return def.hasOpening[DIR_EAST] && !def.connections[DIR_EAST].claimed;
        }

        @Override
        public OceanMonumentPiece create(int dir, RoomDefinition def, Random r) {
            def.claimed = true;
            def.connections[DIR_EAST].claimed = true;
            return new OceanMonumentDoubleXRoom(dir, def);
        }
    }

    private static final class FitDoubleXYRoom implements MonumentRoomFitter {

        @Override
        public boolean fits(RoomDefinition def) {
            if (def.hasOpening[DIR_EAST] && !def.connections[DIR_EAST].claimed
                && def.hasOpening[DIR_UP]
                && !def.connections[DIR_UP].claimed) {
                RoomDefinition east = def.connections[DIR_EAST];
                return east.hasOpening[DIR_UP] && !east.connections[DIR_UP].claimed;
            }
            return false;
        }

        @Override
        public OceanMonumentPiece create(int dir, RoomDefinition def, Random r) {
            def.claimed = true;
            def.connections[DIR_EAST].claimed = true;
            def.connections[DIR_UP].claimed = true;
            def.connections[DIR_EAST].connections[DIR_UP].claimed = true;
            return new OceanMonumentDoubleXYRoom(dir, def);
        }
    }

    private static final class FitDoubleYRoom implements MonumentRoomFitter {

        @Override
        public boolean fits(RoomDefinition def) {
            return def.hasOpening[DIR_UP] && !def.connections[DIR_UP].claimed;
        }

        @Override
        public OceanMonumentPiece create(int dir, RoomDefinition def, Random r) {
            def.claimed = true;
            def.connections[DIR_UP].claimed = true;
            return new OceanMonumentDoubleYRoom(dir, def);
        }
    }

    private static final class FitDoubleYZRoom implements MonumentRoomFitter {

        @Override
        public boolean fits(RoomDefinition def) {
            if (def.hasOpening[DIR_NORTH] && !def.connections[DIR_NORTH].claimed
                && def.hasOpening[DIR_UP]
                && !def.connections[DIR_UP].claimed) {
                RoomDefinition north = def.connections[DIR_NORTH];
                return north.hasOpening[DIR_UP] && !north.connections[DIR_UP].claimed;
            }
            return false;
        }

        @Override
        public OceanMonumentPiece create(int dir, RoomDefinition def, Random r) {
            def.claimed = true;
            def.connections[DIR_NORTH].claimed = true;
            def.connections[DIR_UP].claimed = true;
            def.connections[DIR_NORTH].connections[DIR_UP].claimed = true;
            return new OceanMonumentDoubleYZRoom(dir, def);
        }
    }

    private static final class FitDoubleZRoom implements MonumentRoomFitter {

        @Override
        public boolean fits(RoomDefinition def) {
            return def.hasOpening[DIR_NORTH] && !def.connections[DIR_NORTH].claimed;
        }

        @Override
        public OceanMonumentPiece create(int dir, RoomDefinition def, Random r) {
            RoomDefinition src = def;
            if (!def.hasOpening[DIR_NORTH] || def.connections[DIR_NORTH].claimed) {
                src = def.connections[DIR_SOUTH];
            }
            src.claimed = true;
            src.connections[DIR_NORTH].claimed = true;
            return new OceanMonumentDoubleZRoom(dir, src);
        }
    }

    private static final class FitSimpleTopRoom implements MonumentRoomFitter {

        @Override
        public boolean fits(RoomDefinition def) {
            return !def.hasOpening[DIR_WEST] && !def.hasOpening[DIR_EAST]
                && !def.hasOpening[DIR_NORTH]
                && !def.hasOpening[DIR_SOUTH]
                && !def.hasOpening[DIR_UP];
        }

        @Override
        public OceanMonumentPiece create(int dir, RoomDefinition def, Random r) {
            def.claimed = true;
            return new OceanMonumentSimpleTopRoom(dir, def);
        }
    }

    private static final class FitSimpleRoom implements MonumentRoomFitter {

        @Override
        public boolean fits(RoomDefinition def) {
            return true;
        }

        @Override
        public OceanMonumentPiece create(int dir, RoomDefinition def, Random r) {
            def.claimed = true;
            return new OceanMonumentSimpleRoom(dir, def, r);
        }
    }

    private static final class OceanMonumentCoreRoom extends OceanMonumentPiece {

        OceanMonumentCoreRoom(int dir, RoomDefinition def) {
            super(dir, def, 2, 2, 2);
        }

        @Override
        public void postProcess(World world, Random random, BBox chunkBB) {
            generateBoxOnFillOnly(world, chunkBB, 1, 8, 0, 14, 8, 14, BASE_GRAY);
            generateBox(world, chunkBB, 0, 7, 0, 0, 7, 15, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 15, 7, 0, 15, 7, 15, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 1, 7, 0, 15, 7, 0, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 1, 7, 15, 14, 7, 15, BASE_LIGHT, BASE_LIGHT);
            for (int y = 1; y <= 6; y++) {
                BlockSpec block = (y == 2 || y == 6) ? BASE_GRAY : BASE_LIGHT;
                for (int x = 0; x <= 15; x += 15) {
                    generateBox(world, chunkBB, x, y, 0, x, y, 1, block, block);
                    generateBox(world, chunkBB, x, y, 6, x, y, 9, block, block);
                    generateBox(world, chunkBB, x, y, 14, x, y, 15, block, block);
                }
                generateBox(world, chunkBB, 1, y, 0, 1, y, 0, block, block);
                generateBox(world, chunkBB, 6, y, 0, 9, y, 0, block, block);
                generateBox(world, chunkBB, 14, y, 0, 14, y, 0, block, block);
                generateBox(world, chunkBB, 1, y, 15, 14, y, 15, block, block);
            }
            generateBox(world, chunkBB, 6, 3, 6, 9, 6, 9, BASE_BLACK, BASE_BLACK);
            generateBox(world, chunkBB, 7, 4, 7, 8, 5, 8, GOLD_BLOCK, GOLD_BLOCK);
            for (int y = 3; y <= 6; y += 3) {
                for (int x = 6; x <= 9; x += 3) {
                    placeBlock(world, LAMP_BLOCK, x, y, 6, chunkBB);
                    placeBlock(world, LAMP_BLOCK, x, y, 9, chunkBB);
                }
            }
            generateBox(world, chunkBB, 5, 1, 6, 5, 2, 6, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 5, 1, 9, 5, 2, 9, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 10, 1, 6, 10, 2, 6, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 10, 1, 9, 10, 2, 9, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 6, 1, 5, 6, 2, 5, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 9, 1, 5, 9, 2, 5, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 6, 1, 10, 6, 2, 10, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 9, 1, 10, 9, 2, 10, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 5, 2, 5, 5, 6, 5, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 5, 2, 10, 5, 6, 10, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 10, 2, 5, 10, 6, 5, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 10, 2, 10, 10, 6, 10, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 5, 7, 1, 5, 7, 6, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 10, 7, 1, 10, 7, 6, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 5, 7, 9, 5, 7, 14, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 10, 7, 9, 10, 7, 14, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 1, 7, 5, 6, 7, 5, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 1, 7, 10, 6, 7, 10, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 9, 7, 5, 14, 7, 5, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 9, 7, 10, 14, 7, 10, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 2, 1, 2, 2, 1, 3, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 3, 1, 2, 3, 1, 2, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 13, 1, 2, 13, 1, 3, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 12, 1, 2, 12, 1, 2, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 2, 1, 12, 2, 1, 13, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 3, 1, 13, 3, 1, 13, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 13, 1, 12, 13, 1, 13, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 12, 1, 13, 12, 1, 13, BASE_LIGHT, BASE_LIGHT);
        }
    }

    private static final class OceanMonumentDoubleXRoom extends OceanMonumentPiece {

        OceanMonumentDoubleXRoom(int dir, RoomDefinition def) {
            super(dir, def, 2, 1, 1);
        }

        @Override
        public void postProcess(World world, Random random, BBox chunkBB) {
            RoomDefinition east = roomDefinition.connections[DIR_EAST];
            RoomDefinition west = roomDefinition;
            if (roomDefinition.index / 25 > 0) {
                generateDefaultFloor(world, chunkBB, 8, 0, east.hasOpening[DIR_DOWN]);
                generateDefaultFloor(world, chunkBB, 0, 0, west.hasOpening[DIR_DOWN]);
            }
            if (west.connections[DIR_UP] == null) generateBoxOnFillOnly(world, chunkBB, 1, 4, 1, 7, 4, 6, BASE_GRAY);
            if (east.connections[DIR_UP] == null) generateBoxOnFillOnly(world, chunkBB, 8, 4, 1, 14, 4, 6, BASE_GRAY);
            generateBox(world, chunkBB, 0, 3, 0, 0, 3, 7, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 15, 3, 0, 15, 3, 7, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 1, 3, 0, 15, 3, 0, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 1, 3, 7, 14, 3, 7, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 0, 2, 0, 0, 2, 7, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 15, 2, 0, 15, 2, 7, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 1, 2, 0, 15, 2, 0, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 1, 2, 7, 14, 2, 7, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 0, 1, 0, 0, 1, 7, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 15, 1, 0, 15, 1, 7, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 1, 1, 0, 15, 1, 0, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 1, 1, 7, 14, 1, 7, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 5, 1, 0, 10, 1, 4, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 6, 2, 0, 9, 2, 3, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 5, 3, 0, 10, 3, 4, BASE_LIGHT, BASE_LIGHT);
            placeBlock(world, LAMP_BLOCK, 6, 2, 3, chunkBB);
            placeBlock(world, LAMP_BLOCK, 9, 2, 3, chunkBB);
            if (west.hasOpening[DIR_SOUTH]) generateWaterBox(world, chunkBB, 3, 1, 0, 4, 2, 0);
            if (west.hasOpening[DIR_NORTH]) generateWaterBox(world, chunkBB, 3, 1, 7, 4, 2, 7);
            if (west.hasOpening[DIR_WEST]) generateWaterBox(world, chunkBB, 0, 1, 3, 0, 2, 4);
            if (east.hasOpening[DIR_SOUTH]) generateWaterBox(world, chunkBB, 11, 1, 0, 12, 2, 0);
            if (east.hasOpening[DIR_NORTH]) generateWaterBox(world, chunkBB, 11, 1, 7, 12, 2, 7);
            if (east.hasOpening[DIR_EAST]) generateWaterBox(world, chunkBB, 15, 1, 3, 15, 2, 4);
        }
    }

    private static final class OceanMonumentDoubleXYRoom extends OceanMonumentPiece {

        OceanMonumentDoubleXYRoom(int dir, RoomDefinition def) {
            super(dir, def, 2, 2, 1);
        }

        @Override
        public void postProcess(World world, Random random, BBox chunkBB) {
            RoomDefinition east = roomDefinition.connections[DIR_EAST];
            RoomDefinition west = roomDefinition;
            RoomDefinition westUp = west.connections[DIR_UP];
            RoomDefinition eastUp = east.connections[DIR_UP];
            if (roomDefinition.index / 25 > 0) {
                generateDefaultFloor(world, chunkBB, 8, 0, east.hasOpening[DIR_DOWN]);
                generateDefaultFloor(world, chunkBB, 0, 0, west.hasOpening[DIR_DOWN]);
            }
            if (westUp.connections[DIR_UP] == null) generateBoxOnFillOnly(world, chunkBB, 1, 8, 1, 7, 8, 6, BASE_GRAY);
            if (eastUp.connections[DIR_UP] == null) generateBoxOnFillOnly(world, chunkBB, 8, 8, 1, 14, 8, 6, BASE_GRAY);
            for (int y = 1; y <= 7; y++) {
                BlockSpec block = (y == 2 || y == 6) ? BASE_GRAY : BASE_LIGHT;
                generateBox(world, chunkBB, 0, y, 0, 0, y, 7, block, block);
                generateBox(world, chunkBB, 15, y, 0, 15, y, 7, block, block);
                generateBox(world, chunkBB, 1, y, 0, 15, y, 0, block, block);
                generateBox(world, chunkBB, 1, y, 7, 14, y, 7, block, block);
            }
            generateBox(world, chunkBB, 2, 1, 3, 2, 7, 4, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 3, 1, 2, 4, 7, 2, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 3, 1, 5, 4, 7, 5, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 13, 1, 3, 13, 7, 4, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 11, 1, 2, 12, 7, 2, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 11, 1, 5, 12, 7, 5, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 5, 1, 3, 5, 3, 4, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 10, 1, 3, 10, 3, 4, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 5, 7, 2, 10, 7, 5, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 5, 5, 2, 5, 7, 2, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 10, 5, 2, 10, 7, 2, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 5, 5, 5, 5, 7, 5, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 10, 5, 5, 10, 7, 5, BASE_LIGHT, BASE_LIGHT);
            placeBlock(world, BASE_LIGHT, 6, 6, 2, chunkBB);
            placeBlock(world, BASE_LIGHT, 9, 6, 2, chunkBB);
            placeBlock(world, BASE_LIGHT, 6, 6, 5, chunkBB);
            placeBlock(world, BASE_LIGHT, 9, 6, 5, chunkBB);
            generateBox(world, chunkBB, 5, 4, 3, 6, 4, 4, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 9, 4, 3, 10, 4, 4, BASE_LIGHT, BASE_LIGHT);
            placeBlock(world, LAMP_BLOCK, 5, 4, 2, chunkBB);
            placeBlock(world, LAMP_BLOCK, 5, 4, 5, chunkBB);
            placeBlock(world, LAMP_BLOCK, 10, 4, 2, chunkBB);
            placeBlock(world, LAMP_BLOCK, 10, 4, 5, chunkBB);
            if (west.hasOpening[DIR_SOUTH]) generateWaterBox(world, chunkBB, 3, 1, 0, 4, 2, 0);
            if (west.hasOpening[DIR_NORTH]) generateWaterBox(world, chunkBB, 3, 1, 7, 4, 2, 7);
            if (west.hasOpening[DIR_WEST]) generateWaterBox(world, chunkBB, 0, 1, 3, 0, 2, 4);
            if (east.hasOpening[DIR_SOUTH]) generateWaterBox(world, chunkBB, 11, 1, 0, 12, 2, 0);
            if (east.hasOpening[DIR_NORTH]) generateWaterBox(world, chunkBB, 11, 1, 7, 12, 2, 7);
            if (east.hasOpening[DIR_EAST]) generateWaterBox(world, chunkBB, 15, 1, 3, 15, 2, 4);
            if (westUp.hasOpening[DIR_SOUTH]) generateWaterBox(world, chunkBB, 3, 5, 0, 4, 6, 0);
            if (westUp.hasOpening[DIR_NORTH]) generateWaterBox(world, chunkBB, 3, 5, 7, 4, 6, 7);
            if (westUp.hasOpening[DIR_WEST]) generateWaterBox(world, chunkBB, 0, 5, 3, 0, 6, 4);
            if (eastUp.hasOpening[DIR_SOUTH]) generateWaterBox(world, chunkBB, 11, 5, 0, 12, 6, 0);
            if (eastUp.hasOpening[DIR_NORTH]) generateWaterBox(world, chunkBB, 11, 5, 7, 12, 6, 7);
            if (eastUp.hasOpening[DIR_EAST]) generateWaterBox(world, chunkBB, 15, 5, 3, 15, 6, 4);
        }
    }

    private static final class OceanMonumentDoubleYRoom extends OceanMonumentPiece {

        OceanMonumentDoubleYRoom(int dir, RoomDefinition def) {
            super(dir, def, 1, 2, 1);
        }

        @Override
        public void postProcess(World world, Random random, BBox chunkBB) {
            if (roomDefinition.index / 25 > 0) {
                generateDefaultFloor(world, chunkBB, 0, 0, roomDefinition.hasOpening[DIR_DOWN]);
            }
            RoomDefinition above = roomDefinition.connections[DIR_UP];
            if (above.connections[DIR_UP] == null) generateBoxOnFillOnly(world, chunkBB, 1, 8, 1, 6, 8, 6, BASE_GRAY);
            generateBox(world, chunkBB, 0, 4, 0, 0, 4, 7, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 7, 4, 0, 7, 4, 7, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 1, 4, 0, 6, 4, 0, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 1, 4, 7, 6, 4, 7, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 2, 4, 1, 2, 4, 2, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 1, 4, 2, 1, 4, 2, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 5, 4, 1, 5, 4, 2, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 6, 4, 2, 6, 4, 2, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 2, 4, 5, 2, 4, 6, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 1, 4, 5, 1, 4, 5, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 5, 4, 5, 5, 4, 6, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 6, 4, 5, 6, 4, 5, BASE_LIGHT, BASE_LIGHT);
            RoomDefinition def = roomDefinition;
            for (int y = 1; y <= 5; y += 4) {
                if (def.hasOpening[DIR_SOUTH]) {
                    generateBox(world, chunkBB, 2, y, 0, 2, y + 2, 0, BASE_LIGHT, BASE_LIGHT);
                    generateBox(world, chunkBB, 5, y, 0, 5, y + 2, 0, BASE_LIGHT, BASE_LIGHT);
                    generateBox(world, chunkBB, 3, y + 2, 0, 4, y + 2, 0, BASE_LIGHT, BASE_LIGHT);
                } else {
                    generateBox(world, chunkBB, 0, y, 0, 7, y + 2, 0, BASE_LIGHT, BASE_LIGHT);
                    generateBox(world, chunkBB, 0, y + 1, 0, 7, y + 1, 0, BASE_GRAY, BASE_GRAY);
                }
                if (def.hasOpening[DIR_NORTH]) {
                    generateBox(world, chunkBB, 2, y, 7, 2, y + 2, 7, BASE_LIGHT, BASE_LIGHT);
                    generateBox(world, chunkBB, 5, y, 7, 5, y + 2, 7, BASE_LIGHT, BASE_LIGHT);
                    generateBox(world, chunkBB, 3, y + 2, 7, 4, y + 2, 7, BASE_LIGHT, BASE_LIGHT);
                } else {
                    generateBox(world, chunkBB, 0, y, 7, 7, y + 2, 7, BASE_LIGHT, BASE_LIGHT);
                    generateBox(world, chunkBB, 0, y + 1, 7, 7, y + 1, 7, BASE_GRAY, BASE_GRAY);
                }
                if (def.hasOpening[DIR_WEST]) {
                    generateBox(world, chunkBB, 0, y, 2, 0, y + 2, 2, BASE_LIGHT, BASE_LIGHT);
                    generateBox(world, chunkBB, 0, y, 5, 0, y + 2, 5, BASE_LIGHT, BASE_LIGHT);
                    generateBox(world, chunkBB, 0, y + 2, 3, 0, y + 2, 4, BASE_LIGHT, BASE_LIGHT);
                } else {
                    generateBox(world, chunkBB, 0, y, 0, 0, y + 2, 7, BASE_LIGHT, BASE_LIGHT);
                    generateBox(world, chunkBB, 0, y + 1, 0, 0, y + 1, 7, BASE_GRAY, BASE_GRAY);
                }
                if (def.hasOpening[DIR_EAST]) {
                    generateBox(world, chunkBB, 7, y, 2, 7, y + 2, 2, BASE_LIGHT, BASE_LIGHT);
                    generateBox(world, chunkBB, 7, y, 5, 7, y + 2, 5, BASE_LIGHT, BASE_LIGHT);
                    generateBox(world, chunkBB, 7, y + 2, 3, 7, y + 2, 4, BASE_LIGHT, BASE_LIGHT);
                } else {
                    generateBox(world, chunkBB, 7, y, 0, 7, y + 2, 7, BASE_LIGHT, BASE_LIGHT);
                    generateBox(world, chunkBB, 7, y + 1, 0, 7, y + 1, 7, BASE_GRAY, BASE_GRAY);
                }
                def = above;
            }
        }
    }

    private static final class OceanMonumentDoubleYZRoom extends OceanMonumentPiece {

        OceanMonumentDoubleYZRoom(int dir, RoomDefinition def) {
            super(dir, def, 1, 2, 2);
        }

        @Override
        public void postProcess(World world, Random random, BBox chunkBB) {
            RoomDefinition north = roomDefinition.connections[DIR_NORTH];
            RoomDefinition south = roomDefinition;
            RoomDefinition northUp = north.connections[DIR_UP];
            RoomDefinition southUp = south.connections[DIR_UP];
            if (roomDefinition.index / 25 > 0) {
                generateDefaultFloor(world, chunkBB, 0, 8, north.hasOpening[DIR_DOWN]);
                generateDefaultFloor(world, chunkBB, 0, 0, south.hasOpening[DIR_DOWN]);
            }
            if (southUp.connections[DIR_UP] == null) generateBoxOnFillOnly(world, chunkBB, 1, 8, 1, 6, 8, 7, BASE_GRAY);
            if (northUp.connections[DIR_UP] == null)
                generateBoxOnFillOnly(world, chunkBB, 1, 8, 8, 6, 8, 14, BASE_GRAY);
            for (int y = 1; y <= 7; y++) {
                BlockSpec block = (y == 2 || y == 6) ? BASE_GRAY : BASE_LIGHT;
                generateBox(world, chunkBB, 0, y, 0, 0, y, 15, block, block);
                generateBox(world, chunkBB, 7, y, 0, 7, y, 15, block, block);
                generateBox(world, chunkBB, 1, y, 0, 6, y, 0, block, block);
                generateBox(world, chunkBB, 1, y, 15, 6, y, 15, block, block);
            }
            for (int y = 1; y <= 7; y++) {
                BlockSpec block = (y == 2 || y == 6) ? LAMP_BLOCK : BASE_BLACK;
                generateBox(world, chunkBB, 3, y, 7, 4, y, 8, block, block);
            }
            if (south.hasOpening[DIR_SOUTH]) generateWaterBox(world, chunkBB, 3, 1, 0, 4, 2, 0);
            if (south.hasOpening[DIR_EAST]) generateWaterBox(world, chunkBB, 7, 1, 3, 7, 2, 4);
            if (south.hasOpening[DIR_WEST]) generateWaterBox(world, chunkBB, 0, 1, 3, 0, 2, 4);
            if (north.hasOpening[DIR_NORTH]) generateWaterBox(world, chunkBB, 3, 1, 15, 4, 2, 15);
            if (north.hasOpening[DIR_WEST]) generateWaterBox(world, chunkBB, 0, 1, 11, 0, 2, 12);
            if (north.hasOpening[DIR_EAST]) generateWaterBox(world, chunkBB, 7, 1, 11, 7, 2, 12);
            if (southUp.hasOpening[DIR_SOUTH]) generateWaterBox(world, chunkBB, 3, 5, 0, 4, 6, 0);
            if (southUp.hasOpening[DIR_EAST]) {
                generateWaterBox(world, chunkBB, 7, 5, 3, 7, 6, 4);
                generateBox(world, chunkBB, 5, 4, 2, 6, 4, 5, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 6, 1, 2, 6, 3, 2, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 6, 1, 5, 6, 3, 5, BASE_LIGHT, BASE_LIGHT);
            }
            if (southUp.hasOpening[DIR_WEST]) {
                generateWaterBox(world, chunkBB, 0, 5, 3, 0, 6, 4);
                generateBox(world, chunkBB, 1, 4, 2, 2, 4, 5, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 1, 1, 2, 1, 3, 2, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 1, 1, 5, 1, 3, 5, BASE_LIGHT, BASE_LIGHT);
            }
            if (northUp.hasOpening[DIR_NORTH]) generateWaterBox(world, chunkBB, 3, 5, 15, 4, 6, 15);
            if (northUp.hasOpening[DIR_WEST]) {
                generateWaterBox(world, chunkBB, 0, 5, 11, 0, 6, 12);
                generateBox(world, chunkBB, 1, 4, 10, 2, 4, 13, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 1, 1, 10, 1, 3, 10, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 1, 1, 13, 1, 3, 13, BASE_LIGHT, BASE_LIGHT);
            }
            if (northUp.hasOpening[DIR_EAST]) {
                generateWaterBox(world, chunkBB, 7, 5, 11, 7, 6, 12);
                generateBox(world, chunkBB, 5, 4, 10, 6, 4, 13, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 6, 1, 10, 6, 3, 10, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 6, 1, 13, 6, 3, 13, BASE_LIGHT, BASE_LIGHT);
            }
        }
    }

    private static final class OceanMonumentDoubleZRoom extends OceanMonumentPiece {

        OceanMonumentDoubleZRoom(int dir, RoomDefinition def) {
            super(dir, def, 1, 1, 2);
        }

        @Override
        public void postProcess(World world, Random random, BBox chunkBB) {
            RoomDefinition north = roomDefinition.connections[DIR_NORTH];
            RoomDefinition south = roomDefinition;
            if (roomDefinition.index / 25 > 0) {
                generateDefaultFloor(world, chunkBB, 0, 8, north.hasOpening[DIR_DOWN]);
                generateDefaultFloor(world, chunkBB, 0, 0, south.hasOpening[DIR_DOWN]);
            }
            if (south.connections[DIR_UP] == null) generateBoxOnFillOnly(world, chunkBB, 1, 4, 1, 6, 4, 7, BASE_GRAY);
            if (north.connections[DIR_UP] == null) generateBoxOnFillOnly(world, chunkBB, 1, 4, 8, 6, 4, 14, BASE_GRAY);
            generateBox(world, chunkBB, 0, 3, 0, 0, 3, 15, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 7, 3, 0, 7, 3, 15, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 1, 3, 0, 7, 3, 0, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 1, 3, 15, 6, 3, 15, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 0, 2, 0, 0, 2, 15, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 7, 2, 0, 7, 2, 15, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 1, 2, 0, 7, 2, 0, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 1, 2, 15, 6, 2, 15, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 0, 1, 0, 0, 1, 15, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 7, 1, 0, 7, 1, 15, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 1, 1, 0, 7, 1, 0, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 1, 1, 15, 6, 1, 15, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 1, 1, 1, 1, 1, 2, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 6, 1, 1, 6, 1, 2, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 1, 3, 1, 1, 3, 2, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 6, 3, 1, 6, 3, 2, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 1, 1, 13, 1, 1, 14, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 6, 1, 13, 6, 1, 14, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 1, 3, 13, 1, 3, 14, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 6, 3, 13, 6, 3, 14, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 2, 1, 6, 2, 3, 6, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 5, 1, 6, 5, 3, 6, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 2, 1, 9, 2, 3, 9, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 5, 1, 9, 5, 3, 9, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 3, 2, 6, 4, 2, 6, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 3, 2, 9, 4, 2, 9, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 2, 2, 7, 2, 2, 8, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 5, 2, 7, 5, 2, 8, BASE_LIGHT, BASE_LIGHT);
            placeBlock(world, LAMP_BLOCK, 2, 2, 5, chunkBB);
            placeBlock(world, LAMP_BLOCK, 5, 2, 5, chunkBB);
            placeBlock(world, LAMP_BLOCK, 2, 2, 10, chunkBB);
            placeBlock(world, LAMP_BLOCK, 5, 2, 10, chunkBB);
            placeBlock(world, BASE_LIGHT, 2, 3, 5, chunkBB);
            placeBlock(world, BASE_LIGHT, 5, 3, 5, chunkBB);
            placeBlock(world, BASE_LIGHT, 2, 3, 10, chunkBB);
            placeBlock(world, BASE_LIGHT, 5, 3, 10, chunkBB);
            if (south.hasOpening[DIR_SOUTH]) generateWaterBox(world, chunkBB, 3, 1, 0, 4, 2, 0);
            if (south.hasOpening[DIR_EAST]) generateWaterBox(world, chunkBB, 7, 1, 3, 7, 2, 4);
            if (south.hasOpening[DIR_WEST]) generateWaterBox(world, chunkBB, 0, 1, 3, 0, 2, 4);
            if (north.hasOpening[DIR_NORTH]) generateWaterBox(world, chunkBB, 3, 1, 15, 4, 2, 15);
            if (north.hasOpening[DIR_WEST]) generateWaterBox(world, chunkBB, 0, 1, 11, 0, 2, 12);
            if (north.hasOpening[DIR_EAST]) generateWaterBox(world, chunkBB, 7, 1, 11, 7, 2, 12);
        }
    }

    private static final class OceanMonumentEntryRoom extends OceanMonumentPiece {

        OceanMonumentEntryRoom(int dir, RoomDefinition def) {
            super(dir, def, 1, 1, 1);
        }

        @Override
        public void postProcess(World world, Random random, BBox chunkBB) {
            generateBox(world, chunkBB, 0, 3, 0, 2, 3, 7, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 5, 3, 0, 7, 3, 7, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 0, 2, 0, 1, 2, 7, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 6, 2, 0, 7, 2, 7, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 0, 1, 0, 0, 1, 7, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 7, 1, 0, 7, 1, 7, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 0, 1, 7, 7, 3, 7, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 1, 1, 0, 2, 3, 0, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 5, 1, 0, 6, 3, 0, BASE_LIGHT, BASE_LIGHT);
            if (roomDefinition.hasOpening[DIR_NORTH]) generateWaterBox(world, chunkBB, 3, 1, 7, 4, 2, 7);
            if (roomDefinition.hasOpening[DIR_WEST]) generateWaterBox(world, chunkBB, 0, 1, 3, 1, 2, 4);
            if (roomDefinition.hasOpening[DIR_EAST]) generateWaterBox(world, chunkBB, 6, 1, 3, 7, 2, 4);
        }
    }

    private static final class OceanMonumentPenthouse extends OceanMonumentPiece {

        OceanMonumentPenthouse(int dir, BBox bb) {
            super(dir, bb);
        }

        @Override
        public void postProcess(World world, Random random, BBox chunkBB) {
            generateBox(world, chunkBB, 2, -1, 2, 11, -1, 11, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 0, -1, 0, 1, -1, 11, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 12, -1, 0, 13, -1, 11, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 2, -1, 0, 11, -1, 1, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 2, -1, 12, 11, -1, 13, BASE_GRAY, BASE_GRAY);
            generateBox(world, chunkBB, 0, 0, 0, 0, 0, 13, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 13, 0, 0, 13, 0, 13, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 1, 0, 0, 12, 0, 0, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 1, 0, 13, 12, 0, 13, BASE_LIGHT, BASE_LIGHT);
            for (int i = 2; i <= 11; i += 3) {
                placeBlock(world, LAMP_BLOCK, 0, 0, i, chunkBB);
                placeBlock(world, LAMP_BLOCK, 13, 0, i, chunkBB);
                placeBlock(world, LAMP_BLOCK, i, 0, 0, chunkBB);
            }
            generateBox(world, chunkBB, 2, 0, 3, 4, 0, 9, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 9, 0, 3, 11, 0, 9, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 4, 0, 9, 9, 0, 11, BASE_LIGHT, BASE_LIGHT);
            placeBlock(world, BASE_LIGHT, 5, 0, 8, chunkBB);
            placeBlock(world, BASE_LIGHT, 8, 0, 8, chunkBB);
            placeBlock(world, BASE_LIGHT, 10, 0, 10, chunkBB);
            placeBlock(world, BASE_LIGHT, 3, 0, 10, chunkBB);
            generateBox(world, chunkBB, 3, 0, 3, 3, 0, 7, BASE_BLACK, BASE_BLACK);
            generateBox(world, chunkBB, 10, 0, 3, 10, 0, 7, BASE_BLACK, BASE_BLACK);
            generateBox(world, chunkBB, 6, 0, 10, 7, 0, 10, BASE_BLACK, BASE_BLACK);
            for (int x : new int[] { 3, 10 }) {
                for (int z = 2; z <= 8; z += 3) {
                    generateBox(world, chunkBB, x, 0, z, x, 2, z, BASE_LIGHT, BASE_LIGHT);
                }
            }
            generateBox(world, chunkBB, 5, 0, 10, 5, 2, 10, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 8, 0, 10, 8, 2, 10, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 6, -1, 7, 7, -1, 8, BASE_BLACK, BASE_BLACK);
            generateWaterBox(world, chunkBB, 6, -1, 3, 7, -1, 4);
            spawnElder(world, chunkBB, 6, 1, 6);
        }
    }

    private static final class OceanMonumentSimpleRoom extends OceanMonumentPiece {

        private final int mainDesign;

        OceanMonumentSimpleRoom(int dir, RoomDefinition def, Random random) {
            super(dir, def, 1, 1, 1);
            this.mainDesign = random.nextInt(3);
        }

        @Override
        public void postProcess(World world, Random random, BBox chunkBB) {
            if (roomDefinition.index / 25 > 0) {
                generateDefaultFloor(world, chunkBB, 0, 0, roomDefinition.hasOpening[DIR_DOWN]);
            }
            if (roomDefinition.connections[DIR_UP] == null) {
                generateBoxOnFillOnly(world, chunkBB, 1, 4, 1, 6, 4, 6, BASE_GRAY);
            }
            boolean centerPillar = mainDesign != 0
                && (((roomDefinition.index * 31 + getWorldX(3, 3) * 17 + getWorldZ(3, 3)) & 1) != 0)
                && !roomDefinition.hasOpening[DIR_DOWN]
                && !roomDefinition.hasOpening[DIR_UP]
                && roomDefinition.countOpenings() > 1;
            if (mainDesign == 0) {
                generateBox(world, chunkBB, 0, 1, 0, 2, 1, 2, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 0, 3, 0, 2, 3, 2, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 0, 2, 0, 0, 2, 2, BASE_GRAY, BASE_GRAY);
                generateBox(world, chunkBB, 1, 2, 0, 2, 2, 0, BASE_GRAY, BASE_GRAY);
                placeBlock(world, LAMP_BLOCK, 1, 2, 1, chunkBB);
                generateBox(world, chunkBB, 5, 1, 0, 7, 1, 2, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 5, 3, 0, 7, 3, 2, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 7, 2, 0, 7, 2, 2, BASE_GRAY, BASE_GRAY);
                generateBox(world, chunkBB, 5, 2, 0, 6, 2, 0, BASE_GRAY, BASE_GRAY);
                placeBlock(world, LAMP_BLOCK, 6, 2, 1, chunkBB);
                generateBox(world, chunkBB, 0, 1, 5, 2, 1, 7, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 0, 3, 5, 2, 3, 7, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 0, 2, 5, 0, 2, 7, BASE_GRAY, BASE_GRAY);
                generateBox(world, chunkBB, 1, 2, 7, 2, 2, 7, BASE_GRAY, BASE_GRAY);
                placeBlock(world, LAMP_BLOCK, 1, 2, 6, chunkBB);
                generateBox(world, chunkBB, 5, 1, 5, 7, 1, 7, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 5, 3, 5, 7, 3, 7, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 7, 2, 5, 7, 2, 7, BASE_GRAY, BASE_GRAY);
                generateBox(world, chunkBB, 5, 2, 7, 6, 2, 7, BASE_GRAY, BASE_GRAY);
                placeBlock(world, LAMP_BLOCK, 6, 2, 6, chunkBB);
                if (roomDefinition.hasOpening[DIR_SOUTH]) {
                    generateBox(world, chunkBB, 3, 3, 0, 4, 3, 0, BASE_LIGHT, BASE_LIGHT);
                } else {
                    generateBox(world, chunkBB, 3, 3, 0, 4, 3, 1, BASE_LIGHT, BASE_LIGHT);
                    generateBox(world, chunkBB, 3, 2, 0, 4, 2, 0, BASE_GRAY, BASE_GRAY);
                    generateBox(world, chunkBB, 3, 1, 0, 4, 1, 1, BASE_LIGHT, BASE_LIGHT);
                }
                if (roomDefinition.hasOpening[DIR_NORTH]) {
                    generateBox(world, chunkBB, 3, 3, 7, 4, 3, 7, BASE_LIGHT, BASE_LIGHT);
                } else {
                    generateBox(world, chunkBB, 3, 3, 6, 4, 3, 7, BASE_LIGHT, BASE_LIGHT);
                    generateBox(world, chunkBB, 3, 2, 7, 4, 2, 7, BASE_GRAY, BASE_GRAY);
                    generateBox(world, chunkBB, 3, 1, 6, 4, 1, 7, BASE_LIGHT, BASE_LIGHT);
                }
                if (roomDefinition.hasOpening[DIR_WEST]) {
                    generateBox(world, chunkBB, 0, 3, 3, 0, 3, 4, BASE_LIGHT, BASE_LIGHT);
                } else {
                    generateBox(world, chunkBB, 0, 3, 3, 1, 3, 4, BASE_LIGHT, BASE_LIGHT);
                    generateBox(world, chunkBB, 0, 2, 3, 0, 2, 4, BASE_GRAY, BASE_GRAY);
                    generateBox(world, chunkBB, 0, 1, 3, 1, 1, 4, BASE_LIGHT, BASE_LIGHT);
                }
                if (roomDefinition.hasOpening[DIR_EAST]) {
                    generateBox(world, chunkBB, 7, 3, 3, 7, 3, 4, BASE_LIGHT, BASE_LIGHT);
                } else {
                    generateBox(world, chunkBB, 6, 3, 3, 7, 3, 4, BASE_LIGHT, BASE_LIGHT);
                    generateBox(world, chunkBB, 7, 2, 3, 7, 2, 4, BASE_GRAY, BASE_GRAY);
                    generateBox(world, chunkBB, 6, 1, 3, 7, 1, 4, BASE_LIGHT, BASE_LIGHT);
                }
            } else if (mainDesign == 1) {
                generateBox(world, chunkBB, 2, 1, 2, 2, 3, 2, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 2, 1, 5, 2, 3, 5, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 5, 1, 5, 5, 3, 5, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 5, 1, 2, 5, 3, 2, BASE_LIGHT, BASE_LIGHT);
                placeBlock(world, LAMP_BLOCK, 2, 2, 2, chunkBB);
                placeBlock(world, LAMP_BLOCK, 2, 2, 5, chunkBB);
                placeBlock(world, LAMP_BLOCK, 5, 2, 5, chunkBB);
                placeBlock(world, LAMP_BLOCK, 5, 2, 2, chunkBB);
                generateBox(world, chunkBB, 0, 1, 0, 1, 3, 0, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 0, 1, 1, 0, 3, 1, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 0, 1, 7, 1, 3, 7, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 0, 1, 6, 0, 3, 6, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 6, 1, 7, 7, 3, 7, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 7, 1, 6, 7, 3, 6, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 6, 1, 0, 7, 3, 0, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 7, 1, 1, 7, 3, 1, BASE_LIGHT, BASE_LIGHT);
                placeBlock(world, BASE_GRAY, 1, 2, 0, chunkBB);
                placeBlock(world, BASE_GRAY, 0, 2, 1, chunkBB);
                placeBlock(world, BASE_GRAY, 1, 2, 7, chunkBB);
                placeBlock(world, BASE_GRAY, 0, 2, 6, chunkBB);
                placeBlock(world, BASE_GRAY, 6, 2, 7, chunkBB);
                placeBlock(world, BASE_GRAY, 7, 2, 6, chunkBB);
                placeBlock(world, BASE_GRAY, 6, 2, 0, chunkBB);
                placeBlock(world, BASE_GRAY, 7, 2, 1, chunkBB);
                if (!roomDefinition.hasOpening[DIR_SOUTH]) {
                    generateBox(world, chunkBB, 1, 3, 0, 6, 3, 0, BASE_LIGHT, BASE_LIGHT);
                    generateBox(world, chunkBB, 1, 2, 0, 6, 2, 0, BASE_GRAY, BASE_GRAY);
                    generateBox(world, chunkBB, 1, 1, 0, 6, 1, 0, BASE_LIGHT, BASE_LIGHT);
                }
                if (!roomDefinition.hasOpening[DIR_NORTH]) {
                    generateBox(world, chunkBB, 1, 3, 7, 6, 3, 7, BASE_LIGHT, BASE_LIGHT);
                    generateBox(world, chunkBB, 1, 2, 7, 6, 2, 7, BASE_GRAY, BASE_GRAY);
                    generateBox(world, chunkBB, 1, 1, 7, 6, 1, 7, BASE_LIGHT, BASE_LIGHT);
                }
                if (!roomDefinition.hasOpening[DIR_WEST]) {
                    generateBox(world, chunkBB, 0, 3, 1, 0, 3, 6, BASE_LIGHT, BASE_LIGHT);
                    generateBox(world, chunkBB, 0, 2, 1, 0, 2, 6, BASE_GRAY, BASE_GRAY);
                    generateBox(world, chunkBB, 0, 1, 1, 0, 1, 6, BASE_LIGHT, BASE_LIGHT);
                }
                if (!roomDefinition.hasOpening[DIR_EAST]) {
                    generateBox(world, chunkBB, 7, 3, 1, 7, 3, 6, BASE_LIGHT, BASE_LIGHT);
                    generateBox(world, chunkBB, 7, 2, 1, 7, 2, 6, BASE_GRAY, BASE_GRAY);
                    generateBox(world, chunkBB, 7, 1, 1, 7, 1, 6, BASE_LIGHT, BASE_LIGHT);
                }
            } else {
                generateBox(world, chunkBB, 0, 1, 0, 0, 1, 7, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 7, 1, 0, 7, 1, 7, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 1, 1, 0, 6, 1, 0, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 1, 1, 7, 6, 1, 7, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 0, 2, 0, 0, 2, 7, BASE_BLACK, BASE_BLACK);
                generateBox(world, chunkBB, 7, 2, 0, 7, 2, 7, BASE_BLACK, BASE_BLACK);
                generateBox(world, chunkBB, 1, 2, 0, 6, 2, 0, BASE_BLACK, BASE_BLACK);
                generateBox(world, chunkBB, 1, 2, 7, 6, 2, 7, BASE_BLACK, BASE_BLACK);
                generateBox(world, chunkBB, 0, 3, 0, 0, 3, 7, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 7, 3, 0, 7, 3, 7, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 1, 3, 0, 6, 3, 0, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 1, 3, 7, 6, 3, 7, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 0, 1, 3, 0, 2, 4, BASE_BLACK, BASE_BLACK);
                generateBox(world, chunkBB, 7, 1, 3, 7, 2, 4, BASE_BLACK, BASE_BLACK);
                generateBox(world, chunkBB, 3, 1, 0, 4, 2, 0, BASE_BLACK, BASE_BLACK);
                generateBox(world, chunkBB, 3, 1, 7, 4, 2, 7, BASE_BLACK, BASE_BLACK);
                if (roomDefinition.hasOpening[DIR_SOUTH]) generateWaterBox(world, chunkBB, 3, 1, 0, 4, 2, 0);
                if (roomDefinition.hasOpening[DIR_NORTH]) generateWaterBox(world, chunkBB, 3, 1, 7, 4, 2, 7);
                if (roomDefinition.hasOpening[DIR_WEST]) generateWaterBox(world, chunkBB, 0, 1, 3, 0, 2, 4);
                if (roomDefinition.hasOpening[DIR_EAST]) generateWaterBox(world, chunkBB, 7, 1, 3, 7, 2, 4);
            }
            if (centerPillar) {
                generateBox(world, chunkBB, 3, 1, 3, 4, 1, 4, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 3, 2, 3, 4, 2, 4, BASE_GRAY, BASE_GRAY);
                generateBox(world, chunkBB, 3, 3, 3, 4, 3, 4, BASE_LIGHT, BASE_LIGHT);
            }
        }
    }

    private static final class OceanMonumentSimpleTopRoom extends OceanMonumentPiece {

        OceanMonumentSimpleTopRoom(int dir, RoomDefinition def) {
            super(dir, def, 1, 1, 1);
        }

        @Override
        public void postProcess(World world, Random random, BBox chunkBB) {
            if (roomDefinition.index / 25 > 0) {
                generateDefaultFloor(world, chunkBB, 0, 0, roomDefinition.hasOpening[DIR_DOWN]);
            }
            if (roomDefinition.connections[DIR_UP] == null) {
                generateBoxOnFillOnly(world, chunkBB, 1, 4, 1, 6, 4, 6, BASE_GRAY);
            }
            for (int x = 1; x <= 6; x++) {
                for (int z = 1; z <= 6; z++) {
                    if (random.nextInt(3) != 0) {
                        int y0 = 2 + (random.nextInt(4) == 0 ? 0 : 1);
                        generateBox(world, chunkBB, x, y0, z, x, 3, z, WET_SPONGE, WET_SPONGE);
                    }
                }
            }
            generateBox(world, chunkBB, 0, 1, 0, 0, 1, 7, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 7, 1, 0, 7, 1, 7, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 1, 1, 0, 6, 1, 0, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 1, 1, 7, 6, 1, 7, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 0, 2, 0, 0, 2, 7, BASE_BLACK, BASE_BLACK);
            generateBox(world, chunkBB, 7, 2, 0, 7, 2, 7, BASE_BLACK, BASE_BLACK);
            generateBox(world, chunkBB, 1, 2, 0, 6, 2, 0, BASE_BLACK, BASE_BLACK);
            generateBox(world, chunkBB, 1, 2, 7, 6, 2, 7, BASE_BLACK, BASE_BLACK);
            generateBox(world, chunkBB, 0, 3, 0, 0, 3, 7, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 7, 3, 0, 7, 3, 7, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 1, 3, 0, 6, 3, 0, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 1, 3, 7, 6, 3, 7, BASE_LIGHT, BASE_LIGHT);
            generateBox(world, chunkBB, 0, 1, 3, 0, 2, 4, BASE_BLACK, BASE_BLACK);
            generateBox(world, chunkBB, 7, 1, 3, 7, 2, 4, BASE_BLACK, BASE_BLACK);
            generateBox(world, chunkBB, 3, 1, 0, 4, 2, 0, BASE_BLACK, BASE_BLACK);
            generateBox(world, chunkBB, 3, 1, 7, 4, 2, 7, BASE_BLACK, BASE_BLACK);
            if (roomDefinition.hasOpening[DIR_SOUTH]) generateWaterBox(world, chunkBB, 3, 1, 0, 4, 2, 0);
        }
    }

    private static final class OceanMonumentWingRoom extends OceanMonumentPiece {

        private final int mainDesign;

        OceanMonumentWingRoom(int dir, BBox bb, int randomValue) {
            super(dir, bb);
            this.mainDesign = randomValue & 1;
        }

        @Override
        public void postProcess(World world, Random random, BBox chunkBB) {
            if (mainDesign == 0) {
                for (int i = 0; i < 4; i++) {
                    generateBox(world, chunkBB, 10 - i, 3 - i, 20 - i, 12 + i, 3 - i, 20, BASE_LIGHT, BASE_LIGHT);
                }
                generateBox(world, chunkBB, 7, 0, 6, 15, 0, 16, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 6, 0, 6, 6, 3, 20, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 16, 0, 6, 16, 3, 20, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 7, 1, 7, 7, 1, 20, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 15, 1, 7, 15, 1, 20, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 7, 1, 6, 9, 3, 6, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 13, 1, 6, 15, 3, 6, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 8, 1, 7, 9, 1, 7, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 13, 1, 7, 14, 1, 7, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 9, 0, 5, 13, 0, 5, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 10, 0, 7, 12, 0, 7, BASE_BLACK, BASE_BLACK);
                generateBox(world, chunkBB, 8, 0, 10, 8, 0, 12, BASE_BLACK, BASE_BLACK);
                generateBox(world, chunkBB, 14, 0, 10, 14, 0, 12, BASE_BLACK, BASE_BLACK);
                for (int z = 18; z >= 7; z -= 3) {
                    placeBlock(world, LAMP_BLOCK, 6, 3, z, chunkBB);
                    placeBlock(world, LAMP_BLOCK, 16, 3, z, chunkBB);
                }
                placeBlock(world, LAMP_BLOCK, 10, 0, 10, chunkBB);
                placeBlock(world, LAMP_BLOCK, 12, 0, 10, chunkBB);
                placeBlock(world, LAMP_BLOCK, 10, 0, 12, chunkBB);
                placeBlock(world, LAMP_BLOCK, 12, 0, 12, chunkBB);
                placeBlock(world, LAMP_BLOCK, 8, 3, 6, chunkBB);
                placeBlock(world, LAMP_BLOCK, 14, 3, 6, chunkBB);
                placeBlock(world, BASE_LIGHT, 4, 2, 4, chunkBB);
                placeBlock(world, LAMP_BLOCK, 4, 1, 4, chunkBB);
                placeBlock(world, BASE_LIGHT, 4, 0, 4, chunkBB);
                placeBlock(world, BASE_LIGHT, 18, 2, 4, chunkBB);
                placeBlock(world, LAMP_BLOCK, 18, 1, 4, chunkBB);
                placeBlock(world, BASE_LIGHT, 18, 0, 4, chunkBB);
                placeBlock(world, BASE_LIGHT, 4, 2, 18, chunkBB);
                placeBlock(world, LAMP_BLOCK, 4, 1, 18, chunkBB);
                placeBlock(world, BASE_LIGHT, 4, 0, 18, chunkBB);
                placeBlock(world, BASE_LIGHT, 18, 2, 18, chunkBB);
                placeBlock(world, LAMP_BLOCK, 18, 1, 18, chunkBB);
                placeBlock(world, BASE_LIGHT, 18, 0, 18, chunkBB);
                placeBlock(world, BASE_LIGHT, 9, 7, 20, chunkBB);
                placeBlock(world, BASE_LIGHT, 13, 7, 20, chunkBB);
                generateBox(world, chunkBB, 6, 0, 21, 7, 4, 21, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 15, 0, 21, 16, 4, 21, BASE_LIGHT, BASE_LIGHT);
                spawnElder(world, chunkBB, 11, 2, 16);
            } else {
                generateBox(world, chunkBB, 9, 3, 18, 13, 3, 20, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 9, 0, 18, 9, 2, 18, BASE_LIGHT, BASE_LIGHT);
                generateBox(world, chunkBB, 13, 0, 18, 13, 2, 18, BASE_LIGHT, BASE_LIGHT);
                for (int x : new int[] { 9, 13 }) {
                    placeBlock(world, BASE_LIGHT, x, 6, 20, chunkBB);
                    placeBlock(world, LAMP_BLOCK, x, 5, 20, chunkBB);
                    placeBlock(world, BASE_LIGHT, x, 4, 20, chunkBB);
                }
                generateBox(world, chunkBB, 7, 3, 7, 15, 3, 14, BASE_LIGHT, BASE_LIGHT);
                for (int x : new int[] { 10, 12 }) {
                    generateBox(world, chunkBB, x, 0, 10, x, 6, 10, BASE_LIGHT, BASE_LIGHT);
                    generateBox(world, chunkBB, x, 0, 12, x, 6, 12, BASE_LIGHT, BASE_LIGHT);
                    placeBlock(world, LAMP_BLOCK, x, 0, 10, chunkBB);
                    placeBlock(world, LAMP_BLOCK, x, 0, 12, chunkBB);
                    placeBlock(world, LAMP_BLOCK, x, 4, 10, chunkBB);
                    placeBlock(world, LAMP_BLOCK, x, 4, 12, chunkBB);
                }
                for (int x : new int[] { 8, 14 }) {
                    generateBox(world, chunkBB, x, 0, 7, x, 2, 7, BASE_LIGHT, BASE_LIGHT);
                    generateBox(world, chunkBB, x, 0, 14, x, 2, 14, BASE_LIGHT, BASE_LIGHT);
                }
                generateBox(world, chunkBB, 8, 3, 8, 8, 3, 13, BASE_BLACK, BASE_BLACK);
                generateBox(world, chunkBB, 14, 3, 8, 14, 3, 13, BASE_BLACK, BASE_BLACK);
                spawnElder(world, chunkBB, 11, 5, 13);
            }
        }
    }
}
