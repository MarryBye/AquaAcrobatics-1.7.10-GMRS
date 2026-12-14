package com.marrybye.aquaacrobatics.common.block;

import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.marrybye.aquaacrobatics.config.ConfigHandler;
import com.marrybye.aquaacrobatics.entity.IBubbleColumnInteractable;

import cpw.mods.fml.common.registry.GameData;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Direct port of Minecraft 26.4 {@code BubbleColumnBlock}.
 *
 * <ul>
 * <li>Metadata {@link #UP} (0): {@code DRAG_DOWN = false} — created above Soul Sand, pushes entities/items/boats up and
 * replenishes air.</li>
 * <li>Metadata {@link #DOWN} (1): {@code DRAG_DOWN = true} — created above any Magma block (ours or modded, e.g. Et
 * Futurum Requiem), pulls entities/items/boats down and replenishes air.</li>
 * </ul>
 */
public class BlockBubbleColumn extends Block implements IWaterCellBlock {

    public static final int UP = 0;
    public static final int DOWN = 1;
    private static final int CHECK_PERIOD = 5;

    private static final Map<Block, Boolean> MAGMA_CACHE = new IdentityHashMap<>();
    private static final Map<Block, Boolean> SOUL_SAND_CACHE = new IdentityHashMap<>();
    private static Block cachedPreferredMagma;
    private static boolean preferredMagmaResolved;

    @SideOnly(Side.CLIENT)
    private IIcon icon;

    public BlockBubbleColumn() {
        super(Material.water);
        setHardness(0.0F);
        setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
        setLightOpacity(0);
        setTickRandomly(false);
    }

    public static boolean isEnabled() {
        return ConfigHandler.MiscellaneousConfig.bubbleColumns;
    }

    /** Matches vanilla Soul Sand and any modded soul-sand variant. */
    public static boolean isBubbleUpSource(Block block) {
        if (block == null || block == Blocks.air) return false;
        if (block == Blocks.soul_sand) return true;
        Boolean cached = SOUL_SAND_CACHE.get(block);
        if (cached != null) return cached;
        String reg = GameData.getBlockRegistry()
            .getNameForObject(block);
        boolean match = reg != null && reg.toLowerCase(Locale.ROOT)
            .contains("soul_sand");
        SOUL_SAND_CACHE.put(block, match);
        return match;
    }

    /** Matches Aqua Acrobatics' magma block as well as magma blocks from other mods (e.g. Et Futurum Requiem). */
    public static boolean isBubbleDownSource(Block block) {
        if (block == null || block == Blocks.air) return false;
        if (ModBlocks.magmaBlock != null && block == ModBlocks.magmaBlock) return true;
        if (block instanceof BlockMagma) return true;
        Boolean cached = MAGMA_CACHE.get(block);
        if (cached != null) return cached;
        boolean match = false;
        String reg = GameData.getBlockRegistry()
            .getNameForObject(block);
        if (reg != null) {
            String lower = reg.toLowerCase(Locale.ROOT);
            if (lower.contains("magma") && !lower.contains("cream") && !lower.contains("fluid")) {
                match = true;
            }
        }
        if (!match) {
            String unloc = block.getUnlocalizedName();
            if (unloc != null && unloc.toLowerCase(Locale.ROOT)
                .contains("magma")) {
                match = true;
            }
        }
        MAGMA_CACHE.put(block, match);
        return match;
    }

    /**
     * Returns Aqua Acrobatics' magma block if enabled, or falls back to any installed modded magma block (such as Et
     * Futurum Requiem's magma) so ocean magma generation still works when our magma block is disabled.
     */
    public static Block getPreferredMagmaBlock() {
        if (ModBlocks.magmaBlock != null) return ModBlocks.magmaBlock;
        if (preferredMagmaResolved) return cachedPreferredMagma;
        preferredMagmaResolved = true;
        for (Object obj : Block.blockRegistry) {
            if (obj instanceof Block b && isBubbleDownSource(b) && b.isOpaqueCube()) {
                cachedPreferredMagma = b;
                return b;
            }
        }
        return null;
    }

    public static boolean canOccupy(World world, int x, int y, int z) {
        if (y <= 0 || y >= 255) return false;
        Block b = world.getBlock(x, y, z);
        if (b == ModBlocks.bubbleColumn) return true;
        return (b == Blocks.water || b == Blocks.flowing_water) && world.getBlockMetadata(x, y, z) == 0;
    }

    /** Exact port of Minecraft 26.4 {@code BubbleColumnBlock.updateColumn}. */
    public static void updateColumn(World world, int x, int y, int z) {
        if (world.isRemote || y <= 0 || y >= 255) return;
        if (!canOccupy(world, x, y, z)) return;

        Block below = world.getBlock(x, y - 1, z);
        Block targetBlock;
        int targetMeta;
        if (!isEnabled()) {
            targetBlock = Blocks.water;
            targetMeta = 0;
        } else if (below == ModBlocks.bubbleColumn) {
            targetBlock = ModBlocks.bubbleColumn;
            targetMeta = world.getBlockMetadata(x, y - 1, z) & 1;
        } else if (isBubbleUpSource(below)) {
            targetBlock = ModBlocks.bubbleColumn;
            targetMeta = UP;
        } else if (isBubbleDownSource(below)) {
            targetBlock = ModBlocks.bubbleColumn;
            targetMeta = DOWN;
        } else {
            targetBlock = Blocks.water;
            targetMeta = 0;
        }

        int cy = y;
        while (cy < 255 && canOccupy(world, x, cy, z)) {
            Block cur = world.getBlock(x, cy, z);
            int curMeta = world.getBlockMetadata(x, cy, z);
            if (targetBlock == Blocks.water && cur != ModBlocks.bubbleColumn) {
                // Already normal water (static or flowing) — never overwrite Blocks.flowing_water back to
                // Blocks.water, or scheduled vanilla liquid flow ticks get cancelled before refilling air holes.
                cy++;
                continue;
            }
            if (cur == targetBlock && curMeta == targetMeta) {
                cy++;
                continue;
            }
            if (!world.setBlock(x, cy, z, targetBlock, targetMeta, 2)) {
                return;
            }
            cy++;
        }
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public int getRenderType() {
        return AquaRenderTypes.bubbleColumn;
    }

    @Override
    public int getRenderBlockPass() {
        return 1;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return null;
    }

    @Override
    public boolean canCollideCheck(int meta, boolean hitIfLiquid) {
        // Exact 26.4 BubbleColumnBlock.getShape() = Shapes.empty(): cannot be targeted or broken by hand,
        // while an empty bucket (hitIfLiquid == true) can still scoop water just like vanilla water.
        return hitIfLiquid;
    }

    @Override
    public boolean isReplaceable(IBlockAccess world, int x, int y, int z) {
        return true;
    }

    @Override
    public net.minecraft.item.Item getItemDropped(int meta, Random random, int fortune) {
        return null;
    }

    @Override
    public int quantityDropped(Random random) {
        return 0;
    }

    @Override
    public boolean getBlocksMovement(IBlockAccess world, int x, int y, int z) {
        return false;
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        if (!world.isRemote) {
            world.scheduleBlockUpdate(x, y, z, this, CHECK_PERIOD);
        }
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbour) {
        if (!world.isRemote) {
            world.scheduleBlockUpdate(x, y, z, this, CHECK_PERIOD);
        }
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        updateColumn(world, x, y, z);
    }

    @Override
    public void onEntityCollidedWithBlock(World world, int x, int y, int z, Entity entity) {
        if (!isEnabled()) return;
        // Exact 26.4 LivingEntity.baseTick: standing in any bubble column replenishes oxygen underwater.
        if (entity instanceof EntityLivingBase) {
            int air = entity.getAir();
            if (air < 300) {
                entity.setAir(Math.min(300, air + 10));
            }
        }
        if (!(entity instanceof IBubbleColumnInteractable interactable)) return;
        boolean dragDown = (world.getBlockMetadata(x, y, z) & 1) == DOWN;
        Block above = world.getBlock(x, y + 1, z);
        boolean nothingAbove = above.getCollisionBoundingBoxFromPool(world, x, y + 1, z) == null
            && above.getMaterial() != Material.water;
        if (nothingAbove) {
            interactable.onEnterBubbleColumnWithAirAbove(dragDown);
            if (world.isRemote && world.rand.nextInt(3) == 0) {
                world.spawnParticle(
                    "splash",
                    x + world.rand.nextDouble(),
                    y + 1.0D,
                    z + world.rand.nextDouble(),
                    0.0D,
                    0.0D,
                    0.0D);
            }
        } else {
            interactable.onEnterBubbleColumn(dragDown);
        }
    }

    @Override
    public int getLightOpacity(IBlockAccess world, int x, int y, int z) {
        return 1;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        icon = register.registerIcon("minecraft:water_still");
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        return icon;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void randomDisplayTick(World world, int x, int y, int z, Random random) {
        if (!isEnabled()) return;
        boolean up = (world.getBlockMetadata(x, y, z) & 1) == UP;
        com.marrybye.aquaacrobatics.client.particle.BubbleColumnParticles.spawn(world, x, y, z, up, random);
        if (random.nextInt(200) == 0) {
            world.playSound(
                x + 0.5D,
                y + 0.5D,
                z + 0.5D,
                up ? "aquaacrobatics:block.bubble_column.upwards_ambient"
                    : "aquaacrobatics:block.bubble_column.whirlpool_ambient",
                0.2F + random.nextFloat() * 0.2F,
                0.9F + random.nextFloat() * 0.15F,
                false);
        }
    }

    @Override
    public boolean shouldSideBeRendered(IBlockAccess world, int x, int y, int z, int side) {
        Block block = world.getBlock(x, y, z);
        if (block == this || block.getMaterial() == Material.water) return false;
        return super.shouldSideBeRendered(world, x, y, z, side);
    }
}
