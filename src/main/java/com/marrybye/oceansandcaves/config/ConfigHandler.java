package com.marrybye.oceansandcaves.config;

import java.io.File;
import java.util.Locale;

import net.minecraftforge.common.config.Configuration;

import com.marrybye.oceansandcaves.OceansAndCaves;

/**
 * Forge configuration facade. Every option declared here is exposed in the MBUI configuration screen by
 * {@code AquaConfigProvider}; keep both in sync.
 */
public final class ConfigHandler {

    private static final String CATEGORY_GENERAL = "general";
    private static final String CATEGORY_MOVEMENT = "movement";
    private static final String CATEGORY_WATER = "water";
    private static final String CATEGORY_MISCELLANEOUS = "miscellaneous";
    private static final String CATEGORY_OCEAN = "ocean";
    private static final String CATEGORY_CAVES = "caves";
    private static final String CATEGORY_FLUIDLOG = "fluidlog";
    private static final String CATEGORY_INTEGRATION = "integration";
    private static final String CATEGORY_IDS = "ids";

    private static Configuration configuration;

    public static PlayerBlockCollisions playerBlockCollisions = PlayerBlockCollisions.APPROXIMATE;
    public static boolean enableDebugLogging = false;

    private ConfigHandler() {}

    public static void init(File configFile) {
        configuration = new Configuration(configFile);
        configuration.load();
        loadValues();
        configuration.save();
        OceansAndCaves.debug("Loaded configuration from {}", configFile.getAbsolutePath());
    }

    public static void save() {
        if (configuration == null) return;
        writeValues();
        configuration.save();
        OceansAndCaves.debug(
            "Saved configuration to {}",
            configuration.getConfigFile()
                .getAbsolutePath());
    }

    private static void loadValues() {
        String collisionMode = configuration.getString(
            "playerBlockCollisions",
            CATEGORY_GENERAL,
            PlayerBlockCollisions.APPROXIMATE.name(),
            "Collision mode used when the player pushes into blocks: STANDARD, APPROXIMATE or EXACT.");
        try {
            playerBlockCollisions = PlayerBlockCollisions.valueOf(
                collisionMode.trim()
                    .toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            playerBlockCollisions = PlayerBlockCollisions.APPROXIMATE;
        }
        enableDebugLogging = configuration
            .getBoolean("enableDebugLogging", CATEGORY_GENERAL, false, "Enable verbose diagnostic logging.");

        MovementConfig.noDoubleTapSprinting = configuration.getBoolean(
            "noDoubleTapSprinting",
            CATEGORY_MOVEMENT,
            false,
            "Prevent sprinting from being triggered by double tapping forward.");
        MovementConfig.sidewaysSprinting = configuration
            .getBoolean("sidewaysSprinting", CATEGORY_MOVEMENT, false, "Allow sprinting to the left and right.");
        MovementConfig.sidewaysSwimming = configuration
            .getBoolean("sidewaysSwimming", CATEGORY_MOVEMENT, false, "Allow swimming to the left and right.");
        MovementConfig.enableCrawling = configuration
            .getBoolean("enableCrawling", CATEGORY_MOVEMENT, true, "Allow crawling to prevent suffocation.");
        MovementConfig.enableToggleCrawling = configuration
            .getBoolean("enableToggleCrawling", CATEGORY_MOVEMENT, true, "Enable the crawl toggle keybind.");
        MovementConfig.holdToCrawl = configuration.getBoolean(
            "holdToCrawl",
            CATEGORY_MOVEMENT,
            false,
            "Hold the crawl key to crawl instead of toggling crawling on each press.");
        MovementConfig.newProjectileBehavior = configuration.getBoolean(
            "newProjectileBehavior",
            CATEGORY_MOVEMENT,
            false,
            "Use 1.13+ projectile behavior and let bubble columns affect ender pearls.");
        MovementConfig.newClimbingBehavior = configuration.getBoolean(
            "newClimbingBehavior",
            CATEGORY_MOVEMENT,
            false,
            "Allow climbing vines and climbing by pressing jump.");
        MovementConfig.effectsWhileCrawling = configuration.getBoolean(
            "effectsWhileCrawling",
            CATEGORY_MOVEMENT,
            true,
            "Apply slowness and mining fatigue while crawling.");

        BlocksConfig.brighterWater = configuration
            .getBoolean("brighterWater", CATEGORY_WATER, true, "Make water reduce light by 1 per block instead of 3.");
        BlocksConfig.newWaterColors = configuration
            .getBoolean("newWaterColors", CATEGORY_WATER, true, "Use the 1.13+ water rendering and colors.");
        BlocksConfig.newWaterFog = configuration
            .getBoolean("newWaterFog", CATEGORY_WATER, true, "Use the 1.13+ water fog.");

        MiscellaneousConfig.slowAirReplenish = configuration.getBoolean(
            "slowAirReplenish",
            CATEGORY_MISCELLANEOUS,
            true,
            "Replenish air slowly when out of water instead of immediately.");
        MiscellaneousConfig.eatingAnimation = configuration
            .getBoolean("eatingAnimation", CATEGORY_MISCELLANEOUS, true, "Animate eating in third-person view.");
        MiscellaneousConfig.bubbleColumns = configuration
            .getBoolean("bubbleColumns", CATEGORY_MISCELLANEOUS, true, "Enable bubble columns.");
        MiscellaneousConfig.customBiomeWaterColors = configuration.getStringList(
            "customBiomeWaterColors",
            CATEGORY_MISCELLANEOUS,
            new String[0],
            "Per-biome water and fog colors as modname:biome,color,fogcolor entries.");
        MiscellaneousConfig.providerFogBlacklist = configuration.getStringList(
            "providerFogBlacklist",
            CATEGORY_MISCELLANEOUS,
            new String[] { "thebetweenlands.common.world.WorldProviderBetweenlands" },
            "WorldProvider class names where the custom fog is disabled.");
        MiscellaneousConfig.floatingItems = configuration
            .getBoolean("floatingItems", CATEGORY_MISCELLANEOUS, true, "Let dropped items float in water.");
        MiscellaneousConfig.climateAnimals = configuration.getBoolean(
            "climateAnimals",
            CATEGORY_MISCELLANEOUS,
            true,
            "Cows, pigs, chickens, sheep, wolves, squid, bats, turtles, frogs and tadpoles look different by climate and place.");
        MiscellaneousConfig.BoatId = configuration
            .getInt("boatId", CATEGORY_MISCELLANEOUS, 29, 0, 31, "DataWatcher id used for boat state.");
        MiscellaneousConfig.poseId = configuration
            .getInt("poseId", CATEGORY_MISCELLANEOUS, 30, 0, 31, "DataWatcher id used for the player pose.");
        MiscellaneousConfig.CrawlingId = configuration
            .getInt("crawlingId", CATEGORY_MISCELLANEOUS, 31, 0, 31, "DataWatcher id used for crawling state.");

        OceanConfig.generateOceans = configuration.getBoolean(
            "generateOceans",
            CATEGORY_OCEAN,
            true,
            "Replace vanilla oceans and rivers with modern warm, lukewarm, cold, frozen and river variants.");
        OceanConfig.generateCoral = configuration
            .getBoolean("generateCoral", CATEGORY_OCEAN, true, "Generate coral in warm and lukewarm oceans.");
        OceanConfig.generateKelp = configuration
            .getBoolean("generateKelp", CATEGORY_OCEAN, true, "Generate kelp in cold, frozen and deep oceans.");
        OceanConfig.generateSeagrass = configuration
            .getBoolean("generateSeagrass", CATEGORY_OCEAN, true, "Generate seagrass and sea pickles on ocean floors.");
        OceanConfig.generateMonuments = configuration
            .getBoolean("generateMonuments", CATEGORY_OCEAN, true, "Generate ocean monuments in deep oceans.");
        OceanConfig.generateOceanRuins = configuration
            .getBoolean("generateOceanRuins", CATEGORY_OCEAN, true, "Generate ocean ruins and shipwrecks.");
        OceanConfig.generateMangroveSwamps = configuration.getBoolean(
            "generateMangroveSwamps",
            CATEGORY_OCEAN,
            true,
            "Generate hot wetland mangrove swamps as a separate biome.");
        OceanConfig.modernFishing = configuration.getBoolean(
            "modernFishing",
            CATEGORY_OCEAN,
            true,
            "Fishing timings, particles, open water rule and loot chances of modern versions.");
        OceanConfig.offMapPlayerPointer = configuration.getBoolean(
            "offMapPlayerPointer",
            CATEGORY_OCEAN,
            true,
            "Show a player outside a map as a pointer on its edge.");
        OceanConfig.spawnFish = configuration
            .getBoolean("spawnFish", CATEGORY_OCEAN, true, "Spawn fish in ocean biomes.");
        OceanConfig.spawnTurtles = configuration
            .getBoolean("spawnTurtles", CATEGORY_OCEAN, true, "Spawn turtles on the sand of beaches.");
        OceanConfig.spawnFrogs = configuration
            .getBoolean("spawnFrogs", CATEGORY_OCEAN, true, "Spawn frogs and tadpoles in swamps and mangrove swamps.");
        OceanConfig.maxFish = configuration
            .getInt("maxFish", CATEGORY_OCEAN, 20, 0, 100, "Fish around a player before new schools stop spawning.");
        OceanConfig.modernSquidSpawning = configuration.getBoolean(
            "modernSquidSpawning",
            CATEGORY_OCEAN,
            true,
            "Modern squid rules: only in oceans and rivers, near the surface.");
        OceanConfig.spawnDrowned = configuration
            .getBoolean("spawnDrowned", CATEGORY_OCEAN, true, "Spawn drowned in ocean biomes.");
        OceanConfig.spawnGuardians = configuration
            .getBoolean("spawnGuardians", CATEGORY_OCEAN, true, "Spawn guardians near ocean monuments.");
        OceanConfig.enableTrident = configuration
            .getBoolean("enableTrident", CATEGORY_OCEAN, true, "Enable tridents and their thrown form.");
        OceanConfig.enableConduit = configuration
            .getBoolean("enableConduit", CATEGORY_OCEAN, true, "Enable the conduit block and its prismarine frame.");
        OceanConfig.enableMagmaBlock = configuration.getBoolean(
            "enableMagmaBlock",
            CATEGORY_OCEAN,
            true,
            "Register Oceans And Caves' magma block (requires a Minecraft restart).");
        OceanConfig.generateUnderwaterMagma = configuration.getBoolean(
            "generateUnderwaterMagma",
            CATEGORY_OCEAN,
            true,
            "Generate underwater magma clusters and downward bubble columns.");

        CaveConfig.generateNoiseCaves = configuration.getBoolean(
            "generateNoiseCaves",
            CATEGORY_CAVES,
            true,
            "Dig the large caves, tunnels and entrances of modern versions.");
        CaveConfig.generateLushCaves = configuration.getBoolean(
            "generateLushCaves",
            CATEGORY_CAVES,
            true,
            "Lush caves with moss, azaleas, glow berries, dripleaves and spore blossoms.");
        CaveConfig.generateDripstoneCaves = configuration.getBoolean(
            "generateDripstoneCaves",
            CATEGORY_CAVES,
            true,
            "Dripstone caves with stalactites and stalagmites.");
        CaveConfig.generateIceCaves = configuration.getBoolean(
            "generateIceCaves",
            CATEGORY_CAVES,
            true,
            "Ice caves with icicles and ice crystals under cold biomes.");
        CaveConfig.generateHotCaves = configuration.getBoolean(
            "generateHotCaves",
            CATEGORY_CAVES,
            true,
            "Hot caves with scorched stone, magma and more lava under hot dry biomes.");
        CaveConfig.generateSulfurCaves = configuration.getBoolean(
            "generateSulfurCaves",
            CATEGORY_CAVES,
            true,
            "Sulfur caves with cinnabar, sulfur spikes, pools and geysers.");
        CaveConfig.generateSulfurSprings = configuration.getBoolean(
            "generateSulfurSprings",
            CATEGORY_CAVES,
            true,
            "Sulfur lakes above the sulfur caves and vents with geysers on the sea floor.");
        CaveConfig.spawnAxolotls = configuration
            .getBoolean("spawnAxolotls", CATEGORY_CAVES, true, "Spawn axolotls in the water of lush caves.");
        CaveConfig.spawnBiomeMobs = configuration.getBoolean(
            "spawnBiomeMobs",
            CATEGORY_CAVES,
            true,
            "Zombies, skeletons, spiders, creepers, endermen and slimes of deserts, swamps, snow, jungles, mesas and the special caves.");
        CaveConfig.worldTypesWithOwnCaves = configuration.getStringList(
            "worldTypesWithOwnCaves",
            CATEGORY_CAVES,
            CaveConfig.DEFAULT_WORLD_TYPES,
            "World types that already dig modern caves themselves. They only get the cave biomes.");

        FluidlogConfig.enabled = configuration
            .getBoolean("enabled", CATEGORY_FLUIDLOG, true, "Allow supported blocks to hold water.");
        FluidlogConfig.renderWater = configuration
            .getBoolean("renderWater", CATEGORY_FLUIDLOG, true, "Render a water surface inside waterlogged blocks.");
        FluidlogConfig.farmlandHydration = configuration.getBoolean(
            "farmlandHydration",
            CATEGORY_FLUIDLOG,
            true,
            "Let waterlogged blocks hydrate farmland and sugar cane like a water source.");
        FluidlogConfig.extraBlocks = configuration.getStringList(
            "extraBlocks",
            CATEGORY_FLUIDLOG,
            new String[0],
            "Additional block registry names that can be waterlogged.");

        IntegrationConfig.ae2Integration = configuration
            .getBoolean("ae2Integration", CATEGORY_INTEGRATION, true, "Enable Applied Energistics 2 compatibility.");
        IntegrationConfig.morphIntegration = configuration
            .getBoolean("morphIntegration", CATEGORY_INTEGRATION, true, "Enable Morph compatibility.");
        IntegrationConfig.hatsIntegration = configuration
            .getBoolean("hatsIntegration", CATEGORY_INTEGRATION, true, "Enable Hats compatibility.");
        IntegrationConfig.efrIntegration = configuration
            .getBoolean("efrIntegration", CATEGORY_INTEGRATION, true, "Enable Et Futurum Requiem compatibility.");
        IntegrationConfig.preferEtFuturumItems = configuration.getBoolean(
            "preferEtFuturumItems",
            CATEGORY_INTEGRATION,
            true,
            "Use the blocks and items of Et Futurum Requiem instead of the same ones of this mod (requires restart). Replaced blocks disappear from existing worlds.");

        IdConfig.warmOceanId = loadId("warmOceanId", "Biome id for Warm Ocean (-1 allocates automatically).");
        IdConfig.lukewarmOceanId = loadId(
            "lukewarmOceanId",
            "Biome id for Lukewarm Ocean (-1 allocates automatically).");
        IdConfig.coldOceanId = loadId("coldOceanId", "Biome id for Cold Ocean (-1 allocates automatically).");
        IdConfig.frozenOceanId = loadId("frozenOceanId", "Biome id for Frozen Ocean (-1 allocates automatically).");
        IdConfig.deepWarmOceanId = loadId(
            "deepWarmOceanId",
            "Biome id for Deep Warm Ocean (-1 allocates automatically).");
        IdConfig.deepLukewarmOceanId = loadId(
            "deepLukewarmOceanId",
            "Biome id for Deep Lukewarm Ocean (-1 allocates automatically).");
        IdConfig.deepColdOceanId = loadId(
            "deepColdOceanId",
            "Biome id for Deep Cold Ocean (-1 allocates automatically).");
        IdConfig.deepFrozenOceanId = loadId(
            "deepFrozenOceanId",
            "Biome id for Deep Frozen Ocean (-1 allocates automatically).");
        IdConfig.oceanId = loadId("oceanId", "Biome id for Ocean (-1 allocates automatically).");
        IdConfig.deepOceanId = loadId("deepOceanId", "Biome id for Deep Ocean (-1 allocates automatically).");
        IdConfig.riverId = loadId("riverId", "Biome id for River (-1 allocates automatically).");
        IdConfig.frozenRiverId = loadId("frozenRiverId", "Biome id for Frozen River (-1 allocates automatically).");
        IdConfig.mangroveSwampId = loadId(
            "mangroveSwampId",
            "Biome id for Mangrove Swamp (-1 allocates automatically).");
        IdConfig.loyaltyId = loadId("loyaltyId", "Enchantment id for Loyalty (-1 allocates automatically).");
        IdConfig.impalingId = loadId("impalingId", "Enchantment id for Impaling (-1 allocates automatically).");
        IdConfig.riptideId = loadId("riptideId", "Enchantment id for Riptide (-1 allocates automatically).");
        IdConfig.channelingId = loadId("channelingId", "Enchantment id for Channeling (-1 allocates automatically).");
    }

    private static int loadId(String key, String comment) {
        return configuration.getInt(key, CATEGORY_IDS, -1, -1, 254, comment);
    }

    private static void writeValues() {
        configuration.get(CATEGORY_GENERAL, "playerBlockCollisions", playerBlockCollisions.name())
            .setValue(playerBlockCollisions.name());
        configuration.get(CATEGORY_GENERAL, "enableDebugLogging", enableDebugLogging)
            .setValue(enableDebugLogging);

        configuration.get(CATEGORY_MOVEMENT, "noDoubleTapSprinting", MovementConfig.noDoubleTapSprinting)
            .setValue(MovementConfig.noDoubleTapSprinting);
        configuration.get(CATEGORY_MOVEMENT, "sidewaysSprinting", MovementConfig.sidewaysSprinting)
            .setValue(MovementConfig.sidewaysSprinting);
        configuration.get(CATEGORY_MOVEMENT, "sidewaysSwimming", MovementConfig.sidewaysSwimming)
            .setValue(MovementConfig.sidewaysSwimming);
        configuration.get(CATEGORY_MOVEMENT, "enableCrawling", MovementConfig.enableCrawling)
            .setValue(MovementConfig.enableCrawling);
        configuration.get(CATEGORY_MOVEMENT, "enableToggleCrawling", MovementConfig.enableToggleCrawling)
            .setValue(MovementConfig.enableToggleCrawling);
        configuration.get(CATEGORY_MOVEMENT, "holdToCrawl", MovementConfig.holdToCrawl)
            .setValue(MovementConfig.holdToCrawl);
        configuration.get(CATEGORY_MOVEMENT, "newProjectileBehavior", MovementConfig.newProjectileBehavior)
            .setValue(MovementConfig.newProjectileBehavior);
        configuration.get(CATEGORY_MOVEMENT, "newClimbingBehavior", MovementConfig.newClimbingBehavior)
            .setValue(MovementConfig.newClimbingBehavior);
        configuration.get(CATEGORY_MOVEMENT, "effectsWhileCrawling", MovementConfig.effectsWhileCrawling)
            .setValue(MovementConfig.effectsWhileCrawling);

        configuration.get(CATEGORY_WATER, "brighterWater", BlocksConfig.brighterWater)
            .setValue(BlocksConfig.brighterWater);
        configuration.get(CATEGORY_WATER, "newWaterColors", BlocksConfig.newWaterColors)
            .setValue(BlocksConfig.newWaterColors);
        configuration.get(CATEGORY_WATER, "newWaterFog", BlocksConfig.newWaterFog)
            .setValue(BlocksConfig.newWaterFog);

        configuration.get(CATEGORY_MISCELLANEOUS, "climateAnimals", MiscellaneousConfig.climateAnimals)
            .setValue(MiscellaneousConfig.climateAnimals);
        configuration.get(CATEGORY_MISCELLANEOUS, "slowAirReplenish", MiscellaneousConfig.slowAirReplenish)
            .setValue(MiscellaneousConfig.slowAirReplenish);
        configuration.get(CATEGORY_MISCELLANEOUS, "eatingAnimation", MiscellaneousConfig.eatingAnimation)
            .setValue(MiscellaneousConfig.eatingAnimation);
        configuration.get(CATEGORY_MISCELLANEOUS, "bubbleColumns", MiscellaneousConfig.bubbleColumns)
            .setValue(MiscellaneousConfig.bubbleColumns);
        configuration.get(CATEGORY_MISCELLANEOUS, "customBiomeWaterColors", MiscellaneousConfig.customBiomeWaterColors)
            .setValues(MiscellaneousConfig.customBiomeWaterColors);
        configuration.get(CATEGORY_MISCELLANEOUS, "providerFogBlacklist", MiscellaneousConfig.providerFogBlacklist)
            .setValues(MiscellaneousConfig.providerFogBlacklist);
        configuration.get(CATEGORY_MISCELLANEOUS, "floatingItems", MiscellaneousConfig.floatingItems)
            .setValue(MiscellaneousConfig.floatingItems);
        configuration.get(CATEGORY_MISCELLANEOUS, "boatId", MiscellaneousConfig.BoatId)
            .setValue(MiscellaneousConfig.BoatId);
        configuration.get(CATEGORY_MISCELLANEOUS, "poseId", MiscellaneousConfig.poseId)
            .setValue(MiscellaneousConfig.poseId);
        configuration.get(CATEGORY_MISCELLANEOUS, "crawlingId", MiscellaneousConfig.CrawlingId)
            .setValue(MiscellaneousConfig.CrawlingId);

        configuration.get(CATEGORY_OCEAN, "generateOceans", OceanConfig.generateOceans)
            .setValue(OceanConfig.generateOceans);
        configuration.get(CATEGORY_OCEAN, "generateCoral", OceanConfig.generateCoral)
            .setValue(OceanConfig.generateCoral);
        configuration.get(CATEGORY_OCEAN, "generateKelp", OceanConfig.generateKelp)
            .setValue(OceanConfig.generateKelp);
        configuration.get(CATEGORY_OCEAN, "generateSeagrass", OceanConfig.generateSeagrass)
            .setValue(OceanConfig.generateSeagrass);
        configuration.get(CATEGORY_OCEAN, "generateMonuments", OceanConfig.generateMonuments)
            .setValue(OceanConfig.generateMonuments);
        configuration.get(CATEGORY_OCEAN, "generateOceanRuins", OceanConfig.generateOceanRuins)
            .setValue(OceanConfig.generateOceanRuins);
        configuration.get(CATEGORY_OCEAN, "generateMangroveSwamps", OceanConfig.generateMangroveSwamps)
            .setValue(OceanConfig.generateMangroveSwamps);
        configuration.get(CATEGORY_OCEAN, "modernFishing", OceanConfig.modernFishing)
            .setValue(OceanConfig.modernFishing);
        configuration.get(CATEGORY_OCEAN, "offMapPlayerPointer", OceanConfig.offMapPlayerPointer)
            .setValue(OceanConfig.offMapPlayerPointer);
        configuration.get(CATEGORY_OCEAN, "spawnFish", OceanConfig.spawnFish)
            .setValue(OceanConfig.spawnFish);
        configuration.get(CATEGORY_OCEAN, "spawnTurtles", OceanConfig.spawnTurtles)
            .setValue(OceanConfig.spawnTurtles);
        configuration.get(CATEGORY_OCEAN, "spawnFrogs", OceanConfig.spawnFrogs)
            .setValue(OceanConfig.spawnFrogs);
        configuration.get(CATEGORY_OCEAN, "maxFish", OceanConfig.maxFish)
            .setValue(OceanConfig.maxFish);
        configuration.get(CATEGORY_OCEAN, "modernSquidSpawning", OceanConfig.modernSquidSpawning)
            .setValue(OceanConfig.modernSquidSpawning);
        configuration.get(CATEGORY_OCEAN, "spawnDrowned", OceanConfig.spawnDrowned)
            .setValue(OceanConfig.spawnDrowned);
        configuration.get(CATEGORY_OCEAN, "spawnGuardians", OceanConfig.spawnGuardians)
            .setValue(OceanConfig.spawnGuardians);
        configuration.get(CATEGORY_OCEAN, "enableTrident", OceanConfig.enableTrident)
            .setValue(OceanConfig.enableTrident);
        configuration.get(CATEGORY_OCEAN, "enableConduit", OceanConfig.enableConduit)
            .setValue(OceanConfig.enableConduit);
        configuration.get(CATEGORY_OCEAN, "enableMagmaBlock", OceanConfig.enableMagmaBlock)
            .setValue(OceanConfig.enableMagmaBlock);
        configuration.get(CATEGORY_OCEAN, "generateUnderwaterMagma", OceanConfig.generateUnderwaterMagma)
            .setValue(OceanConfig.generateUnderwaterMagma);

        configuration.get(CATEGORY_CAVES, "generateNoiseCaves", CaveConfig.generateNoiseCaves)
            .setValue(CaveConfig.generateNoiseCaves);
        configuration.get(CATEGORY_CAVES, "generateLushCaves", CaveConfig.generateLushCaves)
            .setValue(CaveConfig.generateLushCaves);
        configuration.get(CATEGORY_CAVES, "generateDripstoneCaves", CaveConfig.generateDripstoneCaves)
            .setValue(CaveConfig.generateDripstoneCaves);
        configuration.get(CATEGORY_CAVES, "generateIceCaves", CaveConfig.generateIceCaves)
            .setValue(CaveConfig.generateIceCaves);
        configuration.get(CATEGORY_CAVES, "generateHotCaves", CaveConfig.generateHotCaves)
            .setValue(CaveConfig.generateHotCaves);
        configuration.get(CATEGORY_CAVES, "generateSulfurCaves", CaveConfig.generateSulfurCaves)
            .setValue(CaveConfig.generateSulfurCaves);
        configuration.get(CATEGORY_CAVES, "generateSulfurSprings", CaveConfig.generateSulfurSprings)
            .setValue(CaveConfig.generateSulfurSprings);
        configuration.get(CATEGORY_CAVES, "spawnAxolotls", CaveConfig.spawnAxolotls)
            .setValue(CaveConfig.spawnAxolotls);
        configuration.get(CATEGORY_CAVES, "spawnBiomeMobs", CaveConfig.spawnBiomeMobs)
            .setValue(CaveConfig.spawnBiomeMobs);
        configuration.get(CATEGORY_CAVES, "worldTypesWithOwnCaves", CaveConfig.DEFAULT_WORLD_TYPES)
            .set(CaveConfig.worldTypesWithOwnCaves);

        configuration.get(CATEGORY_FLUIDLOG, "enabled", FluidlogConfig.enabled)
            .setValue(FluidlogConfig.enabled);
        configuration.get(CATEGORY_FLUIDLOG, "renderWater", FluidlogConfig.renderWater)
            .setValue(FluidlogConfig.renderWater);
        configuration.get(CATEGORY_FLUIDLOG, "farmlandHydration", FluidlogConfig.farmlandHydration)
            .setValue(FluidlogConfig.farmlandHydration);
        configuration.get(CATEGORY_FLUIDLOG, "extraBlocks", FluidlogConfig.extraBlocks)
            .setValues(FluidlogConfig.extraBlocks);

        configuration.get(CATEGORY_INTEGRATION, "ae2Integration", IntegrationConfig.ae2Integration)
            .setValue(IntegrationConfig.ae2Integration);
        configuration.get(CATEGORY_INTEGRATION, "morphIntegration", IntegrationConfig.morphIntegration)
            .setValue(IntegrationConfig.morphIntegration);
        configuration.get(CATEGORY_INTEGRATION, "hatsIntegration", IntegrationConfig.hatsIntegration)
            .setValue(IntegrationConfig.hatsIntegration);
        configuration.get(CATEGORY_INTEGRATION, "efrIntegration", IntegrationConfig.efrIntegration)
            .setValue(IntegrationConfig.efrIntegration);
        configuration.get(CATEGORY_INTEGRATION, "preferEtFuturumItems", IntegrationConfig.preferEtFuturumItems)
            .setValue(IntegrationConfig.preferEtFuturumItems);

        saveId("warmOceanId", IdConfig.warmOceanId);
        saveId("lukewarmOceanId", IdConfig.lukewarmOceanId);
        saveId("coldOceanId", IdConfig.coldOceanId);
        saveId("frozenOceanId", IdConfig.frozenOceanId);
        saveId("deepWarmOceanId", IdConfig.deepWarmOceanId);
        saveId("deepLukewarmOceanId", IdConfig.deepLukewarmOceanId);
        saveId("deepColdOceanId", IdConfig.deepColdOceanId);
        saveId("deepFrozenOceanId", IdConfig.deepFrozenOceanId);
        saveId("oceanId", IdConfig.oceanId);
        saveId("deepOceanId", IdConfig.deepOceanId);
        saveId("riverId", IdConfig.riverId);
        saveId("frozenRiverId", IdConfig.frozenRiverId);
        saveId("mangroveSwampId", IdConfig.mangroveSwampId);
        saveId("loyaltyId", IdConfig.loyaltyId);
        saveId("impalingId", IdConfig.impalingId);
        saveId("riptideId", IdConfig.riptideId);
        saveId("channelingId", IdConfig.channelingId);
    }

    private static void saveId(String key, int value) {
        configuration.get(CATEGORY_IDS, key, value)
            .setValue(value);
    }

    public enum PlayerBlockCollisions {
        STANDARD,
        APPROXIMATE,
        EXACT
    }

    public static final class MovementConfig {

        public static boolean noDoubleTapSprinting = false;
        public static boolean sidewaysSprinting = false;
        public static boolean sidewaysSwimming = false;
        public static boolean enableCrawling = true;
        public static boolean enableToggleCrawling = true;
        public static boolean holdToCrawl = false;
        public static boolean newProjectileBehavior = false;
        public static boolean newClimbingBehavior = false;
        public static boolean effectsWhileCrawling = true;

        private MovementConfig() {}
    }

    public static final class BlocksConfig {

        public static boolean brighterWater = true;
        public static boolean newWaterColors = true;
        public static boolean newWaterFog = true;

        private BlocksConfig() {}
    }

    public static final class MiscellaneousConfig {

        public static boolean slowAirReplenish = true;
        public static boolean eatingAnimation = true;
        public static boolean bubbleColumns = true;
        public static String[] customBiomeWaterColors = new String[0];
        public static String[] providerFogBlacklist = new String[] {
            "thebetweenlands.common.world.WorldProviderBetweenlands" };
        public static boolean floatingItems = true;
        public static boolean climateAnimals = true;
        public static int BoatId = 29;
        public static int poseId = 30;
        public static int CrawlingId = 31;

        private MiscellaneousConfig() {}
    }

    public static final class OceanConfig {

        public static boolean generateOceans = true;
        public static boolean generateCoral = true;
        public static boolean generateKelp = true;
        public static boolean generateSeagrass = true;
        public static boolean generateMonuments = true;
        public static boolean generateOceanRuins = true;
        public static boolean generateMangroveSwamps = true;
        public static boolean modernFishing = true;
        public static boolean offMapPlayerPointer = true;
        public static boolean spawnFish = true;
        public static boolean spawnTurtles = true;
        public static boolean spawnFrogs = true;
        public static int maxFish = 20;
        public static boolean modernSquidSpawning = true;
        public static boolean spawnDrowned = true;
        public static boolean spawnGuardians = true;
        public static boolean enableTrident = true;
        public static boolean enableConduit = true;
        public static boolean enableMagmaBlock = true;
        public static boolean generateUnderwaterMagma = true;

        private OceanConfig() {}
    }

    public static final class CaveConfig {

        /** The world types of Tectonic Continents. */
        public static final String[] DEFAULT_WORLD_TYPES = { "TCRW", "TCRW_LARGE" };

        public static boolean generateNoiseCaves = true;
        public static boolean generateLushCaves = true;
        public static boolean generateDripstoneCaves = true;
        public static boolean generateIceCaves = true;
        public static boolean generateHotCaves = true;
        public static boolean generateSulfurCaves = true;
        public static boolean generateSulfurSprings = true;
        public static boolean spawnAxolotls = true;
        public static boolean spawnBiomeMobs = true;
        public static String[] worldTypesWithOwnCaves = DEFAULT_WORLD_TYPES;

        private CaveConfig() {}
    }

    public static final class FluidlogConfig {

        public static boolean enabled = true;
        public static boolean renderWater = true;
        public static boolean farmlandHydration = true;
        public static String[] extraBlocks = new String[0];

        private FluidlogConfig() {}
    }

    public static final class IntegrationConfig {

        public static boolean ae2Integration = true;
        public static boolean morphIntegration = true;
        public static boolean hatsIntegration = true;
        public static boolean efrIntegration = true;
        public static boolean preferEtFuturumItems = true;

        private IntegrationConfig() {}
    }

    /**
     * Explicit registry ids. -1 lets the mod allocate a free id once and write the chosen value back so saves and
     * multiplayer sessions keep the same ids when the modpack changes.
     */
    public static final class IdConfig {

        public static int warmOceanId = -1;
        public static int lukewarmOceanId = -1;
        public static int coldOceanId = -1;
        public static int frozenOceanId = -1;
        public static int deepWarmOceanId = -1;
        public static int deepLukewarmOceanId = -1;
        public static int deepColdOceanId = -1;
        public static int deepFrozenOceanId = -1;
        public static int oceanId = -1;
        public static int deepOceanId = -1;
        public static int riverId = -1;
        public static int frozenRiverId = -1;
        public static int mangroveSwampId = -1;
        public static int loyaltyId = -1;
        public static int impalingId = -1;
        public static int riptideId = -1;
        public static int channelingId = -1;

        private IdConfig() {}
    }
}
