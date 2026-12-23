package com.marrybye.oceansandcaves.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;

import com.marrybye.mbui.api.MbConfigCategory;
import com.marrybye.mbui.api.MbConfigScreenBuilder;
import com.marrybye.mbui.api.MbConfigScreenProvider;
import com.marrybye.mbui.ui.UiIcons;
import com.marrybye.oceansandcaves.OceansAndCaves;
import com.marrybye.oceansandcaves.biome.BiomeWaterFogColors;
import com.marrybye.oceansandcaves.client.handler.FogHandler;
import com.marrybye.oceansandcaves.common.fluid.FluidlogManager;
import com.marrybye.oceansandcaves.common.world.AquaBiomes;
import com.marrybye.oceansandcaves.config.ConfigHandler;
import com.marrybye.oceansandcaves.config.ConfigHandler.PlayerBlockCollisions;

public class AquaConfigProvider implements MbConfigScreenProvider {

    private boolean appliedNewWaterColors;
    private boolean appliedBrighterWater;
    private boolean appliedFluidlogRender;
    private boolean appliedFluidlogEnabled;
    private String[] appliedCustomBiomeWaterColors = new String[0];
    private String[] appliedFluidlogExtraBlocks = new String[0];

    @Override
    public String getModId() {
        return OceansAndCaves.MODID;
    }

    @Override
    public String getTitleKey() {
        return "config.oceansandcaves.title";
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
        MbConfigCategory general = builder.category("general", "config.oceansandcaves.category.general", UiIcons.BOOK);
        builder.enumCycle(
            general,
            "config.oceansandcaves.playerBlockCollisions",
            "config.oceansandcaves.playerBlockCollisions.tooltip",
            () -> ConfigHandler.playerBlockCollisions,
            value -> ConfigHandler.playerBlockCollisions = value,
            PlayerBlockCollisions.APPROXIMATE,
            PlayerBlockCollisions.values());
        builder.bool(
            general,
            "config.oceansandcaves.enableDebugLogging",
            "config.oceansandcaves.enableDebugLogging.tooltip",
            () -> ConfigHandler.enableDebugLogging,
            value -> ConfigHandler.enableDebugLogging = value,
            false);

        MbConfigCategory movement = builder
            .category("movement", "config.oceansandcaves.category.movement", UiIcons.FEATHER);
        builder.bool(
            movement,
            "config.oceansandcaves.noDoubleTapSprinting",
            "config.oceansandcaves.noDoubleTapSprinting.tooltip",
            () -> ConfigHandler.MovementConfig.noDoubleTapSprinting,
            value -> ConfigHandler.MovementConfig.noDoubleTapSprinting = value,
            false);
        builder.bool(
            movement,
            "config.oceansandcaves.sidewaysSprinting",
            "config.oceansandcaves.sidewaysSprinting.tooltip",
            () -> ConfigHandler.MovementConfig.sidewaysSprinting,
            value -> ConfigHandler.MovementConfig.sidewaysSprinting = value,
            false);
        builder.bool(
            movement,
            "config.oceansandcaves.sidewaysSwimming",
            "config.oceansandcaves.sidewaysSwimming.tooltip",
            () -> ConfigHandler.MovementConfig.sidewaysSwimming,
            value -> ConfigHandler.MovementConfig.sidewaysSwimming = value,
            false);
        builder.bool(
            movement,
            "config.oceansandcaves.enableCrawling",
            "config.oceansandcaves.enableCrawling.tooltip",
            () -> ConfigHandler.MovementConfig.enableCrawling,
            value -> ConfigHandler.MovementConfig.enableCrawling = value,
            true);
        builder.bool(
            movement,
            "config.oceansandcaves.enableToggleCrawling",
            "config.oceansandcaves.enableToggleCrawling.tooltip",
            () -> ConfigHandler.MovementConfig.enableToggleCrawling,
            value -> ConfigHandler.MovementConfig.enableToggleCrawling = value,
            true);
        builder.bool(
            movement,
            "config.oceansandcaves.holdToCrawl",
            "config.oceansandcaves.holdToCrawl.tooltip",
            () -> ConfigHandler.MovementConfig.holdToCrawl,
            value -> ConfigHandler.MovementConfig.holdToCrawl = value,
            false);
        builder.bool(
            movement,
            "config.oceansandcaves.newProjectileBehavior",
            "config.oceansandcaves.newProjectileBehavior.tooltip",
            () -> ConfigHandler.MovementConfig.newProjectileBehavior,
            value -> ConfigHandler.MovementConfig.newProjectileBehavior = value,
            false);
        builder.bool(
            movement,
            "config.oceansandcaves.newClimbingBehavior",
            "config.oceansandcaves.newClimbingBehavior.tooltip",
            () -> ConfigHandler.MovementConfig.newClimbingBehavior,
            value -> ConfigHandler.MovementConfig.newClimbingBehavior = value,
            false);
        builder.bool(
            movement,
            "config.oceansandcaves.effectsWhileCrawling",
            "config.oceansandcaves.effectsWhileCrawling.tooltip",
            () -> ConfigHandler.MovementConfig.effectsWhileCrawling,
            value -> ConfigHandler.MovementConfig.effectsWhileCrawling = value,
            true);

        MbConfigCategory water = builder
            .category("water", "config.oceansandcaves.category.water", UiIcons.BUCKET_WATER);
        builder.bool(
            water,
            "config.oceansandcaves.brighterWater",
            "config.oceansandcaves.brighterWater.tooltip",
            () -> ConfigHandler.BlocksConfig.brighterWater,
            value -> ConfigHandler.BlocksConfig.brighterWater = value,
            true);
        builder.bool(
            water,
            "config.oceansandcaves.newWaterColors",
            "config.oceansandcaves.newWaterColors.tooltip",
            () -> ConfigHandler.BlocksConfig.newWaterColors,
            value -> ConfigHandler.BlocksConfig.newWaterColors = value,
            true);
        builder.bool(
            water,
            "config.oceansandcaves.newWaterFog",
            "config.oceansandcaves.newWaterFog.tooltip",
            () -> ConfigHandler.BlocksConfig.newWaterFog,
            value -> ConfigHandler.BlocksConfig.newWaterFog = value,
            true);

        MbConfigCategory misc = builder.category("misc", "config.oceansandcaves.category.misc", UiIcons.PAPER);
        builder.bool(
            misc,
            "config.oceansandcaves.slowAirReplenish",
            "config.oceansandcaves.slowAirReplenish.tooltip",
            () -> ConfigHandler.MiscellaneousConfig.slowAirReplenish,
            value -> ConfigHandler.MiscellaneousConfig.slowAirReplenish = value,
            true);
        builder.bool(
            misc,
            "config.oceansandcaves.eatingAnimation",
            "config.oceansandcaves.eatingAnimation.tooltip",
            () -> ConfigHandler.MiscellaneousConfig.eatingAnimation,
            value -> ConfigHandler.MiscellaneousConfig.eatingAnimation = value,
            true);
        builder.bool(
            misc,
            "config.oceansandcaves.bubbleColumns",
            "config.oceansandcaves.bubbleColumns.tooltip",
            () -> ConfigHandler.MiscellaneousConfig.bubbleColumns,
            value -> ConfigHandler.MiscellaneousConfig.bubbleColumns = value,
            true);
        builder.bool(
            misc,
            "config.oceansandcaves.floatingItems",
            "config.oceansandcaves.floatingItems.tooltip",
            () -> ConfigHandler.MiscellaneousConfig.floatingItems,
            value -> ConfigHandler.MiscellaneousConfig.floatingItems = value,
            true);
        builder.bool(
            misc,
            "config.oceansandcaves.climateAnimals",
            "config.oceansandcaves.climateAnimals.tooltip",
            () -> ConfigHandler.MiscellaneousConfig.climateAnimals,
            value -> ConfigHandler.MiscellaneousConfig.climateAnimals = value,
            true);
        builder.string(
            misc,
            "config.oceansandcaves.customBiomeWaterColors",
            "config.oceansandcaves.customBiomeWaterColors.tooltip",
            () -> join(ConfigHandler.MiscellaneousConfig.customBiomeWaterColors),
            value -> ConfigHandler.MiscellaneousConfig.customBiomeWaterColors = split(value),
            "");
        builder.string(
            misc,
            "config.oceansandcaves.providerFogBlacklist",
            "config.oceansandcaves.providerFogBlacklist.tooltip",
            () -> join(ConfigHandler.MiscellaneousConfig.providerFogBlacklist),
            value -> ConfigHandler.MiscellaneousConfig.providerFogBlacklist = split(value),
            "thebetweenlands.common.world.WorldProviderBetweenlands");
        builder.integer(
            misc,
            "config.oceansandcaves.boatId",
            "config.oceansandcaves.boatId.tooltip",
            () -> ConfigHandler.MiscellaneousConfig.BoatId,
            value -> ConfigHandler.MiscellaneousConfig.BoatId = value,
            29,
            0,
            31);
        builder.integer(
            misc,
            "config.oceansandcaves.poseId",
            "config.oceansandcaves.poseId.tooltip",
            () -> ConfigHandler.MiscellaneousConfig.poseId,
            value -> ConfigHandler.MiscellaneousConfig.poseId = value,
            30,
            0,
            31);
        builder.integer(
            misc,
            "config.oceansandcaves.crawlingId",
            "config.oceansandcaves.crawlingId.tooltip",
            () -> ConfigHandler.MiscellaneousConfig.CrawlingId,
            value -> ConfigHandler.MiscellaneousConfig.CrawlingId = value,
            31,
            0,
            31);

        MbConfigCategory ocean = builder
            .category("ocean", "config.oceansandcaves.category.ocean", UiIcons.BUCKET_WATER);
        builder.bool(
            ocean,
            "config.oceansandcaves.generateOceans",
            "config.oceansandcaves.generateOceans.tooltip",
            () -> ConfigHandler.OceanConfig.generateOceans,
            value -> ConfigHandler.OceanConfig.generateOceans = value,
            true);
        builder.bool(
            ocean,
            "config.oceansandcaves.generateCoral",
            "config.oceansandcaves.generateCoral.tooltip",
            () -> ConfigHandler.OceanConfig.generateCoral,
            value -> ConfigHandler.OceanConfig.generateCoral = value,
            true);
        builder.bool(
            ocean,
            "config.oceansandcaves.generateKelp",
            "config.oceansandcaves.generateKelp.tooltip",
            () -> ConfigHandler.OceanConfig.generateKelp,
            value -> ConfigHandler.OceanConfig.generateKelp = value,
            true);
        builder.bool(
            ocean,
            "config.oceansandcaves.generateSeagrass",
            "config.oceansandcaves.generateSeagrass.tooltip",
            () -> ConfigHandler.OceanConfig.generateSeagrass,
            value -> ConfigHandler.OceanConfig.generateSeagrass = value,
            true);
        builder.bool(
            ocean,
            "config.oceansandcaves.generateMonuments",
            "config.oceansandcaves.generateMonuments.tooltip",
            () -> ConfigHandler.OceanConfig.generateMonuments,
            value -> ConfigHandler.OceanConfig.generateMonuments = value,
            true);
        builder.bool(
            ocean,
            "config.oceansandcaves.generateOceanRuins",
            "config.oceansandcaves.generateOceanRuins.tooltip",
            () -> ConfigHandler.OceanConfig.generateOceanRuins,
            value -> ConfigHandler.OceanConfig.generateOceanRuins = value,
            true);
        builder.bool(
            ocean,
            "config.oceansandcaves.generateMangroveSwamps",
            "config.oceansandcaves.generateMangroveSwamps.tooltip",
            () -> ConfigHandler.OceanConfig.generateMangroveSwamps,
            value -> ConfigHandler.OceanConfig.generateMangroveSwamps = value,
            true);
        builder.bool(
            ocean,
            "config.oceansandcaves.modernFishing",
            "config.oceansandcaves.modernFishing.tooltip",
            () -> ConfigHandler.OceanConfig.modernFishing,
            value -> ConfigHandler.OceanConfig.modernFishing = value,
            true);
        builder.bool(
            ocean,
            "config.oceansandcaves.offMapPlayerPointer",
            "config.oceansandcaves.offMapPlayerPointer.tooltip",
            () -> ConfigHandler.OceanConfig.offMapPlayerPointer,
            value -> ConfigHandler.OceanConfig.offMapPlayerPointer = value,
            true);
        builder.bool(
            ocean,
            "config.oceansandcaves.spawnFish",
            "config.oceansandcaves.spawnFish.tooltip",
            () -> ConfigHandler.OceanConfig.spawnFish,
            value -> ConfigHandler.OceanConfig.spawnFish = value,
            true);
        builder.bool(
            ocean,
            "config.oceansandcaves.spawnTurtles",
            "config.oceansandcaves.spawnTurtles.tooltip",
            () -> ConfigHandler.OceanConfig.spawnTurtles,
            value -> ConfigHandler.OceanConfig.spawnTurtles = value,
            true);
        builder.bool(
            ocean,
            "config.oceansandcaves.spawnFrogs",
            "config.oceansandcaves.spawnFrogs.tooltip",
            () -> ConfigHandler.OceanConfig.spawnFrogs,
            value -> ConfigHandler.OceanConfig.spawnFrogs = value,
            true);
        builder.integer(
            ocean,
            "config.oceansandcaves.maxFish",
            "config.oceansandcaves.maxFish.tooltip",
            () -> ConfigHandler.OceanConfig.maxFish,
            value -> ConfigHandler.OceanConfig.maxFish = value,
            20,
            0,
            100);
        builder.bool(
            ocean,
            "config.oceansandcaves.modernSquidSpawning",
            "config.oceansandcaves.modernSquidSpawning.tooltip",
            () -> ConfigHandler.OceanConfig.modernSquidSpawning,
            value -> ConfigHandler.OceanConfig.modernSquidSpawning = value,
            true);
        builder.bool(
            ocean,
            "config.oceansandcaves.spawnDrowned",
            "config.oceansandcaves.spawnDrowned.tooltip",
            () -> ConfigHandler.OceanConfig.spawnDrowned,
            value -> ConfigHandler.OceanConfig.spawnDrowned = value,
            true);
        builder.bool(
            ocean,
            "config.oceansandcaves.spawnGuardians",
            "config.oceansandcaves.spawnGuardians.tooltip",
            () -> ConfigHandler.OceanConfig.spawnGuardians,
            value -> ConfigHandler.OceanConfig.spawnGuardians = value,
            true);
        builder.bool(
            ocean,
            "config.oceansandcaves.enableTrident",
            "config.oceansandcaves.enableTrident.tooltip",
            () -> ConfigHandler.OceanConfig.enableTrident,
            value -> ConfigHandler.OceanConfig.enableTrident = value,
            true);
        builder.bool(
            ocean,
            "config.oceansandcaves.enableConduit",
            "config.oceansandcaves.enableConduit.tooltip",
            () -> ConfigHandler.OceanConfig.enableConduit,
            value -> ConfigHandler.OceanConfig.enableConduit = value,
            true);
        builder.bool(
            ocean,
            "config.oceansandcaves.enableMagmaBlock",
            "config.oceansandcaves.enableMagmaBlock.tooltip",
            () -> ConfigHandler.OceanConfig.enableMagmaBlock,
            value -> ConfigHandler.OceanConfig.enableMagmaBlock = value,
            true);
        builder.bool(
            ocean,
            "config.oceansandcaves.generateUnderwaterMagma",
            "config.oceansandcaves.generateUnderwaterMagma.tooltip",
            () -> ConfigHandler.OceanConfig.generateUnderwaterMagma,
            value -> ConfigHandler.OceanConfig.generateUnderwaterMagma = value,
            true);

        MbConfigCategory caves = builder.category("caves", "config.oceansandcaves.category.caves", UiIcons.TERRAIN);
        builder.bool(
            caves,
            "config.oceansandcaves.generateNoiseCaves",
            "config.oceansandcaves.generateNoiseCaves.tooltip",
            () -> ConfigHandler.CaveConfig.generateNoiseCaves,
            value -> ConfigHandler.CaveConfig.generateNoiseCaves = value,
            true);
        builder.bool(
            caves,
            "config.oceansandcaves.generateLushCaves",
            "config.oceansandcaves.generateLushCaves.tooltip",
            () -> ConfigHandler.CaveConfig.generateLushCaves,
            value -> ConfigHandler.CaveConfig.generateLushCaves = value,
            true);
        builder.bool(
            caves,
            "config.oceansandcaves.generateDripstoneCaves",
            "config.oceansandcaves.generateDripstoneCaves.tooltip",
            () -> ConfigHandler.CaveConfig.generateDripstoneCaves,
            value -> ConfigHandler.CaveConfig.generateDripstoneCaves = value,
            true);
        builder.bool(
            caves,
            "config.oceansandcaves.generateIceCaves",
            "config.oceansandcaves.generateIceCaves.tooltip",
            () -> ConfigHandler.CaveConfig.generateIceCaves,
            value -> ConfigHandler.CaveConfig.generateIceCaves = value,
            true);
        builder.bool(
            caves,
            "config.oceansandcaves.generateHotCaves",
            "config.oceansandcaves.generateHotCaves.tooltip",
            () -> ConfigHandler.CaveConfig.generateHotCaves,
            value -> ConfigHandler.CaveConfig.generateHotCaves = value,
            true);
        builder.bool(
            caves,
            "config.oceansandcaves.generateSulfurCaves",
            "config.oceansandcaves.generateSulfurCaves.tooltip",
            () -> ConfigHandler.CaveConfig.generateSulfurCaves,
            value -> ConfigHandler.CaveConfig.generateSulfurCaves = value,
            true);
        builder.bool(
            caves,
            "config.oceansandcaves.generateSulfurSprings",
            "config.oceansandcaves.generateSulfurSprings.tooltip",
            () -> ConfigHandler.CaveConfig.generateSulfurSprings,
            value -> ConfigHandler.CaveConfig.generateSulfurSprings = value,
            true);
        builder.bool(
            caves,
            "config.oceansandcaves.spawnAxolotls",
            "config.oceansandcaves.spawnAxolotls.tooltip",
            () -> ConfigHandler.CaveConfig.spawnAxolotls,
            value -> ConfigHandler.CaveConfig.spawnAxolotls = value,
            true);
        builder.bool(
            caves,
            "config.oceansandcaves.spawnBiomeMobs",
            "config.oceansandcaves.spawnBiomeMobs.tooltip",
            () -> ConfigHandler.CaveConfig.spawnBiomeMobs,
            value -> ConfigHandler.CaveConfig.spawnBiomeMobs = value,
            true);
        builder.string(
            caves,
            "config.oceansandcaves.worldTypesWithOwnCaves",
            "config.oceansandcaves.worldTypesWithOwnCaves.tooltip",
            () -> join(ConfigHandler.CaveConfig.worldTypesWithOwnCaves),
            value -> ConfigHandler.CaveConfig.worldTypesWithOwnCaves = split(value),
            join(ConfigHandler.CaveConfig.DEFAULT_WORLD_TYPES));

        MbConfigCategory fluidlog = builder
            .category("fluidlog", "config.oceansandcaves.category.fluidlog", UiIcons.MAP);
        builder.bool(
            fluidlog,
            "config.oceansandcaves.fluidlogEnabled",
            "config.oceansandcaves.fluidlogEnabled.tooltip",
            () -> ConfigHandler.FluidlogConfig.enabled,
            value -> ConfigHandler.FluidlogConfig.enabled = value,
            true);
        builder.bool(
            fluidlog,
            "config.oceansandcaves.fluidlogRender",
            "config.oceansandcaves.fluidlogRender.tooltip",
            () -> ConfigHandler.FluidlogConfig.renderWater,
            value -> ConfigHandler.FluidlogConfig.renderWater = value,
            true);
        builder.bool(
            fluidlog,
            "config.oceansandcaves.fluidlogFarms",
            "config.oceansandcaves.fluidlogFarms.tooltip",
            () -> ConfigHandler.FluidlogConfig.farmlandHydration,
            value -> ConfigHandler.FluidlogConfig.farmlandHydration = value,
            true);
        builder.string(
            fluidlog,
            "config.oceansandcaves.fluidlogExtraBlocks",
            "config.oceansandcaves.fluidlogExtraBlocks.tooltip",
            () -> join(ConfigHandler.FluidlogConfig.extraBlocks),
            value -> ConfigHandler.FluidlogConfig.extraBlocks = split(value),
            "");

        MbConfigCategory integration = builder
            .category("integration", "config.oceansandcaves.category.integration", UiIcons.HOPPER);
        builder.bool(
            integration,
            "config.oceansandcaves.ae2Integration",
            "config.oceansandcaves.ae2Integration.tooltip",
            () -> ConfigHandler.IntegrationConfig.ae2Integration,
            value -> ConfigHandler.IntegrationConfig.ae2Integration = value,
            true);
        builder.bool(
            integration,
            "config.oceansandcaves.morphIntegration",
            "config.oceansandcaves.morphIntegration.tooltip",
            () -> ConfigHandler.IntegrationConfig.morphIntegration,
            value -> ConfigHandler.IntegrationConfig.morphIntegration = value,
            true);
        builder.bool(
            integration,
            "config.oceansandcaves.hatsIntegration",
            "config.oceansandcaves.hatsIntegration.tooltip",
            () -> ConfigHandler.IntegrationConfig.hatsIntegration,
            value -> ConfigHandler.IntegrationConfig.hatsIntegration = value,
            true);
        builder.bool(
            integration,
            "config.oceansandcaves.efrIntegration",
            "config.oceansandcaves.efrIntegration.tooltip",
            () -> ConfigHandler.IntegrationConfig.efrIntegration,
            value -> ConfigHandler.IntegrationConfig.efrIntegration = value,
            true);
        builder.bool(
            integration,
            "config.oceansandcaves.preferEtFuturumItems",
            "config.oceansandcaves.preferEtFuturumItems.tooltip",
            () -> ConfigHandler.IntegrationConfig.preferEtFuturumItems,
            value -> ConfigHandler.IntegrationConfig.preferEtFuturumItems = value,
            true);

        MbConfigCategory ids = builder.category("ids", "config.oceansandcaves.category.ids", UiIcons.PAPER);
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
            AquaBiomes.updateForgeLists();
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
            "config.oceansandcaves." + key,
            "config.oceansandcaves." + key + ".tooltip",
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
