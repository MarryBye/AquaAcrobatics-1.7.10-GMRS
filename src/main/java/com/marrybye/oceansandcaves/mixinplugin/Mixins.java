package com.marrybye.oceansandcaves.mixinplugin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import com.marrybye.oceansandcaves.core.OceansAndCavesCore;

import cpw.mods.fml.relauncher.FMLLaunchHandler;

public enum Mixins {

    Vanilla_BOTH(new Builder().addTargetedMod(TargetedMod.VANILLA)
        .setSide(Side.BOTH)
        .addMixinClasses(
            "minecraft.EntityBoatMixin",
            "minecraft.EntityFishHookMixin",
            "minecraft.MapDataMixin",
            "minecraft.SpawnerAnimalsMixin",
            "minecraft.EntityPlayerMixin",
            "minecraft.EntityPlayerMPMixin",
            "minecraft.EntityMixin",
            "minecraft.EntityLivingBaseMixin",
            "minecraft.EntityThrowableMixin",
            "minecraft.EntityZombieMixin",
            "minecraft.EntitySquidMixin",
            "minecraft.WorldServerMixin",
            "minecraft.BiomeMixin",
            "minecraft.BlockLiquidMixin",
            "minecraft.BlockSpongeMixin",
            "minecraft.BlockDynamicLiquidMixin",
            "minecraft.BlockFarmlandMixin",
            "minecraft.ItemBucketMixin",
            "minecraft.WorldMixin",
            "minecraft.ChunkMixin",
            "minecraft.WorldGenLiquidsMixin",
            "minecraft.WorldChunkManagerMixin",
            "minecraft.accessor.ItemInvoker",
            "minecraft.accessor.EntitySkeletonAccessor",
            "minecraft.accessor.ChunkCacheAccessor")),
    Vanilla_CLIENT(new Builder().addTargetedMod(TargetedMod.VANILLA)
        .setSide(Side.CLIENT)
        .addMixinClasses(
            "minecraft.client.EntityPlayerSPMixin",
            "minecraft.client.ChunkClientMixin",
            "minecraft.client.EntityClientPlayerMPMixin",
            "minecraft.client.EntityRendererMixin",
            "minecraft.client.ItemRendererMixin",
            "minecraft.client.ModelBipedMixin",
            "minecraft.client.RenderBoatMixin",
            "minecraft.client.RenderMixin",
            "minecraft.client.RenderPlayerMixin",
            "minecraft.client.EntityOtherPlayerMPMixin",
            "minecraft.client.PlayerControllerMPMixin",
            "minecraft.client.RenderBlocksMixin",
            "minecraft.client.BlockFluidlogRenderMixin",
            "minecraft.client.ActiveRenderInfoMixin",
            "minecraft.client.BlockLiquidClientMixin",
            "minecraft.client.FluidMixin",
            "minecraft.client.TessellatorMixin",
            "minecraft.client.RenderGlobalMixin",
            "minecraft.accessor.MinecraftAccessor")),

    EntityItem(new Builder().addTargetedMod(TargetedMod.VANILLA)
        .addExcludedMod(TargetedMod.ITEMPHYSIC)
        .setSide(Side.BOTH)
        .addMixinClasses("minecraft.EntityItemMixin")),

    AngelicaWater(new Builder().addTargetedMod(TargetedMod.ANGELICA)
        .setSide(Side.CLIENT)
        .addMixinClasses("angelica.BiomeVertexBlenderMixin")),

    BlockGrass(new Builder().addTargetedMod(TargetedMod.VANILLA)
        .addExcludedMod(TargetedMod.HODGEPODGE)
        .setSide(Side.BOTH)
        .addMixinClasses("minecraft.BlockGrassMixin", "minecraft.BlockMyceliumMixin")),

    Reed(new Builder().addTargetedMod(TargetedMod.VANILLA)
        .setSide(Side.BOTH)
        .addMixinClasses("minecraft.BlockReedMixin"))

    ;

    private final List<String> mixinClasses;
    private final Side side;
    private final List<TargetedMod> targetedMods;
    private final List<TargetedMod> excludedMods;

    Mixins(Builder builder) {
        this.mixinClasses = builder.mixinClasses;
        this.side = builder.side;
        this.targetedMods = builder.targetedMods;
        this.excludedMods = builder.excludedMods;
        if (this.targetedMods.isEmpty()) {
            throw new RuntimeException("No targeted mods specified for " + this.name());
        }
    }

    public static List<String> getEarlyMixins(Set<String> loadedCoreMods) {
        final List<String> mixins = new ArrayList<>();
        final List<String> notLoading = new ArrayList<>();
        for (Mixins mixin : Mixins.values()) {
            if (mixin.shouldLoad(loadedCoreMods, Collections.emptySet())) {
                mixins.addAll(mixin.mixinClasses);
            } else {
                notLoading.addAll(mixin.mixinClasses);
            }
        }
        OceansAndCavesCore.LOGGER.info("Not loading the following EARLY mixins: {}", notLoading);
        return mixins;
    }

    private boolean shouldLoadSide() {
        return side == Side.BOTH || (side == Side.SERVER && FMLLaunchHandler.side()
            .isServer())
            || (side == Side.CLIENT && FMLLaunchHandler.side()
                .isClient());
    }

    private boolean allModsLoaded(List<TargetedMod> targetedMods, Set<String> loadedCoreMods, Set<String> loadedMods) {
        if (targetedMods.isEmpty()) return false;

        for (TargetedMod target : targetedMods) {
            if (target == TargetedMod.VANILLA) continue;

            // Check coremod first
            if (!loadedCoreMods.isEmpty() && target.coreModClasses.length > 0) {
                boolean found = false;
                for (String coreMod : target.coreModClasses) {
                    if (loadedCoreMods.contains(coreMod)) {
                        found = true;
                        break;
                    }
                }
                if (!found) return false;
            } else if (!loadedMods.isEmpty() && target.modId != null && !loadedMods.contains(target.modId)) {
                return false;
            }
        }

        return true;
    }

    private boolean noModsLoaded(List<TargetedMod> targetedMods, Set<String> loadedCoreMods, Set<String> loadedMods) {
        if (targetedMods.isEmpty()) return true;

        for (TargetedMod target : targetedMods) {
            if (target == TargetedMod.VANILLA) continue;

            // Check coremod first
            if (!loadedCoreMods.isEmpty()) {
                for (String coreMod : target.coreModClasses) {
                    if (loadedCoreMods.contains(coreMod)) return false;
                }
            }
            if (!loadedMods.isEmpty() && target.modId != null && loadedMods.contains(target.modId)) return false;
        }

        return true;
    }

    private boolean shouldLoad(Set<String> loadedCoreMods, Set<String> loadedMods) {
        return shouldLoadSide() && allModsLoaded(targetedMods, loadedCoreMods, loadedMods)
            && noModsLoaded(excludedMods, loadedCoreMods, loadedMods);
    }

    private static class Builder {

        private final List<String> mixinClasses = new ArrayList<>();
        private Side side = Side.BOTH;
        private final List<TargetedMod> targetedMods = new ArrayList<>();
        private final List<TargetedMod> excludedMods = new ArrayList<>();

        public Builder addMixinClasses(String... mixinClasses) {
            this.mixinClasses.addAll(Arrays.asList(mixinClasses));
            return this;
        }

        public Builder setSide(Side side) {
            this.side = side;
            return this;
        }

        public Builder addTargetedMod(TargetedMod mod) {
            this.targetedMods.add(mod);
            return this;
        }

        public Builder addExcludedMod(TargetedMod mod) {
            this.excludedMods.add(mod);
            return this;
        }
    }

    private enum Side {
        BOTH,
        CLIENT,
        SERVER
    }
}
