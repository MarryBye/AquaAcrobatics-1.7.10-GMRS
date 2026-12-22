package com.marrybye.oceansandcaves.common.block;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

/**
 * Mud block. The visual and selection shape is a full cube, while entities sink into a 14/16 high collision shape,
 * matching Minecraft 26.4 {@code MudBlock}.
 */
public class BlockMud extends Block {

    private static final double COLLISION_HEIGHT = 14.0D / 16.0D;

    public BlockMud() {
        super(Material.ground);
        setHardness(0.5F);
        setResistance(0.5F);
        setStepSound(soundTypeGravel);
        setBlockTextureName("oceansandcaves:mud");
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return AxisAlignedBB.getBoundingBox(x, y, z, x + 1.0D, y + COLLISION_HEIGHT, z + 1.0D);
    }

    @SuppressWarnings("rawtypes")
    @Override
    public void addCollisionBoxesToList(World world, int x, int y, int z, AxisAlignedBB mask, List list,
        Entity collider) {
        AxisAlignedBB box = getCollisionBoundingBoxFromPool(world, x, y, z);
        if (box != null && mask.intersectsWith(box)) {
            list.add(box);
        }
    }
}
