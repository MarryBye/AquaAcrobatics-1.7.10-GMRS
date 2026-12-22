package com.marrybye.oceansandcaves.common.item;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDispenser;
import net.minecraft.block.BlockLiquid;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.dispenser.BehaviorDefaultDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.marrybye.oceansandcaves.common.AquaCreativeTab;
import com.marrybye.oceansandcaves.common.entity.EntityAquaFish;
import com.marrybye.oceansandcaves.common.entity.EntityGuardian;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Spawn eggs of all mobs of the mod. The vanilla egg only knows mobs with a global id, which this mod does not take, so
 * the kind is the damage value here. New kinds go to the end.
 */
public class ItemSpawnEgg extends Item {

    private static final String[] KINDS = { "drowned", "guardian", "elder_guardian", "cod", "salmon", "tropical_fish",
        "pufferfish", "axolotl", "sulfur_cube", "husk", "mired", "frostbite", "overgrown", "scorched", "corroded",
        "parched", "bogged", "stray", "sprouted", "charred", "caustic", "dune_spider", "marsh_spider", "frost_spider",
        "moss_spider", "ember_spider", "acid_spider", "sand_creeper", "bog_creeper", "frozen_creeper",
        "blooming_creeper", "magma_creeper", "sulfur_creeper" };
    private static final int ELDER_GUARDIAN = 2;
    /** The four fish in the order of {@code EntityAquaFish.TYPE_*}. */
    private static final int FIRST_FISH = 3;

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public ItemSpawnEgg() {
        setUnlocalizedName("oceansandcaves.spawn_egg");
        setHasSubtypes(true);
        setCreativeTab(AquaCreativeTab.INSTANCE);
        BlockDispenser.dispenseBehaviorRegistry.putObject(this, new BehaviorDefaultDispenseItem() {

            @Override
            protected ItemStack dispenseStack(IBlockSource source, ItemStack stack) {
                EnumFacing facing = BlockDispenser.func_149937_b(source.getBlockMetadata());
                Entity mob = spawn(
                    source.getWorld(),
                    stack,
                    source.getX() + facing.getFrontOffsetX(),
                    source.getYInt() + 0.2D,
                    source.getZ() + facing.getFrontOffsetZ());
                if (mob != null) stack.splitStack(1);
                return stack;
            }
        });
    }

    private static boolean isFish(int kind) {
        return kind >= FIRST_FISH && kind < FIRST_FISH + 4;
    }

    private static int kind(ItemStack stack) {
        return MathHelper.clamp_int(stack.getItemDamage(), 0, KINDS.length - 1);
    }

    /** The egg of a mob, for the pick block key. */
    public static ItemStack of(Entity mob) {
        int kind = -1;
        if (mob instanceof EntityAquaFish fish) kind = FIRST_FISH + fish.getType();
        else if (mob instanceof EntityGuardian guardian && guardian.isElder()) kind = ELDER_GUARDIAN;
        else {
            String name = EntityList.getEntityString(mob);
            for (int i = 0; i < KINDS.length; i++) if (("oceansandcaves." + KINDS[i]).equals(name)) kind = i;
        }
        return kind < 0 ? null : new ItemStack(ModItems.spawnEgg, 1, kind);
    }

    static Entity spawn(World world, ItemStack stack, double x, double y, double z) {
        int kind = kind(stack);
        String name = isFish(kind) ? "aqua_fish" : kind == ELDER_GUARDIAN ? "guardian" : KINDS[kind];
        if (!(EntityList.createEntityByName("oceansandcaves." + name, world) instanceof EntityLiving mob)) return null;
        if (mob instanceof EntityAquaFish fish) {
            fish.setType(kind - FIRST_FISH);
            if (fish.getType() == EntityAquaFish.TYPE_TROPICAL) fish.setRandomTropicalVariant();
        }
        if (mob instanceof EntityGuardian guardian && kind == ELDER_GUARDIAN) guardian.setElder(true);
        mob.setLocationAndAngles(x, y, z, MathHelper.wrapAngleTo180_float(world.rand.nextFloat() * 360.0F), 0.0F);
        mob.rotationYawHead = mob.rotationYaw;
        mob.renderYawOffset = mob.rotationYaw;
        mob.onSpawnWithEgg(null);
        if (stack.hasDisplayName()) mob.setCustomNameTag(stack.getDisplayName());
        world.spawnEntityInWorld(mob);
        mob.playLivingSound();
        return mob;
    }

    private static void spawnAndUse(World world, EntityPlayer player, ItemStack stack, double x, double y, double z) {
        if (spawn(world, stack, x, y, z) != null && !player.capabilities.isCreativeMode) stack.stackSize--;
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (world.isRemote) return true;
        Block block = world.getBlock(x, y, z);
        ForgeDirection face = ForgeDirection.getOrientation(side);
        // Fences and walls are higher than their block.
        double lift = side == 1 && (block.getRenderType() == 11 || block.getRenderType() == 32) ? 0.5D : 0.0D;
        spawnAndUse(world, player, stack, x + face.offsetX + 0.5D, y + face.offsetY + lift, z + face.offsetZ + 0.5D);
        return true;
    }

    /** Into water, like the vanilla egg. */
    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) return stack;
        MovingObjectPosition hit = getMovingObjectPositionFromPlayer(world, player, true);
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return stack;
        int x = hit.blockX;
        int y = hit.blockY;
        int z = hit.blockZ;
        if (world.canMineBlock(player, x, y, z) && player.canPlayerEdit(x, y, z, hit.sideHit, stack)
            && world.getBlock(x, y, z) instanceof BlockLiquid) {
            spawnAndUse(world, player, stack, x + 0.5D, y, z + 0.5D);
        }
        return stack;
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return getUnlocalizedName() + "." + KINDS[kind(stack)];
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    @SideOnly(Side.CLIENT)
    @Override
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < KINDS.length; i++) list.add(new ItemStack(item, 1, i));
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerIcons(IIconRegister register) {
        this.icons = new IIcon[KINDS.length];
        for (int i = 0; i < KINDS.length; i++) {
            this.icons[i] = register.registerIcon("oceansandcaves:spawn_egg/" + KINDS[i]);
        }
        this.itemIcon = this.icons[0];
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIconFromDamage(int damage) {
        return this.icons[MathHelper.clamp_int(damage, 0, KINDS.length - 1)];
    }
}
