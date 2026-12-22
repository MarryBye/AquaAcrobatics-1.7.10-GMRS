package com.marrybye.oceansandcaves.common.block.cave;

import java.util.List;
import java.util.Random;

import net.minecraft.block.BlockBreakable;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Brittle ice, and the brittle crust of the hot caves: cracks in four steps under whoever stands on it and then breaks
 * together with its neighbours. The low
 * two bits of the metadata are the age, bit 2 is the pause between two cracks.
 */
public class BlockBrittleIce extends BlockBreakable {

    private static final int MAX_AGE = 3;
    private static final int PAUSE = 4;
    private static final int PAUSE_TICKS = 24;

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    private final String texture;
    private final String crackSound;
    private final boolean ice;

    /** @param ice false for the crust over the lava of the hot caves */
    public BlockBrittleIce(boolean ice) {
        super(
            ice ? "oceansandcaves:brittle_ice_0" : "oceansandcaves:brittle_crust_0",
            ice ? Material.ice : Material.rock,
            false);
        this.ice = ice;
        texture = ice ? "oceansandcaves:brittle_ice_" : "oceansandcaves:brittle_crust_";
        crackSound = ice ? "oceansandcaves:block.brittle_ice.crack" : "dig.stone";
        if (ice) slipperiness = 0.98F;
        setHardness(0.5F);
        setStepSound(ice ? CaveSound.BRITTLE_ICE : soundTypeStone);
        setLightOpacity(1);
    }

    /** Slightly lower than a block, so that the game reports who stands on it every tick. */
    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return AxisAlignedBB.getBoundingBox(x, y, z, x + 1.0D, y + 0.99D, z + 1.0D);
    }

    @Override
    public void onEntityCollidedWithBlock(World world, int x, int y, int z, Entity entity) {
        if (world.isRemote || !(entity instanceof EntityLivingBase) || !entity.onGround) return;
        if (!(entity instanceof EntityPlayer) && !world.getGameRules()
            .getGameRuleBooleanValue("mobGriefing")) return;
        int meta = world.getBlockMetadata(x, y, z);
        if ((meta & PAUSE) == 0 && crack(world, x, y, z, meta)) {
            for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
                int nx = x + side.offsetX;
                int ny = y + side.offsetY;
                int nz = z + side.offsetZ;
                if (world.getBlock(nx, ny, nz) == this) crack(world, nx, ny, nz, world.getBlockMetadata(nx, ny, nz));
            }
        }
    }

    /** @return true when the ice broke */
    private boolean crack(World world, int x, int y, int z, int meta) {
        int age = meta & 3;
        if (age >= MAX_AGE) {
            world.func_147480_a(x, y, z, false);
            return true;
        }
        world.setBlockMetadataWithNotify(x, y, z, age + 1 | PAUSE, 2);
        world.playSoundEffect(x + 0.5D, y + 0.5D, z + 0.5D, crackSound, 1.0F, 1.0F);
        world.scheduleBlockUpdate(x, y, z, this, PAUSE_TICKS);
        return false;
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        int meta = world.getBlockMetadata(x, y, z);
        if (!world.isRemote && (meta & PAUSE) != 0) world.setBlockMetadataWithNotify(x, y, z, meta & 3, 4);
    }

    @Override
    public int getMobilityFlag() {
        return 1;
    }

    @Override
    public int quantityDropped(Random random) {
        return 0;
    }

    @Override
    protected boolean canSilkHarvest() {
        return true;
    }

    @Override
    protected ItemStack createStackedBlock(int meta) {
        return new ItemStack(this);
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    @Override
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        list.add(new ItemStack(item, 1, 0));
    }

    @SideOnly(Side.CLIENT)
    @Override
    public int getRenderBlockPass() {
        return ice ? 1 : 0;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        icons = new IIcon[MAX_AGE + 1];
        for (int age = 0; age <= MAX_AGE; age++) icons[age] = register.registerIcon(texture + age);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        return icons[meta & 3];
    }
}
