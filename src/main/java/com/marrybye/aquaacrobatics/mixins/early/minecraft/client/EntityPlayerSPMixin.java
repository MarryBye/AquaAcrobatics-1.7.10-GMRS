package com.marrybye.aquaacrobatics.mixins.early.minecraft.client;

import static net.minecraft.entity.SharedMonsterAttributes.movementSpeed;

import java.util.Objects;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.potion.Potion;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovementInput;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.marrybye.aquaacrobatics.client.entity.IPlayerSPSwimming;
import com.marrybye.aquaacrobatics.config.ConfigHandler;
import com.marrybye.aquaacrobatics.entity.Pose;
import com.marrybye.aquaacrobatics.entity.player.IPlayerResizeable;
import com.marrybye.aquaacrobatics.integration.efr.EFRIntegration;
import com.marrybye.aquaacrobatics.util.BlockPos;
import com.marrybye.aquaacrobatics.util.MovementInputStorage;
import com.marrybye.aquaacrobatics.util.math.AxisAlignedBBSpliterator;
import com.mojang.authlib.GameProfile;

@SuppressWarnings("unused")
@Mixin(EntityPlayerSP.class)
public abstract class EntityPlayerSPMixin extends AbstractClientPlayer implements IPlayerSPSwimming {

    @Unique
    private static Boolean aqua$betterSprintingLoaded;

    @Unique
    private static boolean aqua$isBetterSprintingLoaded() {
        Boolean loaded = aqua$betterSprintingLoaded;
        if (loaded == null) {
            loaded = cpw.mods.fml.common.Loader.isModLoaded("bettersprinting");
            aqua$betterSprintingLoaded = loaded;
        }
        return loaded;
    }

    @Shadow
    protected Minecraft mc;
    @Shadow
    protected int sprintToggleTimer;
    @Shadow
    public MovementInput movementInput;

    @Unique
    private final MovementInputStorage aqua$movementStorage = new MovementInputStorage();
    @Unique
    private boolean aqua$isCrouching;

    public EntityPlayerSPMixin(World worldIn, GameProfile playerProfile) {

        super(worldIn, playerProfile);
    }

    @Inject(method = "isSneaking", at = @At("HEAD"), cancellable = true)
    public void isSneaking(CallbackInfoReturnable<Boolean> callbackInfo) {

        // don't check this directly every time to prevent crash with random things mod caused by loop
        callbackInfo.setReturnValue(this.aqua$isCrouching);
    }

    @Override
    public boolean isActuallySneaking() {

        // switched with #isSneaking
        return this.movementInput != null && this.movementInput.sneak;
    }

    @Override
    public boolean isForcedDown() {

        if (this.capabilities.isFlying) return false;
        return ((IPlayerResizeable) this).isResizingAllowed()
            ? this.isSneaking() || ((IPlayerResizeable) this).isVisuallySwimming()
            : this.isActuallySneaking();
    }

    @Override
    public boolean isUsingSwimmingAnimation() {

        return this.isUsingSwimmingAnimation(this.movementInput.moveForward, this.movementInput.moveStrafe);
    }

    @Override
    public boolean isUsingSwimmingAnimation(float moveForward, float moveStrafe) {

        if (this.canSwim()) {

            return this.isMovingForward(moveForward, moveStrafe);
        }

        if (ConfigHandler.MovementConfig.sidewaysSprinting) {

            return moveForward >= 0.8F || Math.abs(moveStrafe) > 0.8F;
        }

        return moveForward >= 0.8F;
    }

    @Override
    public boolean canSwim() {

        return ((IPlayerResizeable) this).getEyesInWaterPlayer();
    }

    @Override
    public boolean isMovingForward(float moveForward, float moveStrafe) {

        if (moveForward > 1.0E-5F) {

            return true;
        } else if (ConfigHandler.MovementConfig.sidewaysSwimming) {

            return Math.abs(moveStrafe) > 1.0E-5F;
        }

        return false;
    }

    @Inject(method = "func_145771_j", at = @At("HEAD"), cancellable = true)
    protected void pushOutOfBlocks(double x, double y, double z, CallbackInfoReturnable<Boolean> callbackInfo) {

        if (ConfigHandler.playerBlockCollisions != ConfigHandler.PlayerBlockCollisions.EXACT) {

            return;
        }

        if (!this.noClip) {

            this.aqua$setPlayerOffsetMotion(x, z);
        }

        // return value is never used
        callbackInfo.setReturnValue(false);
    }

    @Unique
    private void aqua$setPlayerOffsetMotion(double x, double z) {

        int blockX = (int) Math.floor(x);
        int blockZ = (int) Math.floor(z);

        if (this.aqua$shouldBlockPushPlayer(blockX, blockZ)) {

            double d0 = x - blockX;
            double d1 = z - blockZ;
            ForgeDirection direction = null;
            double closest = Double.MAX_VALUE;

            ForgeDirection[] xzPlane = new ForgeDirection[] { ForgeDirection.WEST, ForgeDirection.EAST,
                ForgeDirection.NORTH, ForgeDirection.SOUTH };

            for (ForgeDirection dir : xzPlane) {
                boolean isX = dir.offsetX != 0;
                double d3 = isX ? d0 : d1;
                double d4 = (dir.offsetX + dir.offsetZ > 0) ? (1.0 - d3) : d3;

                int offsetX = blockX + dir.offsetX;
                int offsetZ = blockZ + dir.offsetZ;

                if (d4 < closest && !this.aqua$shouldBlockPushPlayer(offsetX, offsetZ)) {
                    closest = d4;
                    direction = dir;
                }
            }

            if (direction != null) {
                if (direction.offsetX != 0) {
                    this.motionX = 0.1 * direction.offsetX;
                } else {
                    this.motionZ = 0.1 * direction.offsetZ;
                }
            }
        }
    }

    @Unique
    private boolean aqua$shouldBlockPushPlayer(int x, int z) {

        double minY = this.boundingBox.minY;
        double maxY = this.boundingBox.maxY;
        AxisAlignedBB aabb = AxisAlignedBB.getBoundingBox(x, minY, z, x + 1.0, maxY, z + 1.0);

        // don't use IBlockState#causesSuffocation as it works differently in newer versions
        return !aqua$isAxisAlignedBBNotClear(this.worldObj, this, aabb.expand(-1.0E-7, -1.0E-7, -1.0E-7));
    }

    @Unique
    private boolean aqua$shouldBlockPushPlayer(BlockPos pos) {

        double minY = this.boundingBox.minY;
        double maxY = this.boundingBox.maxY;
        AxisAlignedBB aabb = AxisAlignedBB
            .getBoundingBox(pos.getX(), minY, pos.getZ(), pos.getX() + 1.0, maxY, pos.getZ() + 1.0);

        // don't use IBlockState#causesSuffocation as it works differently in newer versions
        return !aqua$isAxisAlignedBBNotClear(this.worldObj, this, aabb.expand(-1.0E-7, -1.0E-7, -1.0E-7));
    }

    @Unique
    private static boolean aqua$isAxisAlignedBBNotClear(World world, @Nullable Entity entity, AxisAlignedBB aabb) {
        return aqua$createAxisAlignedBBStream(world, entity, aabb).allMatch(Objects::isNull);
    }

    @Unique
    private static Stream<AxisAlignedBB> aqua$createAxisAlignedBBStream(World world, @Nullable Entity entity,
        AxisAlignedBB aabb) {

        return StreamSupport.stream(new AxisAlignedBBSpliterator(world, entity, aabb), false);
    }

    @Redirect(method = "func_145771_j", at = @At(value = "INVOKE", target = "java/lang/Math.round(F)I"))
    private int round(float a) {

        if (ConfigHandler.playerBlockCollisions == ConfigHandler.PlayerBlockCollisions.APPROXIMATE) {

            a -= 0.65;
        }

        // make the player be able to sneak under full cubes with their new height of 1.5 blocks
        return Math.round(a);
    }

    @Inject(method = "onLivingUpdate", at = @At("HEAD"))
    public void onLivingUpdatePre(CallbackInfo callbackInfo) {

        // Aqua owns the crouch eye height through Pose.CROUCHING/yOffset. Vanilla 1.7.10 also writes ySize = 0.2
        // while sneak is held, which lowers the local player's posY a second time and shifts the crouch bounding
        // box into the floor, breaking both pose clearance and the sneak slowdown. Keep ySize at zero.
        this.ySize = 0.0F;
        this.aqua$updateSprintToggleTimer();
        this.aqua$movementStorage.copyFrom(this.movementInput);
        this.aqua$movementStorage.isSprinting = this.isSprinting();
        this.aqua$movementStorage.isFlying = this.capabilities.isFlying;
    }

    @Redirect(
        method = "onLivingUpdate",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/client/entity/EntityPlayerSP;ySize:F",
            opcode = Opcodes.PUTFIELD))
    private void aqua$suppressVanillaSneakYSize(EntityPlayerSP player, float value) {
        // Pose.CROUCHING already carries the modern eye height; do not let vanilla apply its own ySize offset.
    }

    @Unique
    private void aqua$updateSprintToggleTimer() {

        // added in 1.13+, so do this for the actual field
        if (this.movementInput.sneak) {

            this.sprintToggleTimer = 0;
        }

        this.aqua$movementStorage.sprintToggleTimer = this.sprintToggleTimer;
        if (this.aqua$movementStorage.sprintToggleTimer > 0) {

            --this.aqua$movementStorage.sprintToggleTimer;
        }

        if (this.isUsingItem() && !this.isRiding()) {

            this.aqua$movementStorage.sprintToggleTimer = 0;
        }
    }

    @Inject(
        method = "onLivingUpdate",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/util/MovementInput;updatePlayerMoveState()V",
            shift = At.Shift.AFTER))
    public void onUpdateMovementInput(CallbackInfo ci) {
        // Refresh the crouching flag from the just-sampled raw sneak key before scaling movement. The vanilla
        // MovementInput already applied the 0.3 sneak factor when the raw key is held; using a flag from the previous
        // tick here made the first tick of Shift undo that factor (full speed for a tick) and the release tick apply
        // it twice.
        this.aqua$refreshCrouching();
        boolean isCrawling = ((IPlayerResizeable) this).getPose() == Pose.SWIMMING && !this.isInWater();

        if (isCrawling) {
            this.movementInput.jump = false;
        }

        if (!this.movementInput.sneak && this.isForcedDown()) {
            this.movementInput.moveStrafe = (float) ((double) this.movementInput.moveStrafe * 0.3);
            this.movementInput.moveForward = (float) ((double) this.movementInput.moveForward * 0.3);
        }

        if (this.movementInput.sneak && !this.isForcedDown()) {
            this.movementInput.moveStrafe = (float) ((double) this.movementInput.moveStrafe / 0.3);
            this.movementInput.moveForward = (float) ((double) this.movementInput.moveForward / 0.3);
        }
    }

    @Inject(method = "onLivingUpdate", at = @At(value = "TAIL"))
    public void onLivingUpdate(CallbackInfo callbackInfo) {

        this.aqua$refreshCrouching();
        // handle sprinting behaviour DEFENSIVELY!!!
        if (!aqua$isBetterSprintingLoaded()) { // && !inWater
            if (this.isSprinting() != this.aqua$movementStorage.isSprinting) {
                this.setSprinting(this.aqua$movementStorage.isSprinting);
            }
        } else {
            if (inWater) {
                this.setSprinting(this.aqua$movementStorage.isSprinting);
            }
        }
        if (!aqua$isBetterSprintingLoaded()) {
            boolean isSaturated = (float) this.getFoodStats()
                .getFoodLevel() > 6.0F || this.capabilities.allowFlying;

            this.aqua$startSprinting(isSaturated);
            this.aqua$stopSprinting(isSaturated);
        } else {
            if (inWater) {
                boolean isSaturated = (float) this.getFoodStats()
                    .getFoodLevel() > 6.0F || this.capabilities.allowFlying;

                this.aqua$startSprinting(isSaturated);
                this.aqua$stopSprinting(isSaturated);
            }
        }
        // handle misc movement
        this.aqua$handleWaterSneaking();
    }

    @Unique
    private void aqua$refreshCrouching() {
        this.aqua$isCrouching = this.aqua$isCrouching(!((IPlayerResizeable) this).isPoseClear(Pose.STANDING));
    }

    @Unique
    private boolean aqua$isCrouching(boolean cantStand) {
        if ((!this.aqua$movementStorage.isFlying || !cantStand) && EFRIntegration.getTicksElytraFlying(this) <= 4) {
            if (!((IPlayerResizeable) this).isSwimming() && (this.onGround || !this.isInWater())) {

                if (!this.isOnLadder() && (((IPlayerResizeable) this).isPoseClear(Pose.CROUCHING) || this.noClip)) {

                    return this.movementInput.sneak
                        || ((IPlayerResizeable) this).isResizingAllowed() && !this.isPlayerSleeping() && cantStand;
                }
            }
        }

        return false;
    }

    @Unique
    private void aqua$startSprinting(boolean isSaturated) {

        boolean wasSneaking = this.aqua$movementStorage.sneak;
        boolean wasSwimming = this
            .isUsingSwimmingAnimation(this.aqua$movementStorage.moveForward, this.aqua$movementStorage.moveStrafe);
        boolean isSprintingEnvironment = this.onGround || this.canSwim() || this.aqua$movementStorage.isFlying;
        if (isSprintingEnvironment && !wasSneaking
            && !wasSwimming
            && this.isUsingSwimmingAnimation()
            && !this.isSprinting()
            && !this.isUsingItem()
            && isSaturated
            && !this.isPotionActive(Potion.blindness)) {

            if (this.aqua$movementStorage.sprintToggleTimer <= 0
                && !this.mc.gameSettings.keyBindSprint.getIsKeyPressed()) {

                this.sprintToggleTimer = ConfigHandler.MovementConfig.noDoubleTapSprinting ? 0 : 7;
            } else {

                this.setSprinting(true);
            }
        }

        if (!this.isSprinting() && (!this.isInWater() || this.canSwim())
            && this.isUsingSwimmingAnimation()
            && !this.isUsingItem()
            && isSaturated
            && !this.isPotionActive(Potion.blindness)
            && this.mc.gameSettings.keyBindSprint.getIsKeyPressed()) {

            this.setSprinting(true);
        }
    }

    @Unique
    private void aqua$stopSprinting(boolean isSaturated) {
        if (this.isSprinting()) {
            boolean sidewaysSprinting = ConfigHandler.MovementConfig.sidewaysSprinting
                && Math.abs(this.movementInput.moveStrafe) >= 0.8F;
            boolean moving = this.isMovingForward(this.movementInput.moveForward, this.movementInput.moveStrafe)
                || sidewaysSprinting;
            boolean isNotMoving = !moving || !isSaturated;
            boolean movingFastOnGround = this.movementInput.moveForward >= 0.8F || sidewaysSprinting;
            boolean shouldStop = isNotMoving || this.isCollidedHorizontally
                || this.isUsingItem()
                || this.isRiding()
                || this.isPotionActive(Potion.blindness)
                || (this.onGround && (!movingFastOnGround || this.movementInput.sneak));
            // don't stop sprint flying when breaching water surface
            boolean hasCollided = shouldStop
                || this.isInWater() && !this.canSwim() && !this.aqua$movementStorage.isFlying;
            if (((IPlayerResizeable) this).isSwimming()) {
                if (!this.movementInput.sneak && isNotMoving || !this.isInWater()) {
                    this.setSprinting(false);
                }
            } else if (hasCollided) {
                this.setSprinting(false);
            }
        }
    }

    @Unique
    private void aqua$handleWaterSneaking() {

        // needs to be handled on the client since the server doesn't receive actual sneak state while in water
        if (this.isInWater() && this.movementInput.sneak && !this.capabilities.isFlying) {

            this.aqua$handleSneakWater();
        }
    }

    @Unique
    protected void aqua$handleSneakWater() {

        this.motionY -= 0.03999999910593033 * this.getEntityAttribute(movementSpeed)
            .getAttributeValue();
    }
}
