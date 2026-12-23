package com.marrybye.oceansandcaves.common.entity;

import java.util.IdentityHashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import com.marrybye.oceansandcaves.common.block.ModBlocks;
import com.marrybye.oceansandcaves.common.block.cave.CaveBlocks;

/**
 * What the block inside a sulfur cube does to it: the files of 26.4 {@code sulfur_cube_archetype} and the item tags of
 * the same names, cut down to the blocks that exist here.
 */
public enum SulfurCubeArchetype {

    BOUNCY(-2.0F, 0.9F, 0.3F, 0.01F, true, 0.4125F, 0.105F, 0.7F, 0.3F),
    COLD(0.5F, 0.1F, 0.05F, 0.01F, false, 0.6625F, 0.09F, 1.0F, 0.05F),
    EXPLOSIVE(-1.0F, 0.5F, 0.3F, 0.3F, true, 0.4125F, 0.09F, 0.7F, 0.1F),
    FAST_FLAT(-1.0F, 0.5F, 0.2F, 0.01F, false, 0.9125F, 0.09F, 0.9F, 0.03F),
    FAST_SLIDING(0.5F, 0.1F, 0.05F, 0.01F, false, 0.6625F, 0.09F, 1.0F, 0.05F),
    HIGH_RESISTANCE(0.7F, 0.2F, 1.0F, 0.01F, false, 0.4125F, 0.09F, 0.7F, 0.03F),
    HOT(-1.0F, 0.5F, 0.3F, 0.1F, true, 0.4125F, 0.09F, 0.7F, 0.2F),
    LIGHT(-1.0F, 1.0F, 0.3F, 1.8F, true, 0.4125F, 0.18F, 0.7F, 0.2F),
    REGULAR(-1.0F, 0.5F, 0.3F, 0.1F, true, 0.4125F, 0.09F, 0.5F, 0.2F),
    SLOW_BOUNCY(0.4F, 0.6F, 0.3F, 0.05F, false, 0.4125F, 0.24F, 0.5F, 0.05F),
    SLOW_FLAT(0.5F, 0.4F, 0.4F, 0.1F, false, 0.4125F, 0.105F, 0.9F, 0.03F),
    SLOW_SLIDING(0.8F, 0.1F, 0.05F, 0.01F, false, 0.4125F, 0.09F, 1.0F, 0.02F);

    public static final int FUSE = 120;
    public static final float EXPLOSION_POWER = 3.0F;

    private static final Map<Block, SulfurCubeArchetype> BLOCKS = new IdentityHashMap<>();
    private static final String[][] ORES = { { "plankWood", "logWood" },
        { "oreIron", "oreGold", "oreCopper", "blockCopper" },
        { "oreCoal", "oreLapis", "oreRedstone", "oreDiamond", "oreEmerald", "oreQuartz" } };

    public final float knockbackResistance;
    public final float bounciness;
    public final float friction;
    public final float airDrag;
    public final boolean buoyant;
    public final float horizontalPower;
    public final float verticalPower;
    public final int pushSoundCooldown;
    public final float pushSoundThreshold;

    SulfurCubeArchetype(float knockbackResistance, float bounciness, float friction, float airDrag, boolean buoyant,
        float horizontalPower, float verticalPower, float pushSoundSeconds, float pushSoundThreshold) {
        this.knockbackResistance = knockbackResistance;
        this.bounciness = bounciness;
        this.friction = friction;
        this.airDrag = airDrag;
        this.buoyant = buoyant;
        this.horizontalPower = horizontalPower;
        this.verticalPower = verticalPower;
        this.pushSoundCooldown = (int) (pushSoundSeconds * 20.0F);
        this.pushSoundThreshold = pushSoundThreshold;
    }

    public String sound(String action) {
        String name = this == COLD ? "fast_sliding" : name().toLowerCase(java.util.Locale.ROOT);
        return "oceansandcaves:entity.sulfur_cube." + name + "." + action;
    }

    /** @return null when the cube does not swallow the item */
    public static SulfurCubeArchetype of(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof ItemBlock)) return null;
        Block block = Block.getBlockFromItem(stack.getItem());
        if (BLOCKS.isEmpty()) fill();
        // Mud bricks of Et Futurum Requiem share the block with packed mud.
        if (block == ModBlocks.packedMud && stack.getItemDamage() == 1) return SLOW_BOUNCY;
        SulfurCubeArchetype known = BLOCKS.get(block);
        if (known != null) return known;
        for (int id : OreDictionary.getOreIDs(stack)) {
            String ore = OreDictionary.getOreName(id);
            for (int group = 0; group < ORES.length; group++) {
                for (String name : ORES[group]) {
                    if (name.equals(ore)) return group == 0 ? BOUNCY : group == 1 ? SLOW_FLAT : SLOW_BOUNCY;
                }
            }
        }
        return null;
    }

    private static void add(SulfurCubeArchetype archetype, Block... blocks) {
        for (Block block : blocks) if (block != null) BLOCKS.put(block, archetype);
    }

    private static void fill() {
        add(BOUNCY, Blocks.planks, Blocks.log, Blocks.log2, ModBlocks.mangrovePlanks, ModBlocks.mangroveLog);
        add(BOUNCY, ModBlocks.strippedMangroveLog);
        add(COLD, ModBlocks.blueIce);
        add(EXPLOSIVE, Blocks.tnt);
        add(FAST_FLAT, ModBlocks.coralBlock, ModBlocks.sponge, ModBlocks.driedKelpBlock, Blocks.sponge);
        add(FAST_FLAT, CaveBlocks.mossBlock, Blocks.melon_block, Blocks.hay_block, Blocks.pumpkin, Blocks.lit_pumpkin);
        add(FAST_SLIDING, Blocks.packed_ice, Blocks.snow, CaveBlocks.packedIceBricks, CaveBlocks.chiseledPackedIce);
        add(FAST_SLIDING, CaveBlocks.snowBricks);
        add(HIGH_RESISTANCE, Blocks.soul_sand);
        add(HOT, ModBlocks.magmaBlock);
        add(LIGHT, Blocks.wool);
        add(REGULAR, Blocks.dirt, Blocks.grass, Blocks.clay, Blocks.coal_block, CaveBlocks.rootedDirt);
        add(REGULAR, ModBlocks.mud, ModBlocks.packedMud, ModBlocks.muddyMangroveRoots);
        add(
            SLOW_BOUNCY,
            Blocks.stone,
            Blocks.cobblestone,
            Blocks.mossy_cobblestone,
            Blocks.stonebrick,
            Blocks.sandstone);
        add(SLOW_BOUNCY, Blocks.brick_block, Blocks.nether_brick, Blocks.netherrack, Blocks.end_stone, Blocks.obsidian);
        add(SLOW_BOUNCY, Blocks.quartz_block, Blocks.quartz_ore, Blocks.redstone_lamp, Blocks.glowstone);
        add(SLOW_BOUNCY, Blocks.diamond_block, Blocks.emerald_block, Blocks.lapis_block);
        add(
            SLOW_BOUNCY,
            Blocks.hardened_clay,
            Blocks.stained_hardened_clay,
            ModBlocks.prismarine,
            ModBlocks.seaLantern);
        add(SLOW_BOUNCY, CaveBlocks.dripstoneBlock, CaveBlocks.calcite, CaveBlocks.tuff, ModBlocks.mudBricks);
        add(SLOW_BOUNCY, CaveBlocks.sulfur, CaveBlocks.polishedSulfur, CaveBlocks.sulfurBricks);
        add(SLOW_BOUNCY, CaveBlocks.chiseledSulfur, CaveBlocks.cinnabar, CaveBlocks.polishedCinnabar);
        add(SLOW_BOUNCY, CaveBlocks.cinnabarBricks, CaveBlocks.chiseledCinnabar);
        // Own blocks, next to their counterparts.
        add(SLOW_BOUNCY, CaveBlocks.redDripstoneBlock, CaveBlocks.scorchedStone, CaveBlocks.scorchedStoneBricks);
        add(SLOW_BOUNCY, CaveBlocks.chiseledScorchedStone);
        add(SLOW_FLAT, Blocks.iron_block, Blocks.gold_block);
        add(SLOW_SLIDING, Blocks.brown_mushroom_block, Blocks.red_mushroom_block, Blocks.mycelium);
    }
}
