package com.marrybye.aquaacrobatics.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;

import com.marrybye.aquaacrobatics.AquaAcrobatics;
import com.marrybye.aquaacrobatics.biome.BiomeWaterFogColors;
import com.marrybye.aquaacrobatics.client.handler.FogHandler;
import com.marrybye.aquaacrobatics.common.fluid.FluidlogManager;
import com.marrybye.aquaacrobatics.config.ConfigHandler;
import com.marrybye.aquaacrobatics.config.ConfigHandler.PlayerBlockCollisions;
import com.marrybye.mbui.api.MbConfigCategory;
import com.marrybye.mbui.api.MbConfigScreenBuilder;
import com.marrybye.mbui.api.MbConfigScreenProvider;
import com.marrybye.mbui.ui.UiIcons;

public class AquaConfigProvider implements MbConfigScreenProvider {

    private boolean appliedNewWaterColors;
    private boolean appliedBrighterWater;
    private boolean appliedFluidlogRender;
    private boolean appliedFluidlogEnabled;
    private String[] appliedCustomBiomeWaterColors = new String[0];
    private String[] appliedFluidlogExtraBlocks = new String[0];

    @Override
    public String getModId() {
        return AquaAcrobatics.MODID;
    }

    @Override
    public String getTitleKey() {
        return "config.aquaacrobatics.title";
    }

    @Override
    public void build(MbConfigScreenBuilder builder) {
        appliedNewWaterColors = ConfigHandler.BlocksConfig.newWaterColors;
        appliedBrighterWater = ConfigHandler.BlocksConfig.brighterWater;
        appliedFluidlogRender = ConfigHandler.FluidlogConfig.renderWater;
        appliedFluidlogEnabled = ConfigHandler.FluidlogConfig.enabled;
        appliedCustomBiomeWaterColors = java.util.Arrays.copyOf(
            ConfigHandler.MiscellaneousConfig.customBiomeWaterColors,
            ConfigHandler.MiscellaneousConfig.customBiomeWaterColors.length);
        appliedFluidlogExtraBlocks = java.util.Arrays
            .copyOf(ConfigHandler.FluidlogConfig.extraBlocks, ConfigHandler.FluidlogConfig.extraBlocks.length);
        MbConfigCategory general = builder.category("general", "config.aquaacrobatics.category.general", UiIcons.BOOK);
        builder.enumCycle(
            general,
            "config.aquaacrobatics.playerBlockCollisions",
            "config.aquaacrobatics.playerBlockCollisions.tooltip",
            () -> ConfigHandler.playerBlockCollisions,
            value -> ConfigHandler.playerBlockCollisions = value,
            PlayerBlockCollisions.APPROXIMATE,
            PlayerBlockCollisions.values());
        builder.bool(
            general,
            "config.aquaacrobatics.enableDebugLogging",
            "config.aquaacrobatics.enableDebugLogging.tooltip",
            () -> ConfigHandler.enableDebugLogging,
            value -> ConfigHandler.enableDebugLogging = value,
            false);

        MbConfigCategory movement = builder
            .category("movement", "config.aquaacrobatics.category.movement", UiIcons.FEATHER);
        builder.bool(
            movement,
            "config.aquaacrobatics.noDoubleTapSprinting",
            "config.aquaacrobatics.noDoubleTapSprinting.tooltip",
            () -> ConfigHandler.MovementConfig.noDoubleTapSprinting,
            value -> ConfigHandler.MovementConfig.noDoubleTapSprinting = value,
            false);
        builder.bool(
            movement,
            "config.aquaacrobatics.sidewaysSprinting",
            "config.aquaacrobatics.sidewaysSprinting.tooltip",
            () -> ConfigHandler.MovementConfig.sidewaysSprinting,
            value -> ConfigHandler.MovementConfig.sidewaysSprinting = value,
            false);
        builder.bool(
            movement,
            "config.aquaacrobatics.sidewaysSwimming",
            "config.aquaacrobatics.sidewaysSwimming.tooltip",
            () -> ConfigHandler.MovementConfig.sidewaysSwimming,
            value -> ConfigHandler.MovementConfig.sidewaysSwimming = value,
            false);
        builder.bool(
            movement,
            "config.aquaacrobatics.enableCrawling",
            "config.aquaacrobatics.enableCrawling.tooltip",
            () -> ConfigHandler.MovementConfig.enableCrawling,
            value -> ConfigHandler.MovementConfig.enableCrawling = value,
            true);
        builder.bool(
            movement,
            "config.aquaacrobatics.enableToggleCrawling",
            "config.aquaacrobatics.enableToggleCrawling.tooltip",
            () -> ConfigHandler.MovementConfig.enableToggleCrawling,
            value -> ConfigHandler.MovementConfig.enableToggleCrawling = value,
            true);
        builder.bool(
            movement,
            "config.aquaacrobatics.holdToCrawl",
            "config.aquaacrobatics.holdToCrawl.tooltip",
            () -> ConfigHandler.MovementConfig.holdToCrawl,
            value -> ConfigHandler.MovementConfig.holdToCrawl = value,
            false);
        builder.bool(
            movement,
            "config.aquaacrobatics.newProjectileBehavior",
            "config.aquaacrobatics.newProjectileBehavior.tooltip",
            () -> ConfigHandler.MovementConfig.newProjectileBehavior,
            value -> ConfigHandler.MovementConfig.newProjectileBehavior = value,
            false);
        builder.bool(
            movement,
            "config.aquaacrobatics.newClimbingBehavior",
            "config.aquaacrobatics.newClimbingBehavior.tooltip",
            () -> ConfigHandler.MovementConfig.newClimbingBehavior,
            value -> ConfigHandler.MovementConfig.newClimbingBehavior = value,
            false);
        builder.bool(
            movement,
            "config.aquaacrobatics.effectsWhileCrawling",
            "config.aquaacrobatics.effectsWhileCrawling.tooltip",
            () -> ConfigHandler.MovementConfig.effectsWhileCrawling,
            value -> ConfigHandler.MovementConfig.effectsWhileCrawling = value,
            true);

        MbConfigCategory water = builder
            .category("water", "config.aquaacrobatics.category.water", UiIcons.BUCKET_WATER);
        builder.bool(
            water,
            "config.aquaacrobatics.brighterWater",
            "config.aquaacrobatics.brighterWater.tooltip",
            () -> ConfigHandler.BlocksConfig.brighterWater,
            value -> ConfigHandler.BlocksConfig.brighterWater = value,
            true);
        builder.bool(
            water,
            "config.aquaacrobatics.newWaterColors",
            "config.aquaacrobatics.newWaterColors.tooltip",
            () -> ConfigHandler.BlocksConfig.newWaterColors,
            value -> ConfigHandler.BlocksConfig.newWaterColors = value,
            true);
        builder.bool(
            water,
            "config.aquaacrobatics.newWaterFog",
            "config.aquaacrobatics.newWaterFog.tooltip",
            () -> ConfigHandler.BlocksConfig.newWaterFog,
            value -> ConfigHandler.BlocksConfig.newWaterFog = value,
            true);

        MbConfigCategory misc = builder.category("misc", "config.aquaacrobatics.category.misc", UiIcons.PAPER);
        builder.bool(
            misc,
            "config.aquaacrobatics.slowAirReplenish",
            "config.aquaacrobatics.slowAirReplenish.tooltip",
            () -> ConfigHandler.MiscellaneousConfig.slowAirReplenish,
            value -> ConfigHandler.MiscellaneousConfig.slowAirReplenish = value,
            true);
        builder.bool(
            misc,
            "config.aquaacrobatics.eatingAnimation",
            "config.aquaacrobatics.eatingAnimation.tooltip",
            () -> ConfigHandler.MiscellaneousConfig.eatingAnimation,
            value -> ConfigHandler.MiscellaneousConfig.eatingAnimation = value,
            true);
        builder.bool(
            misc,
            "config.aquaacrobatics.bubbleColumns",
            "config.aquaacrobatics.bubbleColumns.tooltip",
            () -> ConfigHandler.MiscellaneousConfig.bubbleColumns,
            value -> ConfigHandler.MiscellaneousConfig.bubbleColumns = value,
            true);
        builder.bool(
            misc,
            "config.aquaacrobatics.floatingItems",
            "config.aquaacrobatics.floatingItems.tooltip",
            () -> ConfigHandler.MiscellaneousConfig.floatingItems,
            value -> ConfigHandler.MiscellaneousConfig.floatingItems = value,
            true);
        builder.string(
            misc,
            "config.aquaacrobatics.customBiomeWaterColors",
            "config.aquaacrobatics.customBiomeWaterColors.tooltip",
            () -> join(ConfigHandler.MiscellaneousConfig.customBiomeWaterColors),
            value -> ConfigHandler.MiscellaneousConfig.customBiomeWaterColors = split(value),
            "");
        builder.string(
            misc,
            "config.aquaacrobatics.providerFogBlacklist",
            "config.aquaacrobatics.providerFogBlacklist.tooltip",
            () -> join(ConfigHandler.MiscellaneousConfig.providerFogBlacklist),
            value -> ConfigHandler.MiscellaneousConfig.providerFogBlacklist = split(value),
            "thebetweenlands.common.world.WorldProviderBetweenlands");
        builder.integer(
            misc,
            "config.aquaacrobatics.boatId",
            "config.aquaacrobatics.boatId.tooltip",
            () -> ConfigHandler.MiscellaneousConfig.BoatId,
            value -> ConfigHandler.MiscellaneousConfig.BoatId = value,
            29,
            0,
            31);
        builder.integer(
            misc,
            "config.aquaacrobatics.poseId",
            "config.aquaacrobatics.poseId.tooltip",
            () -> ConfigHandler.MiscellaneousConfig.poseId,
            value -> ConfigHandler.MiscellaneousConfig.poseId = value,
            30,
            0,
            31);
        builder.integer(
            misc,
            "config.aquaacrobatics.crawlingId",
            "config.aquaacrobatics.crawlingId.tooltip",
            () -> ConfigHandler.MiscellaneousConfig.CrawlingId,
            value -> ConfigHandler.MiscellaneousConfig.CrawlingId = value,
            31,
            0,
            31);

        MbConfigCategory ocean = builder
            .category("ocean", "config.aquaacrobatics.category.ocean", UiIcons.BUCKET_WATER);
        builder.bool(
            ocean,
            "config.aquaacrobatics.generateOceans",
            "config.aquaacrobatics.generateOceans.tooltip",
            () -> ConfigHandler.OceanConfig.generateOceans,
            value -> ConfigHandler.OceanConfig.generateOceans = value,
            true);
        builder.bool(
            ocean,
            "config.aquaacrobatics.generateCoral",
            "config.aquaacrobatics.generateCoral.tooltip",
            () -> ConfigHandler.OceanConfig.generateCoral,
            value -> ConfigHandler.OceanConfig.generateCoral = value,
            true);
        builder.bool(
            ocean,
            "config.aquaacrobatics.generateKelp",
            "config.aquaacrobatics.generateKelp.tooltip",
            () -> ConfigHandler.OceanConfig.generateKelp,
            value -> ConfigHandler.OceanConfig.generateKelp = value,
            true);
        builder.bool(
            ocean,
            "config.aquaacrobatics.generateSeagrass",
            "config.aquaacrobatics.generateSeagrass.tooltip",
            () -> ConfigHandler.OceanConfig.generateSeagrass,
            value -> ConfigHandler.OceanConfig.generateSeagrass = value,
            true);
        builder.bool(
            ocean,
            "config.aquaacrobatics.generateMonuments",
            "config.aquaacrobatics.generateMonuments.tooltip",
            () -> ConfigHandler.OceanConfig.generateMonuments,
            value -> ConfigHandler.OceanConfig.generateMonuments = value,
            true);
        builder.bool(
            ocean,
            "config.aquaacrobatics.generateOceanRuins",
            "config.aquaacrobatics.generateOceanRuins.tooltip",
            () -> ConfigHandler.OceanConfig.generateOceanRuins,
            value -> ConfigHandler.OceanConfig.generateOceanRuins = value,
            true);
        builder.bool(
            ocean,
            "config.aquaacrobatics.generateMangroveSwamps",
            "config.aquaacrobatics.generateMangroveSwamps.tooltip",
            () -> ConfigHandler.OceanConfig.generateMangroveSwamps,
            value -> ConfigHandler.OceanConfig.generateMangroveSwamps = value,
            true);
        builder.bool(
            ocean,
            "config.aquaacrobatics.spawnFish",
            "config.aquaacrobatics.spawnFish.tooltip",
            () -> ConfigHandler.OceanConfig.spawnFish,
            value -> ConfigHandler.OceanConfig.spawnFish = value,
            true);
        builder.bool(
            ocean,
            "config.aquaacrobatics.spawnDrowned",
            "config.aquaacrobatics.spawnDrowned.tooltip",
            () -> ConfigHandler.OceanConfig.spawnDrowned,
            value -> ConfigHandler.OceanConfig.spawnDrowned = value,
            true);
        builder.bool(
            ocean,
            "config.aquaacrobatics.spawnGuardians",
            "config.aquaacrobatics.spawnGuardians.tooltip",
            () -> ConfigHandler.OceanConfig.spawnGuardians,
            value -> ConfigHandler.OceanConfig.spawnGuardians = value,
            true);
        builder.bool(
            ocean,
            "config.aquaacrobatics.enableTrident",
            "config.aquaacrobatics.enableTrident.tooltip",
            () -> ConfigHandler.OceanConfig.enableTrident,
            value -> ConfigHandler.OceanConfig.enableTrident = value,
            true);
        builder.bool(
            ocean,
            "config.aquaacrobatics.enableConduit",
            "config.aquaacrobatics.enableConduit.tooltip",
            () -> ConfigHandler.OceanConfig.enableConduit,
            value -> ConfigHandler.OceanConfig.enableConduit = value,
            true);
        builder.bool(
            ocean,
            "config.aquaacrobatics.enableMagmaBlock",
            "config.aquaacrobatics.enableMagmaBlock.tooltip",
            () -> ConfigHandler.OceanConfig.enableMagmaBlock,
            value -> ConfigHandler.OceanConfig.enableMagmaBlock = value,
            true);
        builder.bool(
            ocean,
            "config.aquaacrobatics.generateUnderwaterMagma",
            "config.aquaacrobatics.generateUnderwaterMagma.tooltip",
            () -> ConfigHandler.OceanConfig.generateUnderwaterMagma,
            value -> ConfigHandler.OceanConfig.generateUnderwaterMagma = value,
            true);

        MbConfigCategory fluidlog = builder
            .category("fluidlog", "config.aquaacrobatics.category.fluidlog", UiIcons.MAP);
        builder.bool(
            fluidlog,
            "config.aquaacrobatics.fluidlogEnabled",
            "config.aquaacrobatics.fluidlogEnabled.tooltip",
            () -> ConfigHandler.FluidlogConfig.enabled,
            value -> ConfigHandler.FluidlogConfig.enabled = value,
            true);
        builder.bool(
            fluidlog,
            "config.aquaacrobatics.fluidlogRender",
            "config.aquaacrobatics.fluidlogRender.tooltip",
            () -> ConfigHandler.FluidlogConfig.renderWater,
            value -> ConfigHandler.FluidlogConfig.renderWater = value,
            true);
        builder.bool(
            fluidlog,
            "config.aquaacrobatics.fluidlogFarms",
            "config.aquaacrobatics.fluidlogFarms.tooltip",
            () -> ConfigHandler.FluidlogConfig.farmlandHydration,
            value -> ConfigHandler.FluidlogConfig.farmlandHydration = value,
            true);
        builder.string(
            fluidlog,
            "config.aquaacrobatics.fluidlogExtraBlocks",
            "config.aquaacrobatics.fluidlogExtraBlocks.tooltip",
            () -> join(ConfigHandler.FluidlogConfig.extraBlocks),
            value -> ConfigHandler.FluidlogConfig.extraBlocks = split(value),
            "");

        MbConfigCategory integration = builder
            .category("integration", "config.aquaacrobatics.category.integration", UiIcons.HOPPER);
        builder.bool(
            integration,
            "config.aquaacrobatics.ae2Integration",
            "config.aquaacrobatics.ae2Integration.tooltip",
            () -> ConfigHandler.IntegrationConfig.ae2Integration,
            value -> ConfigHandler.IntegrationConfig.ae2Integration = value,
            true);
        builder.bool(
            integration,
            "config.aquaacrobatics.morphIntegration",
            "config.aquaacrobatics.morphIntegration.tooltip",
            () -> ConfigHandler.IntegrationConfig.morphIntegration,
            value -> ConfigHandler.IntegrationConfig.morphIntegration = value,
            true);
        builder.bool(
            integration,
            "config.aquaacrobatics.hatsIntegration",
            "config.aquaacrobatics.hatsIntegration.tooltip",
            () -> ConfigHandler.IntegrationConfig.hatsIntegration,
            value -> ConfigHandler.IntegrationConfig.hatsIntegration = value,
            true);
        builder.bool(
            integration,
            "config.aquaacrobatics.efrIntegration",
            "config.aquaacrobatics.efrIntegration.tooltip",
            () -> ConfigHandler.IntegrationConfig.efrIntegration,
            value -> ConfigHandler.IntegrationConfig.efrIntegration = value,
            true);

        MbConfigCategory ids = builder.category("ids", "config.aquaacrobatics.category.ids", UiIcons.PAPER);
        addIdOption(
            builder,
            ids,
            "warmOceanId",
            () -> ConfigHandler.IdConfig.warmOceanId,
            v -> ConfigHandler.IdConfig.warmOceanId = v);
        addIdOption(
            builder,
            ids,
            "lukewarmOceanId",
            () -> ConfigHandler.IdConfig.lukewarmOceanId,
            v -> ConfigHandler.IdConfig.lukewarmOceanId = v);
        addIdOption(
            builder,
            ids,
            "coldOceanId",
            () -> ConfigHandler.IdConfig.coldOceanId,
            v -> ConfigHandler.IdConfig.coldOceanId = v);
        addIdOption(
            builder,
            ids,
            "frozenOceanId",
            () -> ConfigHandler.IdConfig.frozenOceanId,
            v -> ConfigHandler.IdConfig.frozenOceanId = v);
        addIdOption(
            builder,
            ids,
            "deepWarmOceanId",
            () -> ConfigHandler.IdConfig.deepWarmOceanId,
            v -> ConfigHandler.IdConfig.deepWarmOceanId = v);
        addIdOption(
            builder,
            ids,
            "deepLukewarmOceanId",
            () -> ConfigHandler.IdConfig.deepLukewarmOceanId,
            v -> ConfigHandler.IdConfig.deepLukewarmOceanId = v);
        addIdOption(
            builder,
            ids,
            "deepColdOceanId",
            () -> ConfigHandler.IdConfig.deepColdOceanId,
            v -> ConfigHandler.IdConfig.deepColdOceanId = v);
        addIdOption(
            builder,
            ids,
            "deepFrozenOceanId",
            () -> ConfigHandler.IdConfig.deepFrozenOceanId,
            v -> ConfigHandler.IdConfig.deepFrozenOceanId = v);
        addIdOption(
            builder,
            ids,
            "oceanId",
            () -> ConfigHandler.IdConfig.oceanId,
            v -> ConfigHandler.IdConfig.oceanId = v);
        addIdOption(
            builder,
            ids,
            "deepOceanId",
            () -> ConfigHandler.IdConfig.deepOceanId,
            v -> ConfigHandler.IdConfig.deepOceanId = v);
        addIdOption(
            builder,
            ids,
            "riverId",
            () -> ConfigHandler.IdConfig.riverId,
            v -> ConfigHandler.IdConfig.riverId = v);
        addIdOption(
            builder,
            ids,
            "frozenRiverId",
            () -> ConfigHandler.IdConfig.frozenRiverId,
            v -> ConfigHandler.IdConfig.frozenRiverId = v);
        addIdOption(
            builder,
            ids,
            "mangroveSwampId",
            () -> ConfigHandler.IdConfig.mangroveSwampId,
            v -> ConfigHandler.IdConfig.mangroveSwampId = v);
        addIdOption(
            builder,
            ids,
            "loyaltyId",
            () -> ConfigHandler.IdConfig.loyaltyId,
            v -> ConfigHandler.IdConfig.loyaltyId = v);
        addIdOption(
            builder,
            ids,
            "impalingId",
            () -> ConfigHandler.IdConfig.impalingId,
            v -> ConfigHandler.IdConfig.impalingId = v);
        addIdOption(
            builder,
            ids,
            "riptideId",
            () -> ConfigHandler.IdConfig.riptideId,
            v -> ConfigHandler.IdConfig.riptideId = v);
        addIdOption(
            builder,
            ids,
            "channelingId",
            () -> ConfigHandler.IdConfig.channelingId,
            v -> ConfigHandler.IdConfig.channelingId = v);

        builder.onSave(() -> {
            boolean reloadChunks = appliedNewWaterColors != ConfigHandler.BlocksConfig.newWaterColors
                || appliedBrighterWater != ConfigHandler.BlocksConfig.brighterWater
                || appliedFluidlogRender != ConfigHandler.FluidlogConfig.renderWater
                || appliedFluidlogEnabled != ConfigHandler.FluidlogConfig.enabled
                || !java.util.Arrays
                    .equals(appliedCustomBiomeWaterColors, ConfigHandler.MiscellaneousConfig.customBiomeWaterColors)
                || !java.util.Arrays.equals(appliedFluidlogExtraBlocks, ConfigHandler.FluidlogConfig.extraBlocks);
            appliedNewWaterColors = ConfigHandler.BlocksConfig.newWaterColors;
            appliedBrighterWater = ConfigHandler.BlocksConfig.brighterWater;
            appliedFluidlogRender = ConfigHandler.FluidlogConfig.renderWater;
            appliedFluidlogEnabled = ConfigHandler.FluidlogConfig.enabled;
            appliedCustomBiomeWaterColors = java.util.Arrays.copyOf(
                ConfigHandler.MiscellaneousConfig.customBiomeWaterColors,
                ConfigHandler.MiscellaneousConfig.customBiomeWaterColors.length);
            appliedFluidlogExtraBlocks = java.util.Arrays
                .copyOf(ConfigHandler.FluidlogConfig.extraBlocks, ConfigHandler.FluidlogConfig.extraBlocks.length);
            ConfigHandler.save();
            BiomeWaterFogColors.recomputeColors();
            FogHandler.recomputeBlacklist();
            FluidlogManager.resetExtras();
            if (reloadChunks) {
                Minecraft minecraft = Minecraft.getMinecraft();
                if (minecraft != null && minecraft.renderGlobal != null) {
                    minecraft.renderGlobal.loadRenderers();
                }
            }
        });
    }

    private interface IntAccessor {

        int get();
    }

    private interface IntMutator {

        void set(int value);
    }

    private static void addIdOption(MbConfigScreenBuilder builder, MbConfigCategory category, String key,
        IntAccessor accessor, IntMutator mutator) {
        builder.integer(
            category,
            "config.aquaacrobatics." + key,
            "config.aquaacrobatics." + key + ".tooltip",
            accessor::get,
            mutator::set,
            -1,
            -1,
            254);
    }

    private static String join(String[] entries) {
        if (entries == null || entries.length == 0) return "";
        StringBuilder text = new StringBuilder();
        for (String entry : entries) {
            if (entry == null || entry.trim()
                .isEmpty()) continue;
            if (text.length() > 0) text.append("; ");
            text.append(entry.trim());
        }
        return text.toString();
    }

    private static String[] split(String text) {
        if (text == null || text.trim()
            .isEmpty()) {
            return new String[0];
        }

        String[] parts = text.split(";");
        List<String> entries = new ArrayList<String>();
        for (String part : parts) {
            String entry = part.trim();
            if (!entry.isEmpty()) entries.add(entry);
        }
        return entries.toArray(new String[0]);
    }
}
