package com.marrybye.oceansandcaves.common.entity;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.marrybye.oceansandcaves.common.block.cave.BlockSpeleothem;
import com.marrybye.oceansandcaves.common.block.cave.CaveDamage;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

/** One piece of a falling stalactite, 26.4 {@code FallingBlockEntity} with the damage of its tip. */
public class EntityFallingStalactite extends Entity implements IEntityAdditionalSpawnData {

    private static final int MAX_DAMAGE = 40;
    private static final int MAX_AGE = 600;

    private Block block;
    private int meta;
    private float damagePerBlock;

    public EntityFallingStalactite(World world) {
        super(world);
        setSize(0.98F, 0.98F);
        yOffset = height / 2.0F;
        preventEntitySpawning = true;
    }

    public EntityFallingStalactite(World world, int x, int y, int z, Block block, int meta, float damagePerBlock) {
        this(world);
        this.block = block;
        this.meta = meta;
        this.damagePerBlock = damagePerBlock;
        setPosition(x + 0.5D, y + 0.5D, z + 0.5D);
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
    }

    public Block getBlock() {
        return block;
    }

    public int getMeta() {
        return meta;
    }

    @Override
    protected void entityInit() {}

    @Override
    protected boolean canTriggerWalking() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isDead;
    }

    @Override
    public void onUpdate() {
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        motionY -= 0.04D;
        moveEntity(motionX, motionY, motionZ);
        motionX *= 0.98D;
        motionY *= 0.98D;
        motionZ *= 0.98D;
        ticksExisted++;
        if (worldObj.isRemote) return;
        if (!onGround && ticksExisted <= MAX_AGE && posY > -64.0D) return;
        setDead();
        if (block == null) return;
        if (block instanceof BlockSpeleothem speleothem) {
            worldObj.playSoundEffect(posX, posY, posZ, speleothem.getLandingSound(), 2.0F, 1.0F);
        }
        if (worldObj.getGameRules()
            .getGameRuleBooleanValue("doTileDrops")) {
            entityDropItem(new ItemStack(Item.getItemFromBlock(block)), 0.0F);
        }
    }

    @Override
    protected void fall(float distance) {
        int blocks = MathHelper.ceiling_float_int(distance - 1.0F);
        if (worldObj.isRemote || damagePerBlock <= 0.0F || blocks <= 0) return;
        float damage = Math.min(MathHelper.floor_float(blocks * damagePerBlock), MAX_DAMAGE);
        @SuppressWarnings("unchecked")
        List<Entity> hit = worldObj.getEntitiesWithinAABBExcludingEntity(this, boundingBox);
        for (Entity entity : hit) {
            float dealt = damage;
            if (entity instanceof EntityLivingBase living && living.getEquipmentInSlot(4) != null) {
                // Same rule as for a falling anvil: a helmet takes a quarter of the damage and wears out.
                living.getEquipmentInSlot(4)
                    .damageItem((int) (damage * 4.0F + rand.nextFloat() * damage * 2.0F), living);
                dealt *= 0.75F;
            }
            entity.attackEntityFrom(CaveDamage.FALLING_STALACTITE, dealt);
        }
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        if (block != null) tag.setString("Block", Block.blockRegistry.getNameForObject(block));
        tag.setByte("Meta", (byte) meta);
        tag.setFloat("Damage", damagePerBlock);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        block = Block.getBlockFromName(tag.getString("Block"));
        meta = tag.getByte("Meta");
        damagePerBlock = tag.getFloat("Damage");
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeInt(block == null ? 0 : Block.getIdFromBlock(block));
        buffer.writeByte(meta);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        block = Block.getBlockById(buffer.readInt());
        meta = buffer.readByte();
    }
}
