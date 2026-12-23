# Oceans And Caves

Backports of modern oceans, caves, and water movement for Minecraft 1.7.10 on Forge.

Swimming, sprint-swimming, crawling, and bubble columns behave like 1.13 and later. The player has a swimming pose and the 26.4 crouch pose and model offset, water physics and drag follow modern values, and the water fog, colors, and air meter match the modern client. The mod uses early mixins selected by the mods that are actually loaded, so AE2, Et Futurum Requiem, Hats, Morph, and OptiFine integration stays optional.

## Ocean content

The mod adds the modern ocean set to 1.7.10 world generation:

- warm, lukewarm, ocean, cold, and frozen oceans with deep variants, plus rivers and frozen rivers;
- frozen oceans with the modern ice peaks, packed and blue icebergs, blue ice veins, and patches of open water;
- separate shallow mangrove swamp lagoons with mud, mud banks, seagrass, lily pads, hanging propagules, tall arched mangrove trees, and mud, packed mud, mud bricks, and mangrove wood blocks;
- coral blocks, coral plants, and coral fans, plus sea pickles, seagrass, and kelp;
- prismarine, dark prismarine, prismarine bricks, prismarine stairs and slabs, sea lanterns, blue ice, sponges, dried kelp blocks, and magma blocks;
- ocean monuments with guardians and elder guardians, shipwrecks, buried treasure, and ocean ruins;
- cod, salmon, tropical fish, pufferfish, drowned, guardians, tridents, nautilus shells, hearts of the sea, and conduits;
- fish buckets that keep fish species, tropical fish colours and pattern, custom names, and health, and release the fish even when water evaporates in the Nether;
- buried treasure maps in shipwreck map chests and ocean ruin chests, with a target marker, a real buried treasure chest containing the heart of the sea, and distinct unclaimed targets across generated maps;
- nautilus shells from drowned and as a fishing treasure catch;
- working bubble columns from magma blocks and soul sand, with downward columns above magma and upward columns above soul sand;
- modern squid and fish spawning: squid only in oceans and rivers and never in swamps, fish in rivers, and a configurable limit for fish;
- modern fishing: quicker bites, a fish trail visible from any casting distance, treasure only in open water, and modern loot chances for Luck of the Sea and Lure;
- a red pointer on the edge of a map that shows where you are and which way you face when you are outside it;
- sponges that absorb water and dry out in the Nether. A vanilla sponge works the same way and becomes a wet sponge of this mod; vanilla sponges placed by other world generators are replaced, and both kinds craft into each other.

All textures and entity models are adapted from the Minecraft 26.4 assets and the original sources. The original monsters and the looks of the animals are recoloured from them by `tools/MobTextures.java` and `tools/AnimalTextures.java`. Every feature has a config option. The in-game config screen is built on MBUI and exposes all options under General, Movement, Water, Miscellaneous, Ocean, Caves, Fluid Logging, Integration, and Identifiers. The General category also has an `enableDebugLogging` toggle, off by default.

## Caves

Large halls and long winding tunnels of modern versions are added to the ordinary caves, together with five kinds of caves:

- lush caves under humid land: moss, moss carpets, azaleas, glow berries on cave vines, spore blossoms with falling pollen, big and small dripleaves, hanging roots, clay pools, and axolotls. An azalea tree on rooted dirt grows above them;
- dripstone caves: stalactites, stalagmites, columns, and large speleothems. Stalagmites hurt, stalactites fall;
- ice caves, the only caves under snowy biomes: packed ice, calcite, icicles, ice crystals, brittle ice, and crevasses. Lava under snowy land is frozen;
- hot caves, the only caves under hot biomes: scorched stone, red dripstone, ember crystals, magma, lava pools and springs at every height, and cracks with lava under a brittle crust. Modern Minecraft has no such caves, this kind is original;
- sulfur caves: large caves of sulfur and cinnabar with sulfur spikes, green pools, noxious gas, sulfur crystals, and sulfur slimes. They lie here and there under forests, mountains, and oceans. On land they show as sulfur lakes, some with geysers, and below every such lake there is a sulfur cave. On the sea floor they show as patches of sulfur with chimneys, spikes, and geysers that reach the surface.

Potent sulfur under one to four water sources makes gas that causes nausea. With a magma block below it erupts from time to time, with a lava source below it erupts without a pause. Each block of water makes the geyser six blocks higher. With magma or lava below, it also works under deep water, which Minecraft 26.4 does not do.


Sulfur, cinnabar, packed ice bricks, snow bricks, and scorched stone come with slabs, stairs, and walls.

Bone meal spreads moss, grows azaleas into trees, and makes dripleaves and glow berries grow. Axolotls breed on tropical fish, hunt other water mobs, play dead, help the player, and fit into a bucket. Deepslate is not part of the mod; Et Futurum Requiem adds it, and stone near the bottom that it misses is converted too. The blocks of the special caves stay.

The shape of the caves stays as it is in world types that bring their own caves, such as Tectonic Continents; only the kinds of caves are added there. The list of these world types is a config option.

## Monsters of the biomes

Deserts, swamps, snow, jungles, mesas, and the special caves have their own zombies, skeletons, spiders, creepers, endermen, and slimes. Forests, plains, savannas, and ordinary caves keep the vanilla ones. All of them have the health and damage of the vanilla mob; only their abilities differ. Every one of them has two textures and gets one by chance.

| Place | Zombie | Skeleton | Spider | Creeper |
| --- | --- | --- | --- | --- |
| Desert | Husk: hunger | Parched: weakness | Dune: blindness | Sand: blindness |
| Swamp | Mired: slowness, heals in mud and water | Bogged: poison, can be sheared | Marsh: slowness, quick in water | Bog: slowness and small slimes |
| Snow and ice caves | Frostbite: freezing, some throw ice balls | Stray: slowness | Frost: freezing | Frozen: freezing, ice on water |
| Lush caves | Overgrown: poison and a spore cloud | Sprouted: poison | Moss: poison | Blooming: poison, breaks no blocks, spreads moss |
| Hot caves | Scorched: fire, water hurts it | Charred: burning arrows | Ember: fire | Magma: fire |
| Sulfur caves | Corroded: acid wears armour | Caustic: acid arrows | Acid: acid | Sulfur: nausea, poison, and acid |
| Jungle | Entangled: climbs walls, its vines hold the prey | Vinebound: arrows pull the prey over | Vine: leaps from afar, slowness | Vine: holds everybody, grows vines on walls |
| Mesa | Claybound: no knockback, throws far | Drifter: heavy arrows | Canyon: mining fatigue | Canyon: throws everybody into the air |
| Dripstone caves | Petrified: arrows bounce off, mining fatigue | Calcified: mining fatigue and weakness | Dripstone: arrows bounce off, weakness | Dripstone: mining fatigue, shakes stalactites off the ceiling |

| Place | Enderman |
| --- | --- |
| Desert | Sand: blindness, also by the cloud it leaves when it teleports in a fight |
| Swamp | Bog: does not fear water, slowness |
| Snow and ice caves | Frozen: freezing, also by its cloud |
| Lush caves | Blooming: poison, also by its cloud |
| Hot caves | Magma: fire, does not burn |
| Sulfur caves | Sulfur: acid, its cloud gives nausea |
| Jungle | Vine: pulls the prey over from afar, rain does not hurt it |
| Mesa | Canyon: changes places with whom it hits |
| Dripstone caves | Dripstone: mining fatigue, shakes stalactites off the ceiling |

| Place | Slime |
| --- | --- |
| Desert | Sand: blindness |
| Swamp | Mud: slowness |
| Snow and ice caves | Ice: freezing |
| Lush caves | Moss: poison, heals itself |
| Hot caves | Ember: fire, does not burn |
| Sulfur caves | Sulfur: eats armour, leaves a cloud that gives nausea. It has the look of the sulfur cube of Minecraft 26.4 |
| Jungle | Vine: holds the prey for a moment |
| Mesa | Clay: throws the prey into the air |
| Dripstone caves | Dripstone: arrows bounce off, mining fatigue |

These slimes need darkness instead of a slime chunk. The smallest ones are harmless.

Husks, parched, bogged, strays, and frostbites come from Minecraft 26.4, the others are original. The creative tab holds a spawn egg for every mob of the mod. In these places they replace all vanilla zombies, skeletons, spiders, creepers, endermen, and slimes that spawn on their own; monster spawners keep their mobs. With Et Futurum Requiem only one kind of husk and stray spawns, the one of this mod.

Special Mobs runs next to the mod. It turns vanilla monsters into its special ones and leaves the monsters of the biomes as they are.

## Turtles and frogs

Turtles live on sandy beaches, swim, and lie in the sun. Seagrass tempts and breeds them. The turtle that carries the eggs goes back to its home beach and buries one to four of them there; they hatch only on sand, mostly at the end of the night, and break when somebody jumps on them. A young turtle drops a scute when it is grown up. Five scutes make a turtle shell, a helmet that gives ten seconds of water breathing under water.

Frogs live in swamps and mangrove swamps. They croak, jump far, and catch the smallest slimes with their tongue. Slime balls breed them, then they lay spawn on water. Tadpoles hatch from it, fit into a water bucket, and grow into a frog that has the look of the place where it grew up. Options in the Ocean category turn the spawning of turtles and frogs off.

## Animals by climate and place

Cows, pigs, chickens, sheep, and wolves have two looks each for cold, temperate, and warm places. Squid and turtles have two more for every desert, swamp, jungle, and mesa; bats, frogs, and tadpoles also for every special cave. The look depends on where the animal appeared, stays with it, and passes to its children. It is only a texture: drops, health, and breeding are the same, and one temperate look is the texture of the resource pack. Sheep keep the colour of their wool; only the skin differs. An option in the Miscellaneous category turns the looks off.

## Fluid logging

Supported blocks can hold water without leaving an air pocket. Chests, doors, fences, fence gates, slabs, stairs, iron bars, anvils, ladders, levers, buttons, pistons, enchanting tables, coral plants, sea pickles, mangrove roots, mangrove leaves, mangrove propagules, lecterns from our mods, and blocks added through the config list are waterlogged by flowing water or by placement in water. World generation also keeps roots and leaves waterlogged when they replace water plants or other water cells. The water is rendered inside the block, counts as water for entity movement, and hydrates farmland and sugar cane like a water source. Breaking a waterlogged block releases the water, and a piston head or piston moving block leaves water behind when it retracts instead of an air pocket.

The built-in list can be extended with registry names in the Fluid Logging category of the config screen.

## Requirements

Oceans And Caves runs on Minecraft 1.7.10 with Forge 10.13.4.1614. The following dependencies are required.

| Dependency | Minimum version | Manual download |
| --- | --- | --- |
| Minecraft | 1.7.10 | [Minecraft](https://www.minecraft.net/) |
| Minecraft Forge | 10.13.4.1614 | [Forge 1.7.10 downloads](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.7.10.html) |
| UniMixins | 0.3.2 | [GitHub releases](https://github.com/LegacyModdingMC/UniMixins/releases) |
| MBUI | 2.1.0 | [GitHub releases](https://github.com/MarryBye/MBUI-1.7.10-GMRS/releases) |

Optional: Applied Energistics 2, Et Futurum Requiem, Hats, Morph, OptiFine. When Et Futurum Requiem provides prismarine, sea lanterns, sponges, blue ice, magma, mud, tuff, calcite, or glow berries, its blocks and items are used everywhere and the ones of this mod are not registered, so nothing exists twice. Turn off `preferEtFuturumItems` in the Integration category to keep both; changing it on an existing world removes the replaced blocks. Nothing else is required; the mod also runs next to the GTNH stack (lwjgl3ify, GTNHLib, Hodgepodge, Angelica).

## Installation

### From a release

1. Download `OceansAndCaves-<version>-1.7.10-GMRS.jar` from [Releases](https://github.com/MarryBye/OceansAndCaves-1.7.10-GMRS/releases). The plain jar is the playable one; the `-dev` and `-sources` jars are not.
2. Put it in the `mods/` folder of the instance.
3. Add every dependency from the table above to the same `mods/` folder.
4. Start the game with Forge 1.7.10.

### From source

1. Install JDK 25. The build pins it in `.java-version` and `gradle/gradle-daemon-jvm.properties`.
2. Build the mod:

   ```bash
   ./gradlew build
   ```

3. The playable jar is written to `build/libs/` as `OceansAndCaves-<version>-1.7.10-GMRS.jar`. Gradle resolves the dependencies from `dependencies.gradle`; assets are part of the repository, so the build downloads nothing else. Do not place dependency jars in `libs/`.
4. `./gradlew runClient` starts a development client with the dependencies already on the classpath.

## Licence

Backport of Aqua Acrobatics by Fuzs. The original licence and attribution are kept in [LICENSE](LICENSE) and in the source headers.
