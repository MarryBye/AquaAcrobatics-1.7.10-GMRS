package com.marrybye.oceansandcaves.common.util;

import net.minecraft.entity.Entity;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/**
 * 1.7.10 port of the modern collider-only line-of-sight clip ({@code ClipContext.Block.COLLIDER}) used by drowned and
 * guardian AI. The old {@code isOpaqueCube()} sampling loop treated glass, fences and slabs as transparent and could
 * also miss thin colliders. Ray tracing against block collision shapes blocks every solid block (glass, fences,
 * slabs, ...) while water and underwater plants, coral fans and bubble columns never collide.
 */
public final class LineOfSightHelper {

    private LineOfSightHelper() {}

    public static boolean hasColliderSight(World world, double x0, double y0, double z0, Entity target) {
        if (world == null || target == null) return false;
        double x1 = target.posX;
        double y1 = target.posY + target.height * 0.5D;
        double z1 = target.posZ;
        Vec3 start = Vec3.createVectorHelper(x0, y0, z0);
        Vec3 end = Vec3.createVectorHelper(x1, y1, z1);
        // ignoreBlockWithoutBoundingBox = true skips water and all non-colliding water plants in one ray trace
        // instead of aborting after an arbitrary number of skipped plant hits.
        return world.func_147447_a(start, end, false, true, false) == null;
    }
}
