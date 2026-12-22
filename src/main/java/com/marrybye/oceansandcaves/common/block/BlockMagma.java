package com.marrybye.oceansandcaves.common.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class BlockMagma extends Block {

    @SideOnly(Side.CLIENT)
    private IIcon icon;

    public BlockMagma() {
        super(Material.rock);
        setHardness(0.5F);
        setResistance(0.5F);
        setStepSound(soundTypeStone);
        setLightLevel(0.2F);
        setTickRandomly(true);
    }

    @Override
    public void updateTick(World world, int x, int y, int z, java.util.Random random) {
        if (!BlockBubbleColumn.isEnabled()) return;
        BlockBubbleColumn.updateColumn(world, x, y + 1, z);
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        if (!world.isRemote && BlockBubbleColumn.isEnabled()) {
            world.scheduleBlockUpdate(x, y, z, this, 5);
        }
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbour) {
        if (!world.isRemote && BlockBubbleColumn.isEnabled()) {
            world.scheduleBlockUpdate(x, y, z, this, 5);
        }
    }

    @Override
    public void onEntityWalking(World world, int x, int y, int z, Entity entity) {
        if (!world.isRemote && entity instanceof EntityLivingBase && !entity.isSneaking() && !entity.isImmuneToFire()) {
            entity.attackEntityFrom(DamageSource.onFire, 1.0F);
        }
    }

    @Override
    public void onEntityCollidedWithBlock(World world, int x, int y, int z, Entity entity) {
        if (!world.isRemote && entity instanceof EntityLivingBase
            && entity.onGround
            && !entity.isSneaking()
            && !entity.isImmuneToFire()) {
            entity.attackEntityFrom(DamageSource.onFire, 1.0F);
        }
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        icon = com.marrybye.oceansandcaves.client.render.InterpolatedSprite.register(register, "oceansandcaves:magma");
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        return icon;
    }
}
