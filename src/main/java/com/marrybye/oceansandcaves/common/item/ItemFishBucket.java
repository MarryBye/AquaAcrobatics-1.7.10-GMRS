package com.marrybye.oceansandcaves.common.item;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.AquaCreativeTab;
import com.marrybye.oceansandcaves.common.entity.EntityAquaFish;
import com.marrybye.oceansandcaves.common.fluid.FluidlogManager;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * 26.4 {@code MobBucketItem} for the four fish species. Places a water source (or fills a waterloggable block) and
 * spawns the stored fish with its variant, custom name and health restored. In the Nether the water evaporates like a
 * vanilla water bucket.
 */
public class ItemFishBucket extends Item {

    public static final String[] NAMES = { "cod_bucket", "salmon_bucket", "pufferfish_bucket", "tropical_fish_bucket" };

    private final int fishType;

    public ItemFishBucket(int fishType) {
        this(nameForType(fishType), fishType);
    }

    /** Bucket with another animal than a fish. */
    protected ItemFishBucket(String name) {
        this(name, -1);
    }

    private ItemFishBucket(String name, int fishType) {
        this.fishType = fishType;
        setMaxStackSize(1);
        setTextureName("oceansandcaves:" + name);
        setUnlocalizedName("oceansandcaves." + name);
        setCreativeTab(AquaCreativeTab.INSTANCE);
    }

    /** Maps the entity fish type constants to the registered bucket item names. */
    private static String nameForType(int fishType) {
        switch (fishType) {
            case EntityAquaFish.TYPE_SALMON:
                return NAMES[1];
            case EntityAquaFish.TYPE_TROPICAL:
                return NAMES[3];
            case EntityAquaFish.TYPE_PUFFERFISH:
                return NAMES[2];
            case EntityAquaFish.TYPE_COD:
            default:
                return NAMES[0];
        }
    }

    public static Item getBucketItem(int fishType) {
        switch (fishType) {
            case EntityAquaFish.TYPE_SALMON:
                return ModItems.salmonBucket;
            case EntityAquaFish.TYPE_TROPICAL:
                return ModItems.tropicalFishBucket;
            case EntityAquaFish.TYPE_PUFFERFISH:
                return ModItems.pufferfishBucket;
            case EntityAquaFish.TYPE_COD:
            default:
                return ModItems.codBucket;
        }
    }

    public static ItemStack createFilledBucket(EntityAquaFish fish) {
        Item item = getBucketItem(fish.getType());
        if (item == null) return null;
        ItemStack stack = new ItemStack(item, 1);
        NBTTagCompound root = new NBTTagCompound();
        NBTTagCompound data = new NBTTagCompound();
        fish.writeBucketData(data);
        root.setTag("FishData", data);
        stack.setTagCompound(root);
        return stack;
    }

    /** Puts a filled bucket in the place of the water bucket in the hand. */
    public static void giveFilled(EntityPlayer player, ItemStack held, ItemStack filled) {
        if (player.capabilities.isCreativeMode) {
            if (!hasFilledBucket(player, filled)) {
                if (!player.inventory.addItemStackToInventory(filled)) {
                    player.dropPlayerItemWithRandomChoice(filled, false);
                }
                player.inventory.markDirty();
            }
        } else if (--held.stackSize <= 0) {
            player.inventory.setInventorySlotContents(player.inventory.currentItem, filled);
            player.inventory.markDirty();
        } else {
            if (!player.inventory.addItemStackToInventory(filled)) {
                player.dropPlayerItemWithRandomChoice(filled, false);
            }
            player.inventory.markDirty();
        }
    }

    private static boolean hasFilledBucket(EntityPlayer player, ItemStack filled) {
        for (ItemStack existing : player.inventory.mainInventory) {
            if (existing != null && existing.isItemEqual(filled) && ItemStack.areItemStackTagsEqual(existing, filled)) {
                return true;
            }
        }
        for (ItemStack existing : player.inventory.armorInventory) {
            if (existing != null && existing.isItemEqual(filled) && ItemStack.areItemStackTagsEqual(existing, filled)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasFishData(ItemStack stack) {
        return stack != null && stack.hasTagCompound()
            && stack.getTagCompound()
                .hasKey("FishData");
    }

    private static int[] readVariant(ItemStack stack) {
        int type = 0;
        int colour = 0;
        int pattern = 0;
        if (hasFishData(stack)) {
            NBTTagCompound data = stack.getTagCompound()
                .getCompoundTag("FishData");
            type = data.getByte("FishType") & 3;
            colour = data.getByte("FishColour") & 15;
            pattern = data.getByte("FishPattern") & 0xFF;
        }
        return new int[] { type, colour, pattern };
    }

    protected static ItemStack emptyResult(ItemStack stack, EntityPlayer player) {
        if (player.capabilities.isCreativeMode) return stack;
        if (--stack.stackSize <= 0) return new ItemStack(Items.bucket);
        if (!player.inventory.addItemStackToInventory(new ItemStack(Items.bucket))) {
            player.dropPlayerItemWithRandomChoice(new ItemStack(Items.bucket), false);
        }
        return stack;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        MovingObjectPosition hit = this.getMovingObjectPositionFromPlayer(world, player, false);
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return stack;

        int x = hit.blockX;
        int y = hit.blockY;
        int z = hit.blockZ;
        if (!world.canMineBlock(player, x, y, z)) return stack;

        Block clicked = world.getBlock(x, y, z);
        int clickedWaterLevel = FluidlogManager.enabled() ? FluidlogManager.getWaterLevel(world, x, y, z) : -1;
        boolean waterlog = FluidlogManager.enabled() && clicked.getMaterial() != Material.water
            && FluidlogManager.isFluidloggable(clicked)
            && (clickedWaterLevel < 0 || clickedWaterLevel > 0);

        int placeX = x;
        int placeY = y;
        int placeZ = z;
        if (!waterlog) {
            if (hit.sideHit == 0) --placeY;
            if (hit.sideHit == 1) ++placeY;
            if (hit.sideHit == 2) --placeZ;
            if (hit.sideHit == 3) ++placeZ;
            if (hit.sideHit == 4) --placeX;
            if (hit.sideHit == 5) ++placeX;
        }
        if (placeY < 0 || placeY >= 256) return stack;
        if (!world.blockExists(placeX, placeY, placeZ)) return stack;
        if (!player.canPlayerEdit(placeX, placeY, placeZ, hit.sideHit, stack)) return stack;

        if (!waterlog) {
            Material material = world.getBlock(placeX, placeY, placeZ)
                .getMaterial();
            boolean replaceable = !material.isSolid();
            if (!world.isAirBlock(placeX, placeY, placeZ) && !replaceable) return stack;
        }

        if (world.provider.isHellWorld) {
            // Like the vanilla water bucket, the water evaporates with a fizz, but MobBucketItem still spawns the
            // stored fish. Vanilla spawns the smoke on the client; server-side World.spawnParticle is a no-op.
            world.playSoundEffect(
                placeX + 0.5F,
                placeY + 0.5F,
                placeZ + 0.5F,
                "random.fizz",
                0.5F,
                2.6F + (world.rand.nextFloat() - world.rand.nextFloat()) * 0.8F);
            if (world.isRemote) {
                for (int i = 0; i < 8; ++i) {
                    world.spawnParticle(
                        "largesmoke",
                        placeX + world.rand.nextDouble(),
                        placeY + world.rand.nextDouble(),
                        placeZ + world.rand.nextDouble(),
                        0.0D,
                        0.0D,
                        0.0D);
                }
            }
            if (!world.isRemote) {
                spawnMob(world, stack, placeX, placeY, placeZ);
            }
            return emptyResult(stack, player);
        }

        if (!world.isRemote) {
            if (waterlog) {
                // Also tops a flowing waterlogged cell up to a full source.
                FluidlogManager.setWaterLevel(world, placeX, placeY, placeZ, 0);
            } else {
                Material material = world.getBlock(placeX, placeY, placeZ)
                    .getMaterial();
                boolean replaceable = !material.isSolid();
                if (replaceable && !material.isLiquid()) {
                    world.func_147480_a(placeX, placeY, placeZ, true);
                }
                world.setBlock(placeX, placeY, placeZ, Blocks.flowing_water, 0, 3);
            }
            spawnMob(world, stack, placeX, placeY, placeZ);
        }
        return emptyResult(stack, player);
    }

    protected void spawnMob(World world, ItemStack stack, int x, int y, int z) {
        EntityAquaFish fish = new EntityAquaFish(world);
        if (hasFishData(stack)) {
            fish.readBucketData(
                stack.getTagCompound()
                    .getCompoundTag("FishData"));
        } else {
            fish.setType(this.fishType);
            if (this.fishType == EntityAquaFish.TYPE_TROPICAL) {
                fish.setRandomTropicalVariant();
            }
        }
        fish.setFromBucket(true);
        fish.setLocationAndAngles(x + 0.5D, y + 0.2D, z + 0.5D, world.rand.nextFloat() * 360.0F, 0.0F);
        world.spawnEntityInWorld(fish);
        world.playSoundAtEntity(fish, "oceansandcaves:item.bucket.empty_fish", 1.0F, 1.0F);
    }

    @SuppressWarnings("unchecked")
    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean advanced) {
        if (this.fishType != EntityAquaFish.TYPE_TROPICAL) return;
        if (!hasFishData(stack)) return;
        int[] variant = readVariant(stack);
        int colour = variant[1] & 15;
        int pattern = variant[2] & 0xFF;
        int preset = EntityAquaFish.getCommonPresetIndex(colour, pattern);
        if (preset >= 0) {
            list.add(
                EnumChatFormatting.GRAY + ""
                    + EnumChatFormatting.ITALIC
                    + StatCollector.translateToLocal("oceansandcaves.tropical_fish.predefined." + preset));
            return;
        }
        int patternIdx = pattern & 7;
        boolean large = (pattern & 8) != 0;
        if (patternIdx < 6) {
            int typeIdx = (large ? 6 : 0) + patternIdx;
            list.add(
                EnumChatFormatting.GRAY + ""
                    + EnumChatFormatting.ITALIC
                    + StatCollector
                        .translateToLocal("oceansandcaves.tropical_fish.type." + EntityAquaFish.TYPE_NAMES[typeIdx]));
        }
        int patternColour = (pattern >> 4) & 15;
        String colours = StatCollector.translateToLocal("oceansandcaves.color." + EntityAquaFish.COLOUR_NAMES[colour]);
        if (patternColour != colour) {
            colours += ", "
                + StatCollector.translateToLocal("oceansandcaves.color." + EntityAquaFish.COLOUR_NAMES[patternColour]);
        }
        list.add(EnumChatFormatting.GRAY + "" + EnumChatFormatting.ITALIC + colours);
    }
}
