package com.marrybye.oceansandcaves.common.entity.mob;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import com.marrybye.oceansandcaves.common.block.cave.BlockSpeleothem;
import com.marrybye.oceansandcaves.common.block.cave.CaveBlocks;
import com.marrybye.oceansandcaves.common.item.ItemSpawnEgg;
import com.marrybye.oceansandcaves.common.world.cave.CaveVegetation;

/** The creepers of the biomes: their explosion leaves something behind. */
public abstract class BiomeCreeper extends EntityCreeper {

    protected BiomeCreeper(World world) {
        super(world);
    }

    /** Before the blocks are chosen. {@code griefing} is the game rule. */
    protected void onExplosionStart(Explosion explosion, boolean griefing) {}

    /** After the blocks are chosen and before the damage. */
    protected void onExplosion(WorldServer world, Explosion explosion, boolean griefing) {}

    /** Everybody in reach; {@code power} falls from 1 in the middle to 0. */
    protected abstract void onBlast(EntityLivingBase target, float power);

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return ItemSpawnEgg.of(this);
    }

    /** Desert: a cloud of sand. */
    public static class Sand extends BiomeCreeper {

        public Sand(World world) {
            super(world);
        }

        @Override
        protected void onExplosion(WorldServer world, Explosion explosion, boolean griefing) {
            MobEffects.cloud(world, this.posX, this.posY, this.posZ, 4.0D, 0xE2CB94);
        }

        @Override
        protected void onBlast(EntityLivingBase target, float power) {
            MobEffects.potion(target, Potion.blindness, 40 + (int) (100.0F * power), 0);
        }
    }

    /** Swamp: small mud slimes come out. */
    public static class Bog extends BiomeCreeper {

        public Bog(World world) {
            super(world);
        }

        @Override
        protected void onExplosion(WorldServer world, Explosion explosion, boolean griefing) {
            MobEffects.cloud(world, this.posX, this.posY, this.posZ, 3.0D, 0x5A6B36);
            int count = 1 + this.rand.nextInt(2);
            for (int i = 0; i < count; i++) {
                EntitySlime slime = new BiomeSlime.Mud(world);
                NBTTagCompound tag = new NBTTagCompound();
                slime.writeToNBT(tag);
                tag.setInteger("Size", 0);
                slime.readFromNBT(tag);
                slime.setLocationAndAngles(
                    this.posX + this.rand.nextDouble() - 0.5D,
                    this.posY + 0.5D,
                    this.posZ + this.rand.nextDouble() - 0.5D,
                    this.rand.nextFloat() * 360.0F,
                    0.0F);
                world.spawnEntityInWorld(slime);
            }
        }

        @Override
        protected void onBlast(EntityLivingBase target, float power) {
            MobEffects.potion(target, Potion.moveSlowdown, 60 + (int) (100.0F * power), 1);
        }
    }

    /** Ice: frost, and ice on the water. */
    public static class Frozen extends BiomeCreeper {

        private static final int RADIUS = 4;

        public Frozen(World world) {
            super(world);
        }

        @Override
        protected void onExplosion(WorldServer world, Explosion explosion, boolean griefing) {
            world.func_147487_a("snowshovel", this.posX, this.posY + 0.5D, this.posZ, 80, 1.5D, 0.8D, 1.5D, 0.15D);
            if (!griefing) return;
            int x = MathHelper.floor_double(this.posX);
            int y = MathHelper.floor_double(this.posY);
            int z = MathHelper.floor_double(this.posZ);
            for (int dx = -RADIUS; dx <= RADIUS; dx++) {
                for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                    if (dx * dx + dz * dz > RADIUS * RADIUS) continue;
                    for (int dy = -2; dy <= 2; dy++) {
                        if (world.getBlock(x + dx, y + dy, z + dz) == Blocks.water
                            && world.getBlockMetadata(x + dx, y + dy, z + dz) == 0
                            && world.isAirBlock(x + dx, y + dy + 1, z + dz)) {
                            world.setBlock(x + dx, y + dy, z + dz, CaveBlocks.frostedIce);
                        }
                    }
                }
            }
        }

        @Override
        protected void onBlast(EntityLivingBase target, float power) {
            MobEffects.freeze(target, 100 + (int) (160.0F * power));
        }
    }

    /** Lush caves: breaks nothing, but the ground turns green. */
    public static class Blooming extends BiomeCreeper {

        public Blooming(World world) {
            super(world);
        }

        @Override
        protected void onExplosion(WorldServer world, Explosion explosion, boolean griefing) {
            explosion.affectedBlockPositions.clear();
            MobEffects.cloud(world, this.posX, this.posY, this.posZ, 3.0D, 0xF08CC0);
            if (!griefing) return;
            int x = MathHelper.floor_double(this.posX);
            int y = MathHelper.floor_double(this.posY + 0.1D);
            int z = MathHelper.floor_double(this.posZ);
            if (world.isAirBlock(x, y, z) && !world.isAirBlock(x, y - 1, z)) {
                CaveVegetation.spreadMoss(world, this.rand, x, y, z);
            }
        }

        @Override
        protected void onBlast(EntityLivingBase target, float power) {
            MobEffects.potion(target, Potion.poison, 40 + (int) (100.0F * power), 0);
        }
    }

    /** Hot caves: fire. */
    public static class Magma extends BiomeCreeper {

        public Magma(World world) {
            super(world);
            this.isImmuneToFire = true;
        }

        @Override
        protected void onExplosionStart(Explosion explosion, boolean griefing) {
            if (griefing) explosion.isFlaming = true;
        }

        @Override
        protected void onExplosion(WorldServer world, Explosion explosion, boolean griefing) {
            world.func_147487_a("lava", this.posX, this.posY + 0.5D, this.posZ, 30, 1.0D, 0.5D, 1.0D, 0.0D);
        }

        @Override
        protected void onBlast(EntityLivingBase target, float power) {
            target.setFire(2 + (int) (5.0F * power));
        }
    }

    /** Sulfur caves: gas and acid. */
    public static class Sulfur extends BiomeCreeper {

        public Sulfur(World world) {
            super(world);
        }

        @Override
        protected void onExplosion(WorldServer world, Explosion explosion, boolean griefing) {
            MobEffects.cloud(world, this.posX, this.posY, this.posZ, 4.0D, 0xD8D05A);
        }

        @Override
        protected void onBlast(EntityLivingBase target, float power) {
            MobEffects.potion(target, Potion.confusion, 100 + (int) (100.0F * power), 0);
            MobEffects.potion(target, Potion.poison, 40 + (int) (60.0F * power), 0);
            MobEffects.corrode(target, 2 + (int) (12.0F * power));
        }
    }

    /** Jungle: vines hold everybody and grow on the walls. */
    public static class Vine extends BiomeCreeper {

        private static final int RADIUS = 5;

        public Vine(World world) {
            super(world);
        }

        @Override
        protected void onExplosion(WorldServer world, Explosion explosion, boolean griefing) {
            MobEffects.cloud(world, this.posX, this.posY, this.posZ, 3.0D, 0x4F8A2A);
            if (!griefing) return;
            for (int i = 0; i < 120; i++) {
                int x = MathHelper.floor_double(this.posX) + this.rand.nextInt(2 * RADIUS + 1) - RADIUS;
                int y = MathHelper.floor_double(this.posY) + this.rand.nextInt(5) - 1;
                int z = MathHelper.floor_double(this.posZ) + this.rand.nextInt(2 * RADIUS + 1) - RADIUS;
                if (!world.isAirBlock(x, y, z)) continue;
                int sides = (holdsVine(world, x, y, z + 1) ? 1 : 0) | (holdsVine(world, x - 1, y, z) ? 2 : 0)
                    | (holdsVine(world, x, y, z - 1) ? 4 : 0)
                    | (holdsVine(world, x + 1, y, z) ? 8 : 0);
                if (sides != 0) world.setBlock(x, y, z, Blocks.vine, sides, 2);
            }
        }

        private static boolean holdsVine(World world, int x, int y, int z) {
            return world.getBlock(x, y, z)
                .isNormalCube();
        }

        @Override
        protected void onBlast(EntityLivingBase target, float power) {
            MobEffects.potion(target, Potion.moveSlowdown, 40 + (int) (100.0F * power), 3);
        }
    }

    /** Mesa: throws everybody into the air. */
    public static class Canyon extends BiomeCreeper {

        public Canyon(World world) {
            super(world);
        }

        @Override
        protected void onExplosion(WorldServer world, Explosion explosion, boolean griefing) {
            MobEffects.cloud(world, this.posX, this.posY, this.posZ, 3.0D, 0xB0623A);
        }

        @Override
        protected void onBlast(EntityLivingBase target, float power) {
            MobEffects.lift(target, 0.6D + 0.4D * power);
        }
    }

    /** Dripstone caves: shakes stalactites off the ceiling. */
    public static class Dripstone extends BiomeCreeper {

        public Dripstone(World world) {
            super(world);
        }

        @Override
        protected void onExplosion(WorldServer world, Explosion explosion, boolean griefing) {
            MobEffects.cloud(world, this.posX, this.posY, this.posZ, 3.0D, 0x8F7564);
            if (griefing) BlockSpeleothem.shake(world, this.posX, this.posY, this.posZ, 6);
        }

        @Override
        protected void onBlast(EntityLivingBase target, float power) {
            MobEffects.potion(target, Potion.digSlowdown, 100 + (int) (100.0F * power), 1);
        }
    }
}
