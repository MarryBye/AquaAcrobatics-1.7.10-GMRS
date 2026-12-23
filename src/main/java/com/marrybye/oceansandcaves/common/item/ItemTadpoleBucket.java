package com.marrybye.oceansandcaves.common.item;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.entity.EntityTadpole;

/** Water bucket with a tadpole; keeps its look, age, health and name. */
public class ItemTadpoleBucket extends ItemFishBucket {

    private static final String DATA = "TadpoleData";

    public ItemTadpoleBucket() {
        super("tadpole_bucket");
    }

    public static ItemStack fill(EntityTadpole tadpole) {
        ItemStack stack = new ItemStack(ModItems.tadpoleBucket);
        NBTTagCompound data = new NBTTagCompound();
        tadpole.writeBucketData(data);
        stack.setTagInfo(DATA, data);
        return stack;
    }

    @Override
    protected void spawnMob(World world, ItemStack stack, int x, int y, int z) {
        EntityTadpole tadpole = new EntityTadpole(world);
        if (stack.hasTagCompound() && stack.getTagCompound()
            .hasKey(DATA)) {
            tadpole.readBucketData(
                stack.getTagCompound()
                    .getCompoundTag(DATA));
        }
        tadpole.func_110163_bv();
        tadpole.setLocationAndAngles(x + 0.5D, y + 0.2D, z + 0.5D, world.rand.nextFloat() * 360.0F, 0.0F);
        world.spawnEntityInWorld(tadpole);
        world.playSoundAtEntity(tadpole, "oceansandcaves:item.bucket.empty_tadpole", 1.0F, 1.0F);
    }
}
