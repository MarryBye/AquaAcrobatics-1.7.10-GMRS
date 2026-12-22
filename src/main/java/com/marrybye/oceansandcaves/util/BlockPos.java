package com.marrybye.oceansandcaves.util;

import java.util.ArrayList;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Small block position helper used by the ported movement and world hooks.
 *
 * @author Ordinastie
 */
public class BlockPos {

    private static final Logger LOGGER = LogManager.getLogger();

    protected int x;
    protected int y;
    protected int z;

    public BlockPos(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public int getX() {
        return this.x;
    }

    public int getY() {
        return this.y;
    }

    public int getZ() {
        return this.z;
    }

    public BlockPos up() {
        return new BlockPos(this.x, this.y + 1, this.z);
    }

    public static final class PooledMutableBlockPos extends BlockPos {

        private static final List<PooledMutableBlockPos> POOL = new ArrayList<PooledMutableBlockPos>();
        private boolean released;

        private PooledMutableBlockPos(int x, int y, int z) {
            super(x, y, z);
        }

        public static PooledMutableBlockPos retain() {
            return retain(0, 0, 0);
        }

        public static PooledMutableBlockPos retain(int x, int y, int z) {
            synchronized (POOL) {
                if (!POOL.isEmpty()) {
                    PooledMutableBlockPos pos = POOL.remove(POOL.size() - 1);
                    if (pos != null) {
                        pos.released = false;
                        pos.x = x;
                        pos.y = y;
                        pos.z = z;
                        return pos;
                    }
                }
            }
            return new PooledMutableBlockPos(x, y, z);
        }

        public PooledMutableBlockPos setPos(int x, int y, int z) {
            if (this.released) {
                LOGGER.error("PooledMutableBlockPos modified after it was released.", new Throwable());
                this.released = false;
            }
            this.x = x;
            this.y = y;
            this.z = z;
            return this;
        }

        public void release() {
            synchronized (POOL) {
                if (this.released) {
                    return;
                }
                this.released = true;
                if (POOL.size() < 100) {
                    POOL.add(this);
                }
            }
        }
    }
}
