package com.marrybye.oceansandcaves.common.block;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.fluid.FluidlogManager;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Sponge with wet and dry states. A dry sponge performs the 26.4 breadth-first water absorption: a 6-block-deep BFS
 * limited to 64 water cells that removes flowing/source water and water plants and drains waterlogged cells. Wet
 * sponges
 * dry instantly in the Nether.
 */
public class BlockSponge extends Block {

    public static final int DRY = 0;
    public static final int WET = 1;

    private static final int MAX_DEPTH = 6;
    /** 26.4 stops at 65 cells and counts the sponge itself. */
    private static final int MAX_COUNT = 64;

    private static boolean absorbing;

    @SideOnly(Side.CLIENT)
    private IIcon dryIcon;
    @SideOnly(Side.CLIENT)
    private IIcon wetIcon;

    public BlockSponge() {
        super(Material.sponge);
        setHardness(0.6F);
        setStepSound(soundTypeGrass);
        setTickRandomly(true);
    }

    @Override
    public int damageDropped(int meta) {
        return meta;
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        handleSpongeAdded(world, x, y, z);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbour) {
        handleSpongeNeighborChange(world, x, y, z);
    }

    /** Shared by Oceans And Caves' sponge block and the vanilla sponge block mixin. */
    public static void handleSpongeAdded(World world, int x, int y, int z) {
        if (world.isRemote) return;
        int meta = world.getBlockMetadata(x, y, z);
        if (meta == WET) {
            if (world.provider.isHellWorld) dryWetSponge(world, x, y, z);
        } else {
            tryAbsorbWater(world, x, y, z);
        }
    }

    /** Shared by Oceans And Caves' sponge block and the vanilla sponge block mixin. */
    public static void handleSpongeNeighborChange(World world, int x, int y, int z) {
        if (world.isRemote) return;
        int meta = world.getBlockMetadata(x, y, z);
        if (meta == DRY) {
            tryAbsorbWater(world, x, y, z);
        } else if (world.provider.isHellWorld) {
            dryWetSponge(world, x, y, z);
        }
    }

    public static void dryWetSponge(World world, int x, int y, int z) {
        if (world.isRemote || world.getBlockMetadata(x, y, z) != WET) return;
        if (world.getBlock(x, y, z) == Blocks.sponge) {
            // Replace the vanilla block so the dry state uses the mod's dry sponge texture and drops.
            world.setBlock(x, y, z, ModBlocks.sponge, DRY, 3);
        } else {
            world.setBlockMetadataWithNotify(x, y, z, DRY, 2);
        }
        world.playSoundEffect(
            x + 0.5D,
            y + 0.5D,
            z + 0.5D,
            "oceansandcaves:block.wet_sponge.dries",
            1.0F,
            (1.0F + world.rand.nextFloat() * 0.2F) * 0.7F);
        spawnDryingEffects(world, x, y, z);
    }

    private static void spawnDryingEffects(World world, int x, int y, int z) {
        if (world.isRemote) {
            for (int i = 0; i < 8; i++) {
                world.spawnParticle(
                    "smoke",
                    x + world.rand.nextDouble(),
                    y + world.rand.nextDouble(),
                    z + world.rand.nextDouble(),
                    0.0D,
                    0.0D,
                    0.0D);
            }
        } else if (world instanceof net.minecraft.world.WorldServer) {
            ((net.minecraft.world.WorldServer) world)
                .func_147487_a("smoke", x + 0.5D, y + 0.5D, z + 0.5D, 8, 0.5D, 0.5D, 0.5D, 0.0D);
        }
    }

    @Override
    public void updateTick(World world, int x, int y, int z, java.util.Random random) {
        if (!world.isRemote && world.getBlockMetadata(x, y, z) == DRY) {
            tryAbsorbWater(world, x, y, z);
        }
    }

    private static void tryAbsorbWater(World world, int x, int y, int z) {
        if (world.isRemote || world.getBlockMetadata(x, y, z) != DRY) return;
        // Draining a cell updates the neighbours, which leads back here while the sponge is still dry. During world
        // generation liquids also flow within the same call, and that chain would never end.
        if (absorbing || world.scheduledUpdatesAreImmediate) return;
        boolean absorbed;
        absorbing = true;
        try {
            absorbed = removeWaterBreadthFirstSearch(world, x, y, z);
        } finally {
            absorbing = false;
        }
        if (absorbed) {
            Block current = world.getBlock(x, y, z);
            if (current == Blocks.sponge) {
                // Replace the vanilla block so the wet state uses the mod's wet sponge texture and drops.
                world.setBlock(x, y, z, ModBlocks.sponge, WET, 3);
            } else {
                world.setBlockMetadataWithNotify(x, y, z, WET, 2);
            }
            world.playSoundEffect(x + 0.5D, y + 0.5D, z + 0.5D, "oceansandcaves:block.sponge.absorb", 1.0F, 1.0F);
        }
    }

    /**
     * BFS over the 6-neighbourhood starting at the sponge cell: expands water cells up to Manhattan depth 6 and
     * processes at most 64 of them. Waterloggable blocks containing water are drained and kelp/seagrass/coral plants
     * are dropped like 26.4 sponge removal.
     */
    private static boolean removeWaterBreadthFirstSearch(World world, int x, int y, int z) {
        final int maxNodes = MAX_COUNT;
        java.util.ArrayDeque<int[]> queue = new java.util.ArrayDeque<>();
        java.util.HashSet<Long> visited = new java.util.HashSet<>();
        queue.add(new int[] { x, y, z, 0 });
        visited.add(pack(x, y, z));
        int processed = 0;
        int removed = 0;
        int[][] dirs = { { 1, 0, 0 }, { -1, 0, 0 }, { 0, 1, 0 }, { 0, -1, 0 }, { 0, 0, 1 }, { 0, 0, -1 } };
        while (!queue.isEmpty() && processed < maxNodes) {
            int[] node = queue.poll();
            int nx = node[0];
            int ny = node[1];
            int nz = node[2];
            int depth = node[3];
            boolean isStart = nx == x && ny == y && nz == z;
            boolean isWaterCell = false;
            if (!isStart) {
                if (ny < 0 || ny > 255 || !world.blockExists(nx, ny, nz)) continue;
                Block block = world.getBlock(nx, ny, nz);
                if (block.getMaterial() == Material.water) {
                    if (block == Blocks.water || block == Blocks.flowing_water) {
                        // Flag 3 notifies neighbouring liquids so the water left around the drained pocket starts
                        // flowing back in instead of standing still around an air hole.
                        world.setBlock(nx, ny, nz, Blocks.air, 0, 3);
                        removed++;
                        isWaterCell = true;
                    } else if (block instanceof IWaterCellBlock || block == ModBlocks.kelp
                        || block == ModBlocks.seagrass) {
                            if (block == ModBlocks.bubbleColumn) {
                                world.setBlock(nx, ny, nz, Blocks.air, 0, 3);
                            } else {
                                block.dropBlockAsItem(world, nx, ny, nz, world.getBlockMetadata(nx, ny, nz), 0);
                                world.setBlock(nx, ny, nz, Blocks.air, 0, 3);
                            }
                            removed++;
                            isWaterCell = true;
                        } else {
                            // Unknown water-material block (modded liquid): clear it too so no water remains.
                            world.setBlock(nx, ny, nz, Blocks.air, 0, 3);
                            removed++;
                            isWaterCell = true;
                        }
                } else if (FluidlogManager.isWaterlogged(world, nx, ny, nz)) {
                    FluidlogManager.setWaterLevel(world, nx, ny, nz, -1);
                    removed++;
                    isWaterCell = true;
                }
                if (!isWaterCell) continue;
                processed++;
                if (processed > maxNodes) break;
            }
            if (isStart || isWaterCell) {
                if (depth >= MAX_DEPTH) continue;
                for (int[] dir : dirs) {
                    int tx = nx + dir[0];
                    int ty = ny + dir[1];
                    int tz = nz + dir[2];
                    if (ty < 0 || ty > 255) continue;
                    long key = pack(tx, ty, tz);
                    if (!visited.add(key)) continue;
                    queue.add(new int[] { tx, ty, tz, depth + 1 });
                }
            }
        }
        return removed > 0;
    }

    private static long pack(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    @Override
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        list.add(new ItemStack(item, 1, DRY));
        list.add(new ItemStack(item, 1, WET));
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        dryIcon = register.registerIcon("oceansandcaves:sponge");
        wetIcon = register.registerIcon("oceansandcaves:wet_sponge");
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        return meta == WET ? wetIcon : dryIcon;
    }
}
