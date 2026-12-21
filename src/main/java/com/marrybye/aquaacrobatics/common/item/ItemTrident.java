package com.marrybye.aquaacrobatics.common.item;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.google.common.collect.Multimap;
import com.marrybye.aquaacrobatics.common.AquaCreativeTab;
import com.marrybye.aquaacrobatics.common.enchantment.ModEnchantments;
import com.marrybye.aquaacrobatics.common.entity.EntityThrownTrident;
import com.marrybye.aquaacrobatics.config.ConfigHandler;
import com.marrybye.aquaacrobatics.entity.player.IPlayerResizeable;

/**
 * Port of Minecraft 26.4 {@code TridentItem}: extends {@link Item} (not {@code ItemSword}) so only trident
 * enchantments (Loyalty, Impaling, Riptide, Channeling) and Unbreaking can roll at the enchanting table, deals 9 total
 * melee damage (+8.0 attack modifier), uses {@link EnumAction#none} so 1st- and 3rd-person throwing animations are
 * driven cleanly by the authentic 26.4 1-hand spear/trident transforms rather than 2-handed bow poses.
 */
public class ItemTrident extends Item {

    public ItemTrident() {
        setMaxStackSize(1);
        setMaxDamage(250);
        setFull3D();
        setTextureName("aquaacrobatics:trident");
        setUnlocalizedName("aquaacrobatics.trident");
        setCreativeTab(AquaCreativeTab.INSTANCE);
    }

    @Override
    public int getItemEnchantability() {
        return 1;
    }

    @Override
    public boolean isItemTool(ItemStack stack) {
        return true;
    }

    @Override
    public boolean hitEntity(ItemStack stack, EntityLivingBase target, EntityLivingBase attacker) {
        stack.damageItem(1, attacker);
        return true;
    }

    @Override
    public boolean onBlockDestroyed(ItemStack stack, World world, Block block, int x, int y, int z,
        EntityLivingBase entity) {
        if (block.getBlockHardness(world, x, y, z) != 0.0F) {
            stack.damageItem(2, entity);
        }
        return true;
    }

    @SuppressWarnings({ "rawtypes", "unchecked", "deprecation" })
    @Override
    public Multimap getItemAttributeModifiers() {
        Multimap multimap = super.getItemAttributeModifiers();
        multimap.put(
            SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName(),
            new AttributeModifier(field_111210_e, "Weapon modifier", 8.0D, 0));
        return multimap;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.none;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return 72000;
    }

    /** 26.4 {@code ItemStack.nextDamageWillBreak()}: a trident at max-1 cannot be used, thrown or riptided. */
    private static boolean nextDamageWillBreak(ItemStack stack) {
        return stack.isItemStackDamageable() && stack.getItemDamage() >= stack.getMaxDamage() - 1;
    }

    /**
     * 26.4 {@code ItemStack.hurtWithoutBreaking(1, player)}: applies Unbreaking and clamps the damage at max-1 instead
     * of destroying the trident.
     */
    private static void hurtWithoutBreaking(ItemStack stack, EntityPlayer player) {
        if (player.capabilities.isCreativeMode) return;
        if (stack == null || !stack.isItemStackDamageable()) return;
        if (nextDamageWillBreak(stack)) return;
        if (stack.attemptDamageItem(1, player.getRNG())) {
            stack.setItemDamage(stack.getMaxDamage() - 1);
        }
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!isEnabled()) return stack;
        if (nextDamageWillBreak(stack)) return stack;
        int riptide = ModEnchantments.riptide(stack);
        if (riptide > 0 && !player.isInWater() && !player.isWet()) return stack;
        player.setItemInUse(stack, getMaxItemUseDuration(stack));
        return stack;
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityPlayer player, int timeLeft) {
        if (!isEnabled()) return;
        int charge = getMaxItemUseDuration(stack) - timeLeft;
        if (charge < 10) return;
        if (nextDamageWillBreak(stack)) return;

        int riptide = ModEnchantments.riptide(stack);
        if (riptide > 0) {
            if (!player.isInWater() && !player.isWet()) return;
            performRiptide(world, player, stack, riptide);
            if (!world.isRemote) {
                hurtWithoutBreaking(stack, player);
            }
            return;
        }

        player.swingItem();
        if (world.isRemote) return;

        hurtWithoutBreaking(stack, player);
        EntityThrownTrident trident = new EntityThrownTrident(world, player, stack.copy());
        float pitch = player.rotationPitch / 180.0F * (float) Math.PI;
        float yaw = player.rotationYaw / 180.0F * (float) Math.PI;
        trident.setThrowableHeading(
            -MathHelper.sin(yaw) * MathHelper.cos(pitch),
            -MathHelper.sin(pitch),
            MathHelper.cos(yaw) * MathHelper.cos(pitch),
            2.5F,
            1.0F);
        world.spawnEntityInWorld(trident);
        world.playSoundAtEntity(player, "aquaacrobatics:item.trident.throw", 1.0F, 1.0F);
        if (!player.capabilities.isCreativeMode) {
            stack.stackSize--;
            if (stack.stackSize <= 0) player.setCurrentItemOrArmor(0, null);
        }
    }

    private static void performRiptide(World world, EntityPlayer player, ItemStack stack, int level) {
        // Exact Minecraft 26.4 TridentItem.releaseUsing riptide boost + 20-tick spin attack.
        float yawRad = player.rotationYaw * (float) (Math.PI / 180.0D);
        float pitchRad = player.rotationPitch * (float) (Math.PI / 180.0D);
        float dx = -MathHelper.sin(yawRad) * MathHelper.cos(pitchRad);
        float dy = -MathHelper.sin(pitchRad);
        float dz = MathHelper.cos(yawRad) * MathHelper.cos(pitchRad);
        float len = MathHelper.sqrt_float(dx * dx + dy * dy + dz * dz);
        float boost = 3.0F * ((1.0F + (float) level) / 4.0F);
        if (len > 1.0E-4F) {
            dx *= boost / len;
            dy *= boost / len;
            dz *= boost / len;
        }
        player.motionX += dx;
        player.motionY += dy;
        player.motionZ += dz;
        player.fallDistance = 0.0F;
        if (player.onGround) {
            player.moveEntity(0.0D, 1.1999999D, 0.0D);
        }
        if (player instanceof IPlayerResizeable resizeable) {
            resizeable.startSpinAttack(20);
        }
        if (!world.isRemote) {
            player.velocityChanged = true;
            String riptideSound = level >= 3 ? "aquaacrobatics:item.trident.riptide_3"
                : (level == 2 ? "aquaacrobatics:item.trident.riptide_2" : "aquaacrobatics:item.trident.riptide_1");
            world.playSoundAtEntity(player, riptideSound, 1.0F, 1.0F);
        }
    }

    private static boolean isEnabled() {
        return ConfigHandler.OceanConfig.enableTrident;
    }
}
