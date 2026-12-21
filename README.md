# Aqua Acrobatics

Modern water movement and ocean content for Minecraft 1.7.10 on Forge.

Swimming, sprint-swimming, crawling, and bubble columns behave like 1.13 and later. The player has a swimming pose and the 26.4 crouch pose and model offset, water physics and drag follow modern values, and the water fog, colors, and air meter match the modern client. The mod uses early mixins selected by the mods that are actually loaded, so AE2, Et Futurum Requiem, Hats, Morph, and OptiFine integration stays optional.

## Ocean content

The mod adds the modern ocean set to 1.7.10 world generation:

- warm, lukewarm, ocean, cold, and frozen oceans with deep variants, plus rivers and frozen rivers;
- separate shallow mangrove swamp lagoons with mud, mud banks, seagrass, lily pads, hanging propagules, tall arched mangrove trees, and mud, packed mud, mud bricks, and mangrove wood blocks;
- coral blocks, coral plants, and coral fans, plus sea pickles, seagrass, and kelp;
- prismarine, dark prismarine, prismarine bricks, prismarine stairs and slabs, sea lanterns, blue ice, sponges, dried kelp blocks, and magma blocks;
- ocean monuments with guardians and elder guardians, shipwrecks, buried treasure, and ocean ruins;
- cod, salmon, tropical fish, pufferfish, drowned, guardians, tridents, nautilus shells, hearts of the sea, and conduits;
- fish buckets that keep fish species, tropical fish colours and pattern, custom names, and health, and release the fish even when water evaporates in the Nether;
- buried treasure maps in shipwreck map chests and ocean ruin chests, with a target marker, a real buried treasure chest containing the heart of the sea, and distinct unclaimed targets across generated maps;
- nautilus shells from drowned and as a fishing treasure catch;
- working bubble columns from magma blocks and soul sand, with downward columns above magma and upward columns above soul sand;
- sponges that absorb water, including the vanilla sponge block, and dry out in the Nether.

All textures and entity models are adapted from the Minecraft 26.4 assets and the original sources. Every feature has a config option. The in-game config screen is built on MBUI and exposes all options under General, Movement, Water, Miscellaneous, Ocean, Fluid Logging, and Integration. The General category also has an `enableDebugLogging` toggle, off by default.

## Fluid logging

Supported blocks can hold water without leaving an air pocket. Chests, doors, fences, fence gates, slabs, stairs, iron bars, anvils, ladders, levers, buttons, pistons, enchanting tables, coral plants, sea pickles, mangrove roots, mangrove leaves, mangrove propagules, lecterns from our mods, and blocks added through the config list are waterlogged by flowing water or by placement in water. World generation also keeps roots and leaves waterlogged when they replace water plants or other water cells. The water is rendered inside the block, counts as water for entity movement, and hydrates farmland and sugar cane like a water source. Breaking a waterlogged block releases the water, and a piston head or piston moving block leaves water behind when it retracts instead of an air pocket.

The built-in list can be extended with registry names in the Fluid Logging category of the config screen.

## Requirements

Aqua Acrobatics runs on Minecraft 1.7.10 with Forge 10.13.4.1614. The following dependencies are required.

| Dependency | Minimum version | Manual download |
| --- | --- | --- |
| Minecraft | 1.7.10 | [Minecraft](https://www.minecraft.net/) |
| Minecraft Forge | 10.13.4.1614 | [Forge 1.7.10 downloads](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.7.10.html) |
| lwjgl3ify | 3.1.1 | [GitHub releases](https://github.com/GTNewHorizons/lwjgl3ify/releases) |
| UniMixins | 0.3.2 | [GitHub releases](https://github.com/LegacyModdingMC/UniMixins/releases) |
| GTNHLib | 0.12.17 | [GitHub releases](https://github.com/GTNewHorizons/GTNHLib/releases) |
| Hodgepodge | 2.8.23 | [GitHub releases](https://github.com/GTNewHorizons/Hodgepodge/releases) |
| Angelica | 2.2.52 | [GitHub releases](https://github.com/GTNewHorizons/Angelica/releases) |
| MBUI | 2.1.0 | [GitHub releases](https://github.com/MarryBye/MBUI-1.7.10-GMRS/releases) |

Optional: Applied Energistics 2, Et Futurum Requiem, Hats, Morph, OptiFine.

## Installation

### From a release

1. Download `AquaAcrobatics-<version>-1.7.10-GMRS.jar` from [Releases](https://github.com/MarryBye/AquaAcrobatics-1.7.10-GMRS/releases). The plain jar is the playable one; the `-dev` and `-sources` jars are not.
2. Put it in the `mods/` folder of the instance.
3. Add every dependency from the table above to the same `mods/` folder.
4. Start the game with Forge 1.7.10.

### From source

1. Install JDK 25. The build pins it in `.java-version` and `gradle/gradle-daemon-jvm.properties`.
2. Build the mod:

   ```bash
   ./gradlew build
   ```

3. The playable jar is written to `build/libs/` as `AquaAcrobatics-<version>-1.7.10-GMRS.jar`. Gradle resolves the dependencies from `dependencies.gradle`; assets are part of the repository, so the build downloads nothing else. Do not place dependency jars in `libs/`.
4. `./gradlew runClient` starts a development client with the dependencies already on the classpath.

## Licence

Backport of Aqua Acrobatics by Fuzs. The original licence and attribution are kept in [LICENSE](LICENSE) and in the source headers.
