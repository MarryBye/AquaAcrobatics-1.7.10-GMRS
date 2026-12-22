package com.marrybye.oceansandcaves.mixins.early.minecraft;

import net.minecraft.world.World;
import net.minecraft.world.storage.MapData;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.marrybye.oceansandcaves.config.ConfigHandler;

/**
 * Vanilla shows a player outside the map as a dot without a direction and drops it far away. Here the player stays on
 * the edge as a pointer that turns with them: they are back on the map once they walk where it points inwards.
 */
@Mixin(MapData.class)
public abstract class MapDataMixin {

    /** Red pointer of map_icons.png, unused by vanilla, so it differs from the white one inside the map. */
    @Unique
    private static final byte AQUA$OFF_MAP_ICON = 2;

    @Shadow
    public int xCenter;
    @Shadow
    public int zCenter;
    @Shadow
    public byte scale;

    @Inject(
        method = "func_82567_a(ILnet/minecraft/world/World;Ljava/lang/String;DDD)V",
        at = @At("HEAD"),
        cancellable = true)
    private void aqua$pointFromOutside(int icon, World world, String name, double x, double z, double yaw,
        CallbackInfo ci) {
        if (icon != 0 || !ConfigHandler.OceanConfig.offMapPlayerPointer) return;
        double offsetX = (x - this.xCenter) / (1 << this.scale);
        double offsetZ = (z - this.zCenter) / (1 << this.scale);
        if (Math.abs(offsetX) <= 63.0D && Math.abs(offsetZ) <= 63.0D) return;
        byte rotation;
        if (world.provider.shouldMapSpin(name, x, z, yaw)) {
            int time = (int) (world.getWorldInfo()
                .getWorldTime() / 10L);
            rotation = (byte) (time * time * 34187121 + time * 121 >> 15 & 15);
        } else {
            rotation = (byte) (Math.round(yaw * 16.0D / 360.0D) & 15);
        }
        MapData data = (MapData) (Object) this;
        data.playersVisibleOnMap
            .put(name, data.new MapCoord(AQUA$OFF_MAP_ICON, aqua$onEdge(offsetX), aqua$onEdge(offsetZ), rotation));
        ci.cancel();
    }

    @Unique
    private static byte aqua$onEdge(double offset) {
        return (byte) Math.round(Math.max(-62.0D, Math.min(62.0D, offset)) * 2.0D);
    }
}
