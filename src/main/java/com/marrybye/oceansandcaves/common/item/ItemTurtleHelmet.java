package com.marrybye.oceansandcaves.common.item;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;
import net.minecraftforge.common.util.EnumHelper;

import com.marrybye.oceansandcaves.common.AquaCreativeTab;

/** Turtle shell of 26.4: ten seconds of water breathing that only run down under water. */
public class ItemTurtleHelmet extends ItemArmor {

    private static final ArmorMaterial SCUTE = EnumHelper
        .addArmorMaterial("OCEANSANDCAVES_SCUTE", 25, new int[] { 2, 6, 5, 2 }, 9);
    private static final int BREATHING_TICKS = 200;
    /** Every new effect is sent to the client, so it is not renewed on every tick. */
    private static final int RENEW_INTERVAL = 10;

    public ItemTurtleHelmet() {
        super(SCUTE, 0, 0);
        setTextureName("oceansandcaves:turtle_helmet");
        setUnlocalizedName("oceansandcaves.turtle_helmet");
        setCreativeTab(AquaCreativeTab.INSTANCE);
    }

    @Override
    public void onArmorTick(World world, EntityPlayer player, ItemStack stack) {
        if (world.isRemote || player.isInsideOfMaterial(Material.water)) return;
        PotionEffect old = player.getActivePotionEffect(Potion.waterBreathing);
        if (old != null && old.getDuration() > BREATHING_TICKS - RENEW_INTERVAL) return;
        player.addPotionEffect(new PotionEffect(Potion.waterBreathing.id, BREATHING_TICKS, 0, true));
    }

    @Override
    public boolean getIsRepairable(ItemStack helmet, ItemStack material) {
        return material.getItem() == ModItems.turtleScute;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
        return "oceansandcaves:textures/models/armor/turtle_scute_layer_1.png";
    }
}
