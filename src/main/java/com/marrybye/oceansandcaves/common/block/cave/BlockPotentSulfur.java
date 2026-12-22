package com.marrybye.oceansandcaves.common.block.cave;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.OceansAndCaves;
import com.marrybye.oceansandcaves.common.block.BlockBubbleColumn;
import com.marrybye.oceansandcaves.common.fluid.FluidlogManager;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * 26.4 {@code PotentSulfurBlock}. Under a water source it gives off noxious gas; magma below makes it a geyser that
 * erupts from time to time and a lava source one that never stops. The depth of the water, one to four blocks, sets
 * the height.
 */
public class BlockPotentSulfur extends BlockContainer {

    public static final int DRY = 0;
    public static final int WET = 1;
    public static final int DORMANT = 2;
    public static final int ERUPTING = 3;
    public static final int CONTINUOUS = 4;

    public BlockPotentSulfur() {
        super(Material.rock);
        setHardness(1.5F);
        setResistance(10.0F);
        setHarvestLevel("pickaxe", 0);
        setStepSound(CaveSound.POTENT_SULFUR);
        setBlockTextureName("oceansandcaves:potent_sulfur");
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityPotentSulfur();
    }

    @Override
    public int getRenderType() {
        return 0;
    }

    static boolean isWaterSource(World world, int x, int y, int z) {
        return FluidlogManager.getLiquidLevel(world, x, y, z) == 0;
    }

    /** State that fits the blocks around. */
    private static int findState(World world, int x, int y, int z, int current) {
        if (!isWaterSource(world, x, y + 1, z)) return DRY;
        Block below = world.getBlock(x, y - 1, z);
        if (below.getMaterial() == Material.lava && world.getBlockMetadata(x, y - 1, z) == 0) return CONTINUOUS;
        if (BlockBubbleColumn.isBubbleDownSource(below)) return current == ERUPTING ? ERUPTING : DORMANT;
        return WET;
    }

    static void update(World world, int x, int y, int z) {
        int current = world.getBlockMetadata(x, y, z);
        int state = findState(world, x, y, z, current);
        if (state == current) return;
        if (state == DORMANT && world.getTileEntity(x, y, z) instanceof TileEntityPotentSulfur sulfur) {
            sulfur.resetCountdown();
        }
        setState(world, x, y, z, state);
    }

    static void setState(World world, int x, int y, int z, int state) {
        world.setBlockMetadataWithNotify(x, y, z, state, 3);
        if (state < ERUPTING) return;
        world.playSoundEffect(
            x + 0.5D,
            y + 0.5D,
            z + 0.5D,
            state == CONTINUOUS ? "oceansandcaves:block.potent_sulfur.geyser_continuous_eruption"
                : "oceansandcaves:block.potent_sulfur.geyser_eruption",
            1.0F,
            1.0F);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbour) {
        if (!world.isRemote) update(world, x, y, z);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void randomDisplayTick(World world, int x, int y, int z, Random random) {
        if (world.getBlockMetadata(x, y, z) == DRY || !isWaterSource(world, x, y + 1, z)) return;
        for (int i = 0; i < 2; i++) {
            OceansAndCaves.proxy
                .spawnSulfurBubble(world, x + random.nextFloat(), y + 1 + random.nextFloat(), z + random.nextFloat());
        }
        if (random.nextInt(10) == 0) {
            world.playSound(x, y, z, "oceansandcaves:block.potent_sulfur.noxious_gas", 1.0F, 1.0F, false);
        }
    }
}
