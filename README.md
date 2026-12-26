# Wood Swap (NeoForge 1.21.1)

## Build
Requires JDK 21. Run `./gradlew build` (Windows: `gradlew.bat build`).
The jar is written to `build/libs/`.
Install it with Woodworks and Blueprint. Quark (and Zeta) are optional.

## Testing mods
`./gradlew runClient` downloads and loads Woodworks, Blueprint, Every Compat and
Moonlight Lib. They are dev only and are not included in the built jar.

## Config
`config/woodswap-common.toml`: default wood, per-structure woods, on/off switches.

## Every Compat (optional)
Install Every Compat and Moonlight Lib to use modded woods, for example in
`structureWoods` (`modid:structure=biomesoplenty:fir`) or as `defaultWood`.

## Testing
Only newly generated chunks change. `/place structure` bypasses the replacement,
so use `/locate structure minecraft:mansion` and travel to unexplored terrain.

## Limits
- The spawn bonus chest and already-generated chunks stay vanilla.
- Oak has no Woodworks ladder, bookshelf or beehive: the vanilla ones are oak.
