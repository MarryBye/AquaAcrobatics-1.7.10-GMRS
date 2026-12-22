package com.marrybye.oceansandcaves.common.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.AquaCreativeTab;
import com.marrybye.oceansandcaves.common.block.cave.CaveBlocks;

/** Glow berries: food, and the seed of the cave vines when used on the underside of a block. */
public class ItemGlowBerries extends ItemFood {

    public ItemGlowBerries() {
        super(2, 0.1F, false);
        setUnlocalizedName("oceansandcaves.glow_berries");
        setTextureName("oceansandcaves:glow_berries");
        setCreativeTab(AquaCreativeTab.INSTANCE);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        int py = y;
        int px = x;
        int pz = z;
        switch (side) {
            case 0 -> py--;
            case 1 -> py++;
            case 2 -> pz--;
            case 3 -> pz++;
            case 4 -> px--;
            default -> px++;
        }
        if (!player.canPlayerEdit(px, py, pz, side, stack) || !world.isAirBlock(px, py, pz)
            || !CaveBlocks.caveVines.canBlockStay(world, px, py, pz)) return false;
        int meta = CaveBlocks.caveVines.onBlockPlaced(world, px, py, pz, side, hitX, hitY, hitZ, 0);
        if (!world.setBlock(px, py, pz, CaveBlocks.caveVines, meta, 3)) return false;
        world.playSoundEffect(
            px + 0.5D,
            py + 0.5D,
            pz + 0.5D,
            CaveBlocks.caveVines.stepSound.func_150496_b(),
            1.0F,
            CaveBlocks.caveVines.stepSound.getPitch() * 0.8F);
        stack.stackSize--;
        return true;
    }
}
