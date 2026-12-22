package com.marrybye.oceansandcaves.common.item;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.marrybye.oceansandcaves.common.entity.EntitySulfurCube;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Dry bucket with a sulfur cube; keeps the block inside, the age, the health and the name. */
public class ItemSulfurCubeBucket extends ItemFishBucket {

    private static final String DATA = "SulfurCubeData";

    public ItemSulfurCubeBucket() {
        super("sulfur_cube_bucket");
    }

    public static ItemStack fill(EntitySulfurCube cube) {
        ItemStack stack = new ItemStack(ModItems.sulfurCubeBucket);
        NBTTagCompound data = new NBTTagCompound();
        cube.writeBucketData(data);
        stack.setTagInfo(DATA, data);
        return stack;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        MovingObjectPosition hit = getMovingObjectPositionFromPlayer(world, player, false);
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return stack;
        ForgeDirection side = ForgeDirection.getOrientation(hit.sideHit);
        int x = hit.blockX + side.offsetX;
        int y = hit.blockY + side.offsetY;
        int z = hit.blockZ + side.offsetZ;
        if (!world.canMineBlock(player, hit.blockX, hit.blockY, hit.blockZ)
            || !player.canPlayerEdit(x, y, z, hit.sideHit, stack)) return stack;
        if (!world.isRemote) spawnMob(world, stack, x, y, z);
        return emptyResult(stack, player);
    }

    @Override
    protected void spawnMob(World world, ItemStack stack, int x, int y, int z) {
        EntitySulfurCube cube = new EntitySulfurCube(world);
        if (hasData(stack)) {
            cube.readBucketData(
                stack.getTagCompound()
                    .getCompoundTag(DATA));
        }
        cube.setFromBucket(true);
        cube.setLocationAndAngles(x + 0.5D, y, z + 0.5D, world.rand.nextFloat() * 360.0F, 0.0F);
        world.spawnEntityInWorld(cube);
        world.playSoundAtEntity(cube, "oceansandcaves:item.bucket.empty_sulfur_cube", 1.0F, 1.0F);
    }

    private static boolean hasData(ItemStack stack) {
        return stack.hasTagCompound() && stack.getTagCompound()
            .hasKey(DATA);
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean advanced) {
        if (!hasData(stack)) return;
        NBTTagCompound data = stack.getTagCompound()
            .getCompoundTag(DATA);
        ItemStack inside = data.hasKey("Swallowed") ? ItemStack.loadItemStackFromNBT(data.getCompoundTag("Swallowed"))
            : null;
        if (inside == null) return;
        list.add(
            EnumChatFormatting.GRAY + ""
                + EnumChatFormatting.ITALIC
                + StatCollector
                    .translateToLocalFormatted("oceansandcaves.sulfur_cube.content", inside.getDisplayName()));
    }
}
