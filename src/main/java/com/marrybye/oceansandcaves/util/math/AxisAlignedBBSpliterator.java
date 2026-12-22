package com.marrybye.oceansandcaves.util.math;

import java.util.ArrayList;
import java.util.List;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.function.BiPredicate;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.util.BlockPos;

public class AxisAlignedBBSpliterator extends Spliterators.AbstractSpliterator<AxisAlignedBB> {

    @Nullable
    private final Entity entity;
    private final AxisAlignedBB aabb;
    private final CubeCoordinateIterator cubeCoordinateIterator;
    private final World reader;
    private final BiPredicate<Block, BlockPos> statePositionPredicate;
    private final List<AxisAlignedBB> pending = new ArrayList<AxisAlignedBB>();
    private int pendingIndex;

    public AxisAlignedBBSpliterator(World reader, @Nullable Entity entity, AxisAlignedBB aabb) {

        this(reader, entity, aabb, (state, pos) -> true);
    }

    public AxisAlignedBBSpliterator(World reader, @Nullable Entity entity, AxisAlignedBB aabb,
        BiPredicate<Block, BlockPos> statePositionPredicate) {

        super(Long.MAX_VALUE, Spliterator.NONNULL | Spliterator.IMMUTABLE);
        this.reader = reader;
        this.entity = entity;
        this.aabb = aabb;
        this.statePositionPredicate = statePositionPredicate;
        int startX = MathHelper.floor_double(aabb.minX - 1.0E-7D) - 1;
        int endX = MathHelper.floor_double(aabb.maxX + 1.0E-7D) + 1;
        int startY = MathHelper.floor_double(aabb.minY - 1.0E-7D) - 1;
        int heightY = MathHelper.floor_double(aabb.maxY + 1.0E-7D) + 1;
        int startZ = MathHelper.floor_double(aabb.minZ - 1.0E-7D) - 1;
        int endZ = MathHelper.floor_double(aabb.maxZ + 1.0E-7D) + 1;
        this.cubeCoordinateIterator = new CubeCoordinateIterator(startX, startY, startZ, endX, heightY, endZ);
    }

    public boolean tryAdvance(Consumer<? super AxisAlignedBB> consumer) {

        return this.isAABBColliding(consumer);
    }

    private boolean isAABBColliding(Consumer<? super AxisAlignedBB> consumer) {
        if (this.pendingIndex < this.pending.size()) {
            consumer.accept(this.pending.get(this.pendingIndex++));
            return true;
        }
        this.pending.clear();
        this.pendingIndex = 0;

        BlockPos.PooledMutableBlockPos mutablePos = BlockPos.PooledMutableBlockPos.retain();
        try {
            while (this.cubeCoordinateIterator.hasNext()) {

                int x = this.cubeCoordinateIterator.getX();
                int y = this.cubeCoordinateIterator.getY();
                int z = this.cubeCoordinateIterator.getZ();

                int boundariesTouched = this.cubeCoordinateIterator.numBoundariesTouched();
                if (boundariesTouched == 3) {

                    continue;
                }

                mutablePos.setPos(x, y, z);
                if (!this.reader.blockExists(x, y, z)) {

                    continue;
                }

                // piston check is new, not sure if it really helps in this version
                Block blockstate = this.reader.getBlock(x, y, z);
                if (!this.statePositionPredicate.test(blockstate, mutablePos)
                    || boundariesTouched == 2 && blockstate != Blocks.piston_extension) {

                    continue;
                }

                List<AxisAlignedBB> collidingBoxes = new ArrayList<AxisAlignedBB>();
                blockstate.addCollisionBoxesToList(this.reader, x, y, z, this.aabb, collidingBoxes, this.entity);
                if (collidingBoxes.isEmpty()) {

                    continue;
                }

                for (AxisAlignedBB box : collidingBoxes) {
                    if (box == null) continue;
                    if (!intersects(this.aabb, box)) continue;
                    this.pending.add(box);
                }
                if (!this.pending.isEmpty()) {
                    consumer.accept(this.pending.get(this.pendingIndex++));
                    return true;
                }
            }
            return false;
        } finally {
            mutablePos.release();
        }
    }

    private static boolean intersects(AxisAlignedBB first, AxisAlignedBB second) {
        return second.maxX > first.minX && second.minX < first.maxX
            && second.maxY > first.minY
            && second.minY < first.maxY
            && second.maxZ > first.minZ
            && second.minZ < first.maxZ;
    }

}
