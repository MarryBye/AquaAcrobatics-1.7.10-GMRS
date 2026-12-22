package com.marrybye.oceansandcaves.mixins.early.minecraft;

import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.marrybye.oceansandcaves.common.entity.SwimSync;

/**
 * Smooth squid. The vanilla client moves a squid by its speed and pulls it to the last position of the server at the
 * same time; 26.4 only does the latter. The vanilla class does not override the added methods.
 */
@Mixin(EntitySquid.class)
public abstract class EntitySquidMixin extends EntityWaterMob implements SwimSync.Swimmer {

    @Unique
    private SwimSync aqua$swimSync;

    private EntitySquidMixin(World world) {
        super(world);
    }

    @Override
    public SwimSync aqua$getSwimSync() {
        if (this.aqua$swimSync == null) this.aqua$swimSync = new SwimSync(this);
        return this.aqua$swimSync;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        this.aqua$getSwimSync()
            .tick();
    }

    @Override
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int steps) {
        if (!this.aqua$getSwimSync()
            .ignoresTracker()) super.setPositionAndRotation2(x, y, z, yaw, pitch, steps);
    }

    @Inject(method = "moveEntityWithHeading", at = @At("HEAD"), cancellable = true)
    private void aqua$followServer(float strafe, float forward, CallbackInfo info) {
        if (this.aqua$getSwimSync()
            .ignoresTracker()) info.cancel();
    }
}
