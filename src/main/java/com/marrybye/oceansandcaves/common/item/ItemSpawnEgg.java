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
        "blooming_creeper", "magma_creeper", "sulfur_creeper", "entangled", "claybound", "petrified", "vinebound",
        "drifter", "calcified", "vine_spider", "canyon_spider", "dripstone_spider", "vine_creeper", "canyon_creeper",
        "dripstone_creeper", "sand_enderman", "bog_enderman", "frozen_enderman", "blooming_enderman", "magma_enderman",
        "sulfur_enderman", "vine_enderman", "canyon_enderman", "dripstone_enderman", "sand_slime", "mud_slime",
        "ice_slime", "moss_slime", "ember_slime", "vine_slime", "clay_slime", "dripstone_slime", "turtle", "frog",
        "tadpole" };
    /**
     * Shell and spots in the order of {@link #KINDS}. Mobs of 1.21.1 have its colours, the others those of their body.
     */
    private static final int[][] COLOURS = { { 0x8FF1D7, 0x799C65 }, { 0x5A8272, 0xF17D30 }, { 0xCECCBA, 0x747693 },
        { 0xC1A76A, 0xE5C48B }, { 0xA00F10, 0x0E8474 }, { 0xEF6915, 0xFFF9EF }, { 0xF6B201, 0x37C3F2 },
        { 0xFBC1E3, 0xA62D74 }, { 0xC9BE51, 0x8E3B3A }, { 0x797061, 0xE6CC94 }, { 0x4A4240, 0x6C7A4E },
        { 0x76A6C2, 0xF1FBFD }, { 0x7A9A3A, 0xFFB12E }, { 0x322A27, 0xD4500E }, { 0xA19F4B, 0x6B2A2B },
        { 0xCDB077, 0x7C5A3E }, { 0x8A9C72, 0x314D1B }, { 0x617677, 0xDDEAEA }, { 0xDADCB4, 0x5D7A2C },
        { 0x26201D, 0xF5821F }, { 0xE8E1A8, 0x857B3C }, { 0xB08F55, 0xA80E0E }, { 0x2D3A22, 0xA80E0E },
        { 0xA3CBDD, 0x2F5F8F }, { 0x475C22, 0xE0609E }, { 0x151211, 0xFFC24A }, { 0x7D7428, 0xF4F0AE },
        { 0xE2CB94, 0x5C4530 }, { 0x566B36, 0x2B2726 }, { 0xCBE6EF, 0x4E7C9C }, { 0x5D7A2C, 0xF7B4D8 },
        { 0x463A35, 0xF5821F }, { 0xE2DA7C, 0x3B3A1E }, { 0x2F6B1F, 0x7C5A3E }, { 0x9B5A3C, 0xD1B1A1 },
        { 0x7A6252, 0xBFA28A }, { 0xC9C7A0, 0x3F7F28 }, { 0xD9B48F, 0x8F3D2E }, { 0xBFA28A, 0x5E4A3E },
        { 0x24471A, 0xD8F05A }, { 0x8F3D2E, 0xE0A030 }, { 0x5E4A3E, 0xF0E0C0 }, { 0x3F7F28, 0x1B3512 },
        { 0xB0623A, 0x4D3323 }, { 0x8F7564, 0x3A2C24 }, { 0x3A2F1E, 0xE2CB94 }, { 0x1E2618, 0x6C7A4E },
        { 0x1C2E3C, 0xCBE6EF }, { 0x1F2A12, 0xF08CC0 }, { 0x151211, 0xF5821F }, { 0x2E2A10, 0xE2DA7C },
        { 0x13240D, 0x5FA83A }, { 0x2E1711, 0xB0623A }, { 0x2A211C, 0xA68A74 }, { 0xDCC98F, 0x9C7B48 },
        { 0x4B4034, 0x73805A }, { 0xA9D8F2, 0xEAF9FF }, { 0x5D7A2C, 0xF7B4D8 }, { 0x2A211E, 0xF58A1F },
        { 0x3F7F28, 0x7CC24A }, { 0xA8593A, 0xD9A27A }, { 0x866B5B, 0xBFA28A }, { 0xE7E7E7, 0x00AFAF },
        { 0xD07444, 0xFFC77C }, { 0x6D533D, 0x160A00 } };
    private static final int ELDER_GUARDIAN = 2;
    /** The four fish in the order of {@code EntityAquaFish.TYPE_*}. */
    private static final int FIRST_FISH = 3;

    @SideOnly(Side.CLIENT)
    private IIcon spots;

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

    /** The egg of 1.7.10 and 1.21.1: one picture for all mobs, tinted in two layers. */
    @SideOnly(Side.CLIENT)
    @Override
    public void registerIcons(IIconRegister register) {
        this.itemIcon = register.registerIcon("spawn_egg");
        this.spots = register.registerIcon("spawn_egg_overlay");
    }

    @SideOnly(Side.CLIENT)
    @Override
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIconFromDamageForRenderPass(int damage, int pass) {
        return pass > 0 ? this.spots : this.itemIcon;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public int getColorFromItemStack(ItemStack stack, int pass) {
        return COLOURS[kind(stack)][pass > 0 ? 1 : 0];
    }
}
