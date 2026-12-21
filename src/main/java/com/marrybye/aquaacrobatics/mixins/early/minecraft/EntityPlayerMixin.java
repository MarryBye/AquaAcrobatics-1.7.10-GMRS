package com.marrybye.aquaacrobatics.mixins.early.minecraft;

import static com.marrybye.aquaacrobatics.config.ConfigHandler.MiscellaneousConfig.CrawlingId;
import static com.marrybye.aquaacrobatics.config.ConfigHandler.MiscellaneousConfig.poseId;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nonnull;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.PlayerCapabilities;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.google.common.collect.ImmutableMap;
import com.marrybye.aquaacrobatics.client.entity.IPlayerSPSwimming;
import com.marrybye.aquaacrobatics.common.block.BlockBubbleColumn;
import com.marrybye.aquaacrobatics.common.block.IWaterCellBlock;
import com.marrybye.aquaacrobatics.common.fluid.FluidlogManager;
import com.marrybye.aquaacrobatics.config.ConfigHandler;
import com.marrybye.aquaacrobatics.entity.EntitySize;
import com.marrybye.aquaacrobatics.entity.Pose;
import com.marrybye.aquaacrobatics.entity.player.IPlayerResizeable;
import com.marrybye.aquaacrobatics.integration.IntegrationManager;
import com.marrybye.aquaacrobatics.integration.efr.EFRIntegration;
import com.marrybye.aquaacrobatics.integration.morph.MorphIntegration;
import com.marrybye.aquaacrobatics.network.NetworkHandler;
import com.marrybye.aquaacrobatics.network.message.PacketSpinAttack;
import com.marrybye.aquaacrobatics.util.math.MathHelperNew;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SuppressWarnings({ "unused", "ConstantConditions" })
@Mixin(EntityPlayer.class)
public abstract class EntityPlayerMixin extends EntityLivingBase implements IPlayerResizeable {

    @Unique
    private static final EntitySize aqua$STANDING_SIZE = EntitySize.flexible(0.6F, 1.8F);
    @Unique
    private static final Map<Pose, EntitySize> aqua$SIZE_BY_POSE = ImmutableMap.<Pose, EntitySize>builder()
        .put(Pose.STANDING, aqua$STANDING_SIZE)
        .put(Pose.SLEEPING, EntitySize.flexible(0.2F, 0.2F))
        .put(Pose.FALL_FLYING, EntitySize.flexible(0.6F, 0.6F))
        .put(Pose.SWIMMING, EntitySize.flexible(0.6F, 0.6F))
        .put(Pose.SPIN_ATTACK, EntitySize.flexible(0.6F, 0.6F))
        .put(Pose.CROUCHING, EntitySize.flexible(0.6F, 1.5F))
        .put(Pose.DYING, EntitySize.flexible(0.2F, 0.2F))
        .build();

    @Shadow
    public PlayerCapabilities capabilities;
    @Shadow
    public float prevCameraYaw;
    @Shadow
    public float cameraYaw;
    @Shadow(remap = false)
    @Final // don't accidentally write to this
    public float eyeHeight;

    @Unique
    protected boolean aqua$eyesInWater;
    @Unique
    private EntitySize aqua$size;
    @Unique
    private float aqua$previousEyeHeight;
    @Unique
    private float aqua$swimAnimation;
    @Unique
    private float aqua$lastSwimAnimation;
    @Unique
    private float aqua$timeUnderwater;

    public EntityPlayerMixin(World worldIn) {

        super(worldIn);
    }

    @Unique
    @Inject(method = "<init>", at = @At("RETURN"))
    private void aqua$onConstructed(CallbackInfo callbackInfo) {
        this.aqua$size = EntitySize.flexible(0.6F, 1.8F);
        this.getDataWatcher()
            .addObject(poseId, Pose.STANDING.ordinal());
        this.getDataWatcher()
            .addObject(CrawlingId, 0);
    }

    @Override
    public void func_145781_i(@Nonnull int key) {
        if (key == poseId && this.worldObj.isRemote && !this.isRiding()) {
            this.aqua$recalculateEyeHeight();
            this.recalculateSize();

        }

        super.func_145781_i(key);
    }

    @Override
    public void onEntityUpdate() {

        super.onEntityUpdate();
        if (this.isInWater()) {
            int i = EFRIntegration.isSpectator(this.aqua$getPlayer()) ? 10 : 1;
            this.aqua$timeUnderwater = MathHelper.clamp_float(this.aqua$timeUnderwater + i, 0, 600);
        } else if (this.aqua$timeUnderwater > 0) {
            this.aqua$timeUnderwater = MathHelper.clamp_float(this.aqua$timeUnderwater - 10, 0, 600);
        }

        // updateAquatics
        this.aqua$updateEyesInWater();
        this.updateSwimming();

        if (!this.worldObj.isRemote && ConfigHandler.MovementConfig.effectsWhileCrawling
            && !this.capabilities.isFlying
            && !EFRIntegration.isSpectator(this.aqua$getPlayer())
            && this.getPose() == Pose.SWIMMING
            && !this.isInWater()) {
            if (this.getActivePotionEffect(Potion.moveSlowdown) == null) {
                this.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 10, 0, true));
            }
            if (this.getActivePotionEffect(Potion.digSlowdown) == null) {
                this.addPotionEffect(new PotionEffect(Potion.digSlowdown.id, 10, 0, true));
            }
        }
    }

    // based on 1.16
    @Override
    public float getWaterVision() {
        if (!this.isInWater()) {
            return 0.0f;
        } else {
            float f = 600.0f;
            float f1 = 100.0f;
            if (this.aqua$timeUnderwater >= 600.0f) {
                return 1.0f;
            } else {
                float f2 = MathHelper.clamp_float(this.aqua$timeUnderwater / 100.0f, 0.0f, 1.0f);
                float f3 = this.aqua$timeUnderwater < 100.0f ? 0.0f
                    : MathHelper.clamp_float(((float) this.aqua$timeUnderwater - 100.0f) / 500.0f, 0.0f, 1.0f);
                return f2 * 0.6f + f3 * 0.39999998f;
            }
        }
    }

    @Override
    public boolean canForceCrawling() {
        return ConfigHandler.MovementConfig.enableToggleCrawling && !this.isRiding()
            && !this.capabilities.isFlying
            && !this.isOnLadder();
    }

    @Override
    public boolean isForcingCrawling() {
        return ConfigHandler.MovementConfig.enableToggleCrawling && this.canForceCrawling()
            && this.getDataWatcher()
                .getWatchableObjectInt(CrawlingId) == 1;
    }

    @Override
    public void setForcingCrawling(boolean flag) {
        if (flag && !this.canForceCrawling()) return;
        this.getDataWatcher()
            .updateObject(CrawlingId, flag ? 1 : 0);
    }

    @Override
    public boolean canSwim() {

        return this.aqua$eyesInWater && this.isInWater();
    }

    @Override
    public void updateSwimming() {

        if (this.capabilities.isFlying) {

            this.setSwimming(false);
        } else if (this.isSwimming()) {

            this.setSwimming(this.isSprinting() && this.isInWater() && !this.isRiding());
        } else {
            this.setSwimming(this.isSprinting() && this.canSwim() && !this.isRiding());
        }
    }

    @Unique
    private void aqua$updateEyesInWater() {

        this.aqua$eyesInWater = this.isInsideOfMaterial(Material.water);
    }

    @Unique
    @SuppressWarnings("UnusedReturnValue")
    protected boolean aqua$updateEyesInWaterPlayer() {

        this.aqua$eyesInWater = this.isInsideOfMaterial(Material.water);
        return this.aqua$eyesInWater;
    }

    @Override
    public boolean getEyesInWaterPlayer() {

        return this.aqua$eyesInWater;
    }

    @Override
    public final float getWidth() {

        return this.aqua$size.width;
    }

    @Override
    public final float getHeight() {

        return this.aqua$size.height;
    }

    @Override
    public EntitySize getSize(Pose poseIn) {
        return aqua$SIZE_BY_POSE.getOrDefault(poseIn, aqua$STANDING_SIZE);
    }

    @Override
    public void recalculateSize() {
        EntitySize oldSize = this.aqua$size;
        Pose pose = this.getPose();
        EntitySize newSize = this.getSize(pose);
        if (this.isResizingAllowed()) {

            this.recalculateSize(oldSize, newSize);
            // don't forget to update those
            this.width = newSize.width;
            this.height = newSize.height;
        }

        // update after calling #isResizingAllowed
        this.aqua$size = newSize;
    }

    protected void recalculateSize(EntitySize oldSize, EntitySize newSize) {
        if (newSize.width < oldSize.width) {

            double d0 = (double) newSize.width / 2.0;
            // posY is the eye position for the local player, so the feet have to be read off the bounding box
            double minY = this.boundingBox.minY;
            this.boundingBox.setBB(
                AxisAlignedBB.getBoundingBox(
                    this.posX - d0,
                    minY,
                    this.posZ - d0,
                    this.posX + d0,
                    minY + (double) newSize.height,
                    this.posZ + d0));
        } else {

            AxisAlignedBB axisalignedbb = this.boundingBox;
            this.boundingBox.setBB(
                AxisAlignedBB.getBoundingBox(
                    axisalignedbb.minX,
                    axisalignedbb.minY,
                    axisalignedbb.minZ,
                    axisalignedbb.minX + (double) newSize.width,
                    axisalignedbb.minY + (double) newSize.height,
                    axisalignedbb.minZ + (double) newSize.width));
            if (newSize.width > oldSize.width && !this.firstUpdate && !this.worldObj.isRemote) {

                float distance = oldSize.width - newSize.width;
                this.moveEntity(distance, 0.0, distance);
            }
        }
    }

    @Unique
    private void aqua$recalculateEyeHeight() {
        this.aqua$previousEyeHeight = this.eyeHeight;
    }

    @Override
    public boolean isResizingAllowed() {

        // Forge queries the eye height from Entity's constructor, before our fields exist
        if (this.aqua$size == null || this.boundingBox == null) {
            return false;
        }

        if (IntegrationManager.isMorphEnabled() && MorphIntegration.isMorphing(this.aqua$getPlayer())) {
            return false;
        }

        // is another mod interfering
        final float delta = 0.025F;
        AxisAlignedBB bb = this.boundingBox;
        // something is not right
        if (this.width < delta || this.height < delta || bb.maxX - bb.minX < delta || bb.maxY - bb.minY < delta) {

            return true;
        }

        boolean sizeIsOk = Math.abs(this.width / this.getWidth() - 1.0F) < delta
            && Math.abs(this.height / this.getHeight() - 1.0F) < delta;
        boolean boundingBoxIsOk = Math.abs((bb.maxX - bb.minX) / this.getWidth() - 1.0F) < delta
            && Math.abs((bb.maxY - bb.minY) / this.getHeight() - 1.0F) < delta;
        return sizeIsOk && boundingBoxIsOk;
    }

    @Override
    public boolean isActuallySneaking() {

        return this.isSneaking();
    }

    @Override
    public float getStandingEyeHeight(Pose poseIn, EntitySize sizeIn) {
        switch (poseIn) {

            case SWIMMING:
            case FALL_FLYING:
            case SPIN_ATTACK:
                return 0.4F;
            case CROUCHING:
                // Ð’ Ð½Ð¾Ð²Ñ‹Ñ… Ð²ÐµÑ€ÑÐ¸ÑÑ… Ð²Ñ‹ÑÐ¾Ñ‚Ð° Ð³Ð»Ð°Ð· Ð¿Ñ€Ð¸ ÑˆÐ¸Ñ„Ñ‚Ðµ 1.27
                return (this.isResizingAllowed() ? 1.27F : 1.54F);
            default:
                return this.eyeHeight;
        }
    }

    @Override
    public void setPose(Pose poseIn) {
        Pose oldPose = this.getPose();
        this.getDataWatcher()
            .updateObject(poseId, poseIn.ordinal());
        // resize on both sides right away, so the hitbox and the pose dependent eye height never lag a tick behind
        // on the server and disagree with what the client already renders
        if (oldPose != poseIn) {
            this.aqua$recalculateEyeHeight();
            this.recalculateSize();
        }
    }

    @Override
    public Pose getPose() {
        // Add null check to prevent NPE during initialization
        try {
            return Pose.values()[this.getDataWatcher()
                .getWatchableObjectInt(poseId)];
        } catch (Exception e) {
            // Return default pose if DataWatcher isn't ready yet
            return Pose.STANDING;
        }
    }

    @Override
    public boolean isPoseClear(Pose poseIn) {
        return this.worldObj.getCollidingBoundingBoxes(this, this.getBoundingBox(poseIn))
            .isEmpty();
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void preparePlayerToSpawn() {

        // need to overwrite whole method due to this being client exclusive
        this.yOffset = 1.62F;
        this.setPose(Pose.STANDING);
        super.preparePlayerToSpawn();
        this.setHealth(this.getMaxHealth());
        this.deathTime = 0;
    }

    @Unique
    private int aqua$spinAttackTicks;
    @Unique
    private int aqua$spinAttackGrace;
    @Unique
    private final Set<Integer> aqua$spinAttackHitTargets = new HashSet<>();

    @Override
    public void startSpinAttack(int ticks) {
        this.aqua$spinAttackTicks = ticks;
        this.aqua$spinAttackGrace = 3;
        this.aqua$spinAttackHitTargets.clear();
        this.setPose(Pose.SPIN_ATTACK);
        if (!this.worldObj.isRemote && NetworkHandler.INSTANCE != null) {
            EntityPlayer player = this.aqua$getPlayer();
            if (player instanceof EntityPlayerMP && ((EntityPlayerMP) player).playerNetServerHandler != null) {
                NetworkHandler.INSTANCE.sendTo(new PacketSpinAttack(true), (EntityPlayerMP) player);
            }
        }
    }

    @Override
    public void stopSpinAttack() {
        this.aqua$spinAttackTicks = 0;
        this.aqua$spinAttackGrace = 0;
        this.aqua$spinAttackHitTargets.clear();
        if (this.getPose() == Pose.SPIN_ATTACK) {
            this.aqua$updatePose();
        }
    }

    @Unique
    private void aqua$broadcastSpinStop() {
        if (!this.worldObj.isRemote && NetworkHandler.INSTANCE != null) {
            EntityPlayer player = this.aqua$getPlayer();
            if (player instanceof EntityPlayerMP && ((EntityPlayerMP) player).playerNetServerHandler != null) {
                NetworkHandler.INSTANCE.sendTo(new PacketSpinAttack(false), (EntityPlayerMP) player);
            }
        }
    }

    @Unique
    private void aqua$finishSpinAttack() {
        this.aqua$spinAttackTicks = 0;
        this.aqua$spinAttackGrace = 0;
        this.aqua$spinAttackHitTargets.clear();
        this.aqua$broadcastSpinStop();
    }

    @Override
    public boolean isSpinAttacking() {
        return this.aqua$spinAttackTicks > 0 || this.getPose() == Pose.SPIN_ATTACK;
    }

    @Unique
    @Inject(
        method = "onUpdate",
        at = @At(
            value = "INVOKE",
            target = "cpw/mods/fml/common/FMLCommonHandler.onPlayerPostTick(Lnet/minecraft/entity/player/EntityPlayer;)V",
            shift = At.Shift.BEFORE,
            remap = false))
    protected void aqua$onUpdate(CallbackInfo callbackInfo) {
        this.aqua$updateSwimAnimation();
        this.aqua$updateEyesInWaterPlayer();
        if (this.worldObj.isRemote && this.isSpinAttacking()) {
            for (int i = 0; i < 3; i++) {
                double px = this.posX + (this.rand.nextDouble() - 0.5D) * 1.2D;
                double py = this.boundingBox.minY + this.rand.nextDouble() * 0.8D;
                double pz = this.posZ + (this.rand.nextDouble() - 0.5D) * 1.2D;
                this.worldObj.spawnParticle(
                    this.isInWater() ? "bubble" : "splash",
                    px,
                    py,
                    pz,
                    -this.motionX * 0.2D,
                    -this.motionY * 0.2D,
                    -this.motionZ * 0.2D);
            }
        }
        if (this.aqua$spinAttackTicks > 0) {
            this.aqua$spinAttackTicks--;
            if (this.aqua$spinAttackGrace > 0) {
                this.aqua$spinAttackGrace--;
            }
            boolean endedNaturally = this.aqua$spinAttackTicks <= 0;
            if (endedNaturally) {
                this.aqua$spinAttackGrace = 0;
                this.aqua$spinAttackHitTargets.clear();
                this.aqua$broadcastSpinStop();
            }
            if (!this.worldObj.isRemote && !endedNaturally) {
                @SuppressWarnings("unchecked")
                List<Entity> hits = this.worldObj
                    .getEntitiesWithinAABBExcludingEntity(this, this.boundingBox.expand(0.5D, 0.5D, 0.5D));
                for (Entity entity : hits) {
                    if (entity instanceof EntityLivingBase target && target != this && target.isEntityAlive()) {
                        if (this.aqua$spinAttackHitTargets.add(target.getEntityId())) {
                            ((EntityPlayer) (Object) this).attackTargetEntityWithCurrentItem(target);
                            this.aqua$finishSpinAttack();
                            this.motionX *= -0.2D;
                            this.motionY *= -0.2D;
                            this.motionZ *= -0.2D;
                            this.velocityChanged = true;
                            break;
                        }
                    }
                }
            }
            if (this.aqua$spinAttackTicks > 0 && this.aqua$spinAttackGrace <= 0 && this.isCollidedHorizontally) {
                if (this.worldObj.isRemote) {
                    this.aqua$spinAttackTicks = 0;
                    this.aqua$spinAttackGrace = 0;
                    this.aqua$spinAttackHitTargets.clear();
                } else {
                    this.aqua$finishSpinAttack();
                }
            }
        }
    }

    @Unique
    @Inject(
        method = "onUpdate",
        at = @At(
            value = "INVOKE",
            target = "cpw/mods/fml/common/FMLCommonHandler.onPlayerPostTick(Lnet/minecraft/entity/player/EntityPlayer;)V",
            shift = At.Shift.AFTER,
            remap = false))
    protected void aqua$onUpdateSize(CallbackInfo callbackInfo) {
        // run after Forge event in case a mod still wants to do changes
        this.aqua$updatePose();
        this.aqua$updateEyeHeight();
    }

    @Unique
    protected void aqua$updatePose() {
        // Remote clients only read the server-synchronised pose from the DataWatcher.
        if (this.worldObj.isRemote && !this.aqua$isLocalClientPlayer()) {
            this.recalculateSize();
            return;
        }

        Pose currentPose = this.getPose();
        Pose finalPose = currentPose;
        boolean aqua$updatePose = false;

        if (this.getShouldBeDead()) {
            finalPose = Pose.DYING;
            aqua$updatePose = true;
        } else if (this.isPlayerSleeping()) {
            finalPose = Pose.SLEEPING;
            aqua$updatePose = true;
        } else if (this.aqua$spinAttackTicks > 0) {
            finalPose = Pose.SPIN_ATTACK;
            aqua$updatePose = true;
        } else if (this.isPoseClear(Pose.SWIMMING) || currentPose == Pose.SPIN_ATTACK) {
            Pose pose = currentPose == Pose.SPIN_ATTACK ? Pose.STANDING : currentPose;
            if (EFRIntegration.isElytraFlying(this.aqua$getPlayer())) {
                pose = Pose.FALL_FLYING;
            } else if (this.isForcingCrawling() || this.isSwimming()) {
                pose = Pose.SWIMMING;
            } else if (this.isActuallySneaking() && !this.capabilities.isFlying
                && (this.onGround || !this.isInWater())
                && !this.isOnLadder()) {
                    pose = Pose.CROUCHING;
                } else {
                    if (this.isPoseClear(Pose.STANDING)) {
                        pose = Pose.STANDING;
                    }
                }

            if (!this.noClip && !this.isRiding() && this.isResizingAllowed() && !this.isPoseClear(pose)) {
                if (this.isPoseClear(Pose.CROUCHING)) {
                    finalPose = Pose.CROUCHING;
                } else {
                    finalPose = ConfigHandler.MovementConfig.enableCrawling ? Pose.SWIMMING : Pose.STANDING;
                }
            } else {
                finalPose = pose;
            }
            aqua$updatePose = true;
        }

        if (aqua$updatePose) {
            this.setPose(finalPose);
        }

        // Only the local player stores posY at eye level with yOffset acting as the camera offset in 1.7.10.
        // EntityOtherPlayerMP gets raw feet coordinates from the server and keeps yOffset at 0, so shifting its
        // posY here made remote players drift upwards and fight the position interpolation every tick.
        if (this.worldObj.isRemote && this.aqua$isLocalClientPlayer()) {
            float targetYOffset = this.getPoseYOffset(this.getPose());
            if (this.yOffset != targetYOffset) {
                float diff = targetYOffset - this.yOffset;
                this.posY += diff;
                this.lastTickPosY += diff;
                this.prevPosY += diff;
                this.yOffset = targetYOffset;
            }
        }
    }

    @Override
    public float getPoseYOffset(Pose poseIn) {

        switch (poseIn) {
            case SWIMMING:
            case FALL_FLYING:
            case SPIN_ATTACK:
                return 0.4F; // Ð’Ñ‹ÑÐ¾Ñ‚Ð° ÐºÐ°Ð¼ÐµÑ€Ñ‹ Ð² 1.13+
            case CROUCHING:
                // Ð’Ñ‹ÑÐ¾Ñ‚Ð° ÐºÐ°Ð¼ÐµÑ€Ñ‹ Ð¿Ñ€Ð¸ ÑˆÐ¸Ñ„Ñ‚Ðµ Ð² 1.14+, Ð¸Ð½Ð°Ñ‡Ðµ Ð¾Ð±Ñ‹Ñ‡Ð½Ñ‹Ð¹ Ð²Ð°Ð½Ð¸Ð»ÑŒÐ½Ñ‹Ð¹
                // ÑˆÐ¸Ñ„Ñ‚
                return this.isResizingAllowed() ? 1.27F : 1.54F;
            case SLEEPING:
            case DYING:
                return 0.2F;
            default:
                return 1.62F;
        }
    }

    /**
     * EntityPlayerSP (and its subclass EntityClientPlayerMP) is the only player whose posY is the eye position; every
     * other player instance keeps posY at the feet. Checked through the mod's own interface so this stays loadable on
     * a dedicated server.
     */
    @Unique
    private boolean aqua$isLocalClientPlayer() {

        return this instanceof IPlayerSPSwimming;
    }

    @Unique
    private void aqua$updateEyeHeight() {

        if (this.eyeHeight != this.aqua$previousEyeHeight) {

            this.aqua$recalculateEyeHeight();
        }
    }

    protected AxisAlignedBB getBoundingBox(Pose pose) {
        EntitySize entitysize = this.getSize(pose);
        float f = entitysize.width / 2.0F;
        double minY = this.posY - (double) this.yOffset;
        return AxisAlignedBB.getBoundingBox(
            this.posX - (double) f,
            minY,
            this.posZ - (double) f,
            this.posX + (double) f,
            minY + (double) entitysize.height,
            this.posZ + (double) f);
    }

    @Override
    public boolean getShouldBeDead() {
        return this.deathTime > 0;
    }

    @Override
    public boolean isSwimming() {
        return !this.capabilities.isFlying && this.getFlag(6) && !EFRIntegration.isSpectator(this.aqua$getPlayer());
    }

    @Override
    public boolean isActuallySwimming() {

        boolean isFallFlying = this.getPose() == Pose.FALL_FLYING;
        return this.getPose() == Pose.SWIMMING || isFallFlying;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public boolean isVisuallySwimming() {

        return this.isActuallySwimming() && !this.isInWater();
    }

    @Override
    public void setSwimming(boolean flag) {

        this.setFlag(6, flag);
    }

    @Override
    public float getSwimAnimation(float partialTicks) {

        return MathHelperNew.lerp(partialTicks, this.aqua$lastSwimAnimation, this.aqua$swimAnimation);
    }

    @Unique
    private void aqua$updateSwimAnimation() {

        this.aqua$lastSwimAnimation = this.aqua$swimAnimation;
        if (this.isActuallySwimming()) {

            this.aqua$swimAnimation = Math.min(1.0F, this.aqua$swimAnimation + 0.09F);
        } else {

            this.aqua$swimAnimation = Math.max(0.0F, this.aqua$swimAnimation - 0.09F);
        }
    }

    @Unique
    @Inject(method = "moveEntityWithHeading", at = @At("HEAD"), cancellable = true)
    public void aqua$travel(float strafe, float forward, CallbackInfo callbackInfo) {
        // Leave land, flying and lava movement to vanilla; only override the water physics branch.
        if (this.capabilities.isFlying || !this.isInWater()) {
            return;
        }

        double d0 = this.posX;
        double d1 = this.posY;
        double d2 = this.posZ;

        if (this.isSwimming() && !this.isRiding()) {
            double d3 = this.getLookVec().yCoord;
            double d4 = d3 < -0.2 ? 0.085 : 0.06;
            int bx = MathHelper.floor_double(this.posX);
            int by = MathHelper.floor_double(this.boundingBox.minY + 1.0D - 0.1D);
            int bz = MathHelper.floor_double(this.posZ);
            if (d3 <= 0.0 || this.isJumping || this.aqua$isWaterAt(bx, by, bz)) {
                double d5 = this.motionY;
                this.motionY += (d3 - d5) * d4;
            }
        }

        if (this.isClientWorld()) {
            float f5 = this.isSprinting() ? 0.9F : 0.8F;
            float f6 = 0.02F;
            float f7 = 0.0F;
            if (f7 > 3.0F) {
                f7 = 3.0F;
            }

            if (!this.onGround) {
                f7 *= 0.5F;
            }

            if (f7 > 0.0F) {
                f5 += (0.54600006F - f5) * f7 / 3.0F;
                f6 += (this.getAIMoveSpeed() - f6) * f7 / 3.0F;
            }

            this.moveFlying(strafe, forward, f6);
            this.moveEntity(this.motionX, this.motionY, this.motionZ);
            if (this.isCollidedHorizontally && this.isOnLadder()) {
                this.motionY = 0.2;
            }

            this.motionX *= f5;
            this.motionY *= 0.8;
            this.motionZ *= f5;
            this.applyGravity();
            // Java Edition lets the player hop out of water by pressing against a ledge.
            // Use boundingBox.minY / maxY (actual feet / head Y on both EntityPlayerSP and EntityPlayerMP;
            // on EntityPlayerSP, posY is eye level, so posY + 0.4D was above the player's head).
            int ledgeX = MathHelper.floor_double(this.posX);
            int ledgeY = MathHelper.floor_double(this.boundingBox.maxY - 0.05D);
            int ledgeZ = MathHelper.floor_double(this.posZ);
            if (this.isCollidedHorizontally && this.aqua$isInRealWater()
                && !this.aqua$isWaterAt(ledgeX, ledgeY, ledgeZ)) {
                this.motionY = 0.3;
            }
            this.aqua$updateLimbSwing();
        }

        this.addMovementStat(this.posX - d0, this.posY - d1, this.posZ - d2);
        callbackInfo.cancel();
    }

    @Unique
    private boolean aqua$isWaterAt(int x, int y, int z) {
        Block block = this.worldObj.getBlock(x, y, z);
        return block.getMaterial() == Material.water || block instanceof BlockBubbleColumn
            || block instanceof IWaterCellBlock
            || FluidlogManager.isWaterlogged(this.worldObj, x, y, z);
    }

    @Unique
    private boolean aqua$isInRealWater() {
        int bx = MathHelper.floor_double(this.posX);
        int by = MathHelper.floor_double(this.boundingBox.minY + 0.4D);
        int bz = MathHelper.floor_double(this.posZ);
        return this.aqua$isWaterAt(bx, by, bz);
    }

    public void applyGravity() {
        if (!this.isSprinting()) {

            if (this.motionY <= 0.0 && Math.abs(this.motionY - 0.005) >= 0.003
                && Math.abs(this.motionY - 0.08 / 16.0) < 0.003) {

                this.motionY = -0.003;
            } else {

                this.motionY -= 0.08 / 16.0;
            }
        }
    }

    @Unique
    private void aqua$updateLimbSwing() {

        this.prevLimbSwingAmount = this.limbSwingAmount;
        double d5 = this.posX - this.prevPosX;
        double d7 = this.posZ - this.prevPosZ;
        double d9 = 0.0;
        float f10 = MathHelper.sqrt_double(d5 * d5 + d9 * d9 + d7 * d7) * 4.0F;

        if (f10 > 1.0F) {

            f10 = 1.0F;
        }

        this.limbSwingAmount += (f10 - this.limbSwingAmount) * 0.4F;
        this.limbSwing += this.limbSwingAmount;
    }

    @Shadow
    public abstract void addMovementStat(double p_71000_1_, double p_71000_3_, double p_71000_5_);

    @Unique
    @Inject(method = "onLivingUpdate", at = @At(value = "TAIL"))
    public void aqua$onLivingUpdate(CallbackInfo callbackInfo) {

        // disable bobbing view when swimming
        float f = 0.0F;
        if (this.onGround && !this.getShouldBeDead() && !this.isSwimming()) {

            f = Math.min(0.1F, MathHelper.sqrt_double(this.motionX * this.motionX + this.motionZ * this.motionZ));
        }

        this.cameraYaw = this.prevCameraYaw + (f - this.prevCameraYaw) * 0.4F;
        // no longer exists in 1.13+
        this.cameraPitch = 0.0F;

    }

    @Unique
    @Redirect(
        method = "sleepInBedAt",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;setSize(FF)V"))
    public void aqua$setSizeTrySleep(EntityPlayer player, float width, float height) {

        this.setPose(Pose.SLEEPING);
    }

    // removed wakeUpPlayer hook as it's not important and is conflicting with sponge forge (they're using overwrite for
    // that method)

    @Unique
    private EntityPlayer aqua$getPlayer() {

        return (EntityPlayer) (Object) this;
    }
}
