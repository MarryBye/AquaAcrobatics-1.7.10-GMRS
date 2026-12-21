package com.marrybye.aquaacrobatics.mixins.early.minecraft;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.marrybye.aquaacrobatics.common.block.IWaterCellBlock;
import com.marrybye.aquaacrobatics.common.fluid.FluidlogManager;
import com.marrybye.aquaacrobatics.config.ConfigHandler;
import com.marrybye.aquaacrobatics.integration.IntegrationManager;
import com.marrybye.aquaacrobatics.integration.ae2.AE2Integration;

/**
 * Allows items to float like post-1.13.
 */
@Mixin(EntityItem.class)
public abstract class EntityItemMixin extends Entity {

    public EntityItemMixin(World p_i1582_1_) {
        super(p_i1582_1_);
    }

    @Unique
    private void aqua$applyFloatMotion() {
        if (this.motionY < (double) 0.06F) {
            this.motionY += (double) 5.0E-4F;
        }
        this.motionX *= 0.99F;
        this.motionZ *= 0.99F;
    }

    @Unique
    private boolean aqua$shouldBeBuoyant() {
        if (!ConfigHandler.MiscellaneousConfig.floatingItems) return false;
        if (IntegrationManager.isAE2Enabled() && AE2Integration.isGrowingCrystal((EntityItem) (Object) this))
            return false;
        return true;
    }

    /**
     * Runs right after the vanilla {@code motionY -= 0.04} assignment. Undo the gravity subtraction before applying
     * the buoyancy motion so a floating item keeps its upward momentum instead of having it zeroed out.
     */
    @Inject(
        method = "onUpdate",
        at = @At(
            value = "FIELD",
            target = "net/minecraft/entity/item/EntityItem.motionY:D",
            opcode = Opcodes.PUTFIELD,
            ordinal = 0,
            shift = At.Shift.AFTER))
    private void aqua$applyFloatMotionIfInWater(CallbackInfo ci) {
        if (!aqua$shouldBeBuoyant()) return;
        double originalMotionY = this.motionY + 0.03999999910593033D;
        double eyePosition = this.posY + (double) this.getEyeHeight();
        int bx = MathHelper.floor_double(this.posX);
        int by = MathHelper.floor_double(eyePosition);
        int bz = MathHelper.floor_double(this.posZ);
        Block state = this.worldObj.getBlock(bx, by, bz);
        int level = -1;
        if (state instanceof BlockLiquid) {
            if (state.getMaterial() == Material.water) {
                level = this.worldObj.getBlockMetadata(bx, by, bz);
            }
        } else if (state instanceof IWaterCellBlock && state.getMaterial() == Material.water) {
            level = 0;
        } else if (FluidlogManager.isWaterlogged(this.worldObj, bx, by, bz)) {
            level = FluidlogManager.getWaterLevel(this.worldObj, bx, by, bz);
        }
        if (level < 0) return;
        float surfaceY = by + (1.0F - BlockLiquid.getLiquidHeightPercent(level));
        if (eyePosition < surfaceY - 1.0F / 9.0F) {
            this.motionY = originalMotionY;
            aqua$applyFloatMotion();
        }
    }
}
