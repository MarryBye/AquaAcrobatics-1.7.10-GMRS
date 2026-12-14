package com.marrybye.aquaacrobatics.common.entity;

import java.util.List;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

import com.marrybye.aquaacrobatics.common.item.ModItems;
import com.marrybye.aquaacrobatics.common.world.AquaBiomes;
import com.marrybye.aquaacrobatics.common.world.OceanBlockPlacer;
import com.marrybye.aquaacrobatics.config.ConfigHandler;

public class EntityAquaFish extends EntityWaterMob {

    public static final int TYPE_COD = 0;
    public static final int TYPE_SALMON = 1;
    public static final int TYPE_TROPICAL = 2;
    public static final int TYPE_PUFFERFISH = 3;

    public static final int PUFF_SMALL = 0;
    public static final int PUFF_MID = 1;
    public static final int PUFF_FULL = 2;

    private static final int DATA_TYPE = 20;
    private static final int DATA_PUFF_STATE = 21;
    private static final int DATA_COLOUR = 22;
    private static final int DATA_PATTERN = 23;

    private double swimX;
    private double swimY;
    private double swimZ;
    private int inflateCounter;
    private int deflateTimer;
    private int panicInflateTicks;
    private int lastPuffSize = -1;

    public EntityAquaFish(World world) {
        super(world);
        setSize(0.55F, 0.35F);
        setType(rand.nextInt(4));
        setColour(rand.nextInt(16));
        setPattern(rand.nextInt(6) | (rand.nextInt(16) << 4));
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(DATA_TYPE, (byte) 0);
        dataWatcher.addObject(DATA_PUFF_STATE, (byte) 0);
        dataWatcher.addObject(DATA_COLOUR, (byte) 0);
        dataWatcher.addObject(DATA_PATTERN, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(3.0D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.4D);
    }

    public int getType() {
        return dataWatcher.getWatchableObjectByte(DATA_TYPE) & 3;
    }

    public void setType(int type) {
        dataWatcher.updateObject(DATA_TYPE, (byte) (type & 3));
    }

    public int getPuffState() {
        return dataWatcher.getWatchableObjectByte(DATA_PUFF_STATE) & 3;
    }

    public void setPuffState(int state) {
        int clamped = Math.max(PUFF_SMALL, Math.min(PUFF_FULL, state));
        dataWatcher.updateObject(DATA_PUFF_STATE, (byte) clamped);
        updatePufferSize(clamped);
    }

    public int getColour() {
        return dataWatcher.getWatchableObjectByte(DATA_COLOUR) & 15;
    }

    public void setColour(int colour) {
        dataWatcher.updateObject(DATA_COLOUR, (byte) (colour & 15));
    }

    public int getPatternIndex() {
        return dataWatcher.getWatchableObjectByte(DATA_PATTERN) & 7;
    }

    public int getPatternColour() {
        return (dataWatcher.getWatchableObjectByte(DATA_PATTERN) >> 4) & 15;
    }

    public void setPattern(int packed) {
        dataWatcher.updateObject(DATA_PATTERN, (byte) packed);
    }

    private void updatePufferSize(int state) {
        if (getType() != TYPE_PUFFERFISH || state == lastPuffSize) return;
        lastPuffSize = state;
        if (state == PUFF_SMALL) {
            setSize(0.35F, 0.35F);
        } else if (state == PUFF_MID) {
            setSize(0.5F, 0.5F);
        } else {
            setSize(0.7F, 0.7F);
        }
    }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX);
        int y = MathHelper.floor_double(posY);
        int z = MathHelper.floor_double(posZ);
        if (ConfigHandler.oceanConfig != null && !ConfigHandler.oceanConfig.spawnFish) return false;
        if (worldObj.getEntitiesWithinAABB(EntityAquaFish.class, boundingBox.expand(16.0D, 16.0D, 16.0D))
            .size() >= 4) return false;
        if (y >= OceanBlockPlacer.seaLevel(worldObj) - 1) return false;
        boolean canSpawn = worldObj.getBlock(x, y, z)
            .getMaterial() == Material.water
            && worldObj.getBlock(x, y + 1, z)
                .getMaterial() == Material.water
            && worldObj.checkNoEntityCollision(boundingBox);
        if (canSpawn && !worldObj.isRemote) {
            pickSpeciesForBiome(worldObj.getBiomeGenForCoords(x, z), x, z);
        }
        return canSpawn;
    }

    /**
     * Picks the biome-appropriate fish species (rivers: salmon/cod; warm oceans: tropical/puffer; cold/normal:
     * cod/salmon).
     */
    public void pickSpeciesForBiome(BiomeGenBase biome, int x, int z) {
        if (AquaBiomes.isRiver(biome)) {
            setType(rand.nextInt(4) == 0 ? TYPE_COD : TYPE_SALMON);
        } else if (AquaBiomes.isWarm(biome, worldObj.getSeed(), x, z)) {
            setType(rand.nextInt(3) == 0 ? TYPE_PUFFERFISH : TYPE_TROPICAL);
        } else if (AquaBiomes.isCold(biome, worldObj.getSeed(), x, z)) {
            setType(rand.nextBoolean() ? TYPE_SALMON : TYPE_COD);
        } else {
            setType(rand.nextInt(4) == 0 ? TYPE_SALMON : TYPE_COD);
        }
    }

    @Override
    public String getCommandSenderName() {
        if (hasCustomNameTag()) {
            return getCustomNameTag();
        }
        switch (getType()) {
            case TYPE_SALMON:
                return StatCollector.translateToLocal("entity.aquaacrobatics.salmon.name");
            case TYPE_TROPICAL:
                return StatCollector.translateToLocal("entity.aquaacrobatics.tropical_fish.name");
            case TYPE_PUFFERFISH:
                return StatCollector.translateToLocal("entity.aquaacrobatics.pufferfish.name");
            default:
                return StatCollector.translateToLocal("entity.aquaacrobatics.cod.name");
        }
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();

        if (getType() == TYPE_PUFFERFISH) {
            updatePufferSize(getPuffState());
            if (!worldObj.isRemote && isEntityAlive() && (ticksExisted & 3) == 0) {
                tickPufferfish();
            }
        }

        if (isInWater()) {
            if (ticksExisted % 50 == 0 || swimX == 0.0D && swimY == 0.0D && swimZ == 0.0D) {
                swimX = rand.nextDouble() * 2.0D - 1.0D;
                swimY = (rand.nextDouble() - 0.5D) * 0.4D;
                swimZ = rand.nextDouble() * 2.0D - 1.0D;
            }
            // Keep fish strictly below the water surface so they never breach, beach on shores, or spam splash sounds.
            int fx = MathHelper.floor_double(posX);
            int fyAbove = MathHelper.floor_double(posY + height + 0.35D);
            int fz = MathHelper.floor_double(posZ);
            if (worldObj.getBlock(fx, fyAbove, fz)
                .getMaterial() != Material.water) {
                if (swimY > -0.15D) swimY = -0.25D;
                if (motionY > -0.02D) motionY = -0.02D;
            }
            motionX += swimX * 0.004D;
            motionY += swimY * 0.002D;
            motionZ += swimZ * 0.004D;
            motionX = MathHelper.clamp_double(motionX, -0.08D, 0.08D);
            motionY = MathHelper.clamp_double(motionY, -0.04D, 0.04D);
            motionZ = MathHelper.clamp_double(motionZ, -0.08D, 0.08D);
            if (isCollidedHorizontally) {
                swimX = -swimX;
                swimZ = -swimZ;
            }
            if (motionX * motionX + motionZ * motionZ > 1.0E-5D) {
                float targetYaw = (float) (Math.atan2(motionZ, motionX) * 180.0D / Math.PI) - 90.0F;
                rotationYaw = targetYaw;
                renderYawOffset = targetYaw;
                rotationYawHead = targetYaw;
            }
        } else if (!worldObj.isRemote) {
            if (this.onGround && this.isCollidedVertically) {
                this.motionY += 0.4D;
                this.motionX += (this.rand.nextFloat() * 2.0F - 1.0F) * 0.05F;
                this.motionZ += (this.rand.nextFloat() * 2.0F - 1.0F) * 0.05F;
                this.onGround = false;
                this.isAirBorne = true;
                playSound(getFlopSound(), 1.0F, 1.0F);
            } else {
                motionY -= 0.04D;
            }
        }
    }

    @Override
    protected String getLivingSound() {
        return null;
    }

    @Override
    protected String getHurtSound() {
        switch (getType()) {
            case TYPE_SALMON:
                return "aquaacrobatics:entity.salmon.hurt";
            case TYPE_TROPICAL:
                return "aquaacrobatics:entity.tropical_fish.hurt";
            case TYPE_PUFFERFISH:
                return "aquaacrobatics:entity.puffer_fish.hurt";
            case TYPE_COD:
            default:
                return "aquaacrobatics:entity.cod.hurt";
        }
    }

    @Override
    protected String getDeathSound() {
        switch (getType()) {
            case TYPE_SALMON:
                return "aquaacrobatics:entity.salmon.death";
            case TYPE_TROPICAL:
                return "aquaacrobatics:entity.tropical_fish.death";
            case TYPE_PUFFERFISH:
                return "aquaacrobatics:entity.puffer_fish.death";
            case TYPE_COD:
            default:
                return "aquaacrobatics:entity.cod.death";
        }
    }

    private String getFlopSound() {
        switch (getType()) {
            case TYPE_SALMON:
                return "aquaacrobatics:entity.salmon.flop";
            case TYPE_TROPICAL:
                return "aquaacrobatics:entity.tropical_fish.flop";
            case TYPE_PUFFERFISH:
                return "aquaacrobatics:entity.puffer_fish.flop";
            case TYPE_COD:
            default:
                return "aquaacrobatics:entity.cod.flop";
        }
    }

    @Override
    protected String getSwimSound() {
        return "aquaacrobatics:entity.fish.swim";
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (isInWater()) {
            // Smooth underwater glide without vanilla's isCollidedHorizontally motionY = 0.3D shore-launch jump.
            moveEntity(motionX, motionY, motionZ);
            motionX *= 0.9D;
            motionY *= 0.9D;
            motionZ *= 0.9D;
        } else {
            super.moveEntityWithHeading(strafe, forward);
        }
    }

    @Override
    protected void func_145780_a(int x, int y, int z, net.minecraft.block.Block block) {
        // Fish do not produce footstep sounds.
    }

    @Override
    public void playSound(String name, float volume, float pitch) {
        // Suppress vanilla's loud swim/splash loop sounds for fish (pufferfish puff/sting sounds still play).
        if ("game.neutral.swim".equals(name) || "game.neutral.swim.splash".equals(name)) {
            return;
        }
        super.playSound(name, volume, pitch);
    }

    /** Matches Minecraft 26.4 Pufferfish puff/deflate state machine and sting damage. */
    private void tickPufferfish() {
        if (panicInflateTicks > 0) {
            panicInflateTicks--;
        }
        boolean threatened = panicInflateTicks > 0 || hasThreatNearby();
        if (threatened) {
            inflateCounter++;
            deflateTimer = 0;
            if (getPuffState() == PUFF_SMALL) {
                playSound("aquaacrobatics:entity.puffer_fish.blow_up", 1.0F, getSoundPitch());
                setPuffState(PUFF_MID);
            } else if (inflateCounter > 40 && getPuffState() == PUFF_MID) {
                playSound("aquaacrobatics:entity.puffer_fish.blow_up", 1.0F, getSoundPitch());
                setPuffState(PUFF_FULL);
            }
        } else {
            inflateCounter = 0;
            if (getPuffState() != PUFF_SMALL) {
                deflateTimer++;
                if (deflateTimer > 60 && getPuffState() == PUFF_FULL) {
                    playSound("aquaacrobatics:entity.puffer_fish.blow_out", 1.0F, getSoundPitch());
                    setPuffState(PUFF_MID);
                } else if (deflateTimer > 100 && getPuffState() == PUFF_MID) {
                    playSound("aquaacrobatics:entity.puffer_fish.blow_out", 1.0F, getSoundPitch());
                    setPuffState(PUFF_SMALL);
                }
            }
        }

        int puff = getPuffState();
        if (puff > PUFF_SMALL) {
            @SuppressWarnings("unchecked")
            List<EntityLivingBase> nearby = worldObj
                .getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(0.3D, 0.3D, 0.3D));
            for (EntityLivingBase target : nearby) {
                if (target == this || !target.isEntityAlive() || target instanceof EntityWaterMob) continue;
                if (target instanceof EntityPlayer && ((EntityPlayer) target).capabilities.isCreativeMode) continue;
                sting(target, puff);
            }
        }
    }

    private boolean hasThreatNearby() {
        @SuppressWarnings("unchecked")
        List<EntityLivingBase> nearby = worldObj
            .getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(2.5D, 2.5D, 2.5D));
        for (EntityLivingBase entity : nearby) {
            if (entity == this || !entity.isEntityAlive() || entity instanceof EntityWaterMob) continue;
            if (entity instanceof EntityPlayer && ((EntityPlayer) entity).capabilities.isCreativeMode) continue;
            return true;
        }
        return false;
    }

    private void sting(EntityLivingBase target, int puffState) {
        if (target.attackEntityFrom(DamageSource.causeMobDamage(this), 1.0F + puffState)) {
            target.addPotionEffect(new PotionEffect(Potion.poison.id, 60 * puffState, 0));
            playSound("aquaacrobatics:entity.puffer_fish.sting", 1.0F, 1.0F);
        }
    }

    @Override
    public void onCollideWithPlayer(EntityPlayer player) {
        super.onCollideWithPlayer(player);
        if (!worldObj.isRemote && getType() == TYPE_PUFFERFISH && !player.capabilities.isCreativeMode) {
            int puff = getPuffState();
            if (puff > PUFF_SMALL) {
                sting(player, puff);
            }
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source.getEntity() instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) source.getEntity();
            if (player.getCurrentEquippedItem() != null && player.getCurrentEquippedItem()
                .getItem() == ModItems.trident) {
                amount *= 2.0F;
            }
        }
        boolean hurt = super.attackEntityFrom(source, amount);
        if (hurt && !worldObj.isRemote && getType() == TYPE_PUFFERFISH && isEntityAlive()) {
            panicInflateTicks = 80;
            deflateTimer = 0;
            inflateCounter = 45;
            if (getPuffState() != PUFF_FULL) {
                playSound("aquaacrobatics:entity.puffer_fish.blow_up", 1.0F, getSoundPitch());
                setPuffState(PUFF_FULL);
            }
        }
        return hurt;
    }

    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) {
        int count = 1 + rand.nextInt(1 + looting);
        int meta = getType();
        if (isBurning()) {
            if (meta == TYPE_COD || meta == TYPE_SALMON) {
                entityDropItem(new ItemStack(ModItems.cookedFish, count, meta), 0.0F);
            }
        } else {
            entityDropItem(new ItemStack(ModItems.fish, count, meta), 0.0F);
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setByte("FishType", (byte) getType());
        tag.setByte("PuffState", (byte) getPuffState());
        tag.setByte("FishColour", (byte) getColour());
        tag.setByte("FishPattern", (byte) (getPatternIndex() | (getPatternColour() << 4)));
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setType(tag.getByte("FishType"));
        setPuffState(tag.getByte("PuffState"));
        setColour(tag.getByte("FishColour"));
        setPattern(tag.getByte("FishPattern"));
    }
}
