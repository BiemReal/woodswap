![Logo](https://cdn.modrinth.com/data/cached_images/2ce4e31c18ca949b9c0f30b8b591ea2565b96eba.png)

Generated structures use chests, bookshelves, ladders and beehives that match their wood type.

A village in the taiga gets spruce chests, a woodland mansion gets dark oak, and so on. Wood Swap is for NeoForge 1.21.1 and uses the wooden blocks from Woodworks and Quark.

**How it works**
- During world generation, vanilla chests, trapped chests, bookshelves, chiseled bookshelves, ladders and beehives are swapped for wooden variants.
- Listed structures use their own wood. Other places use the default wood (oak), or keep the wood Quark chose for a chest.
- Placing a vanilla chest or trapped chest gives you the default wood version.
- Dropped vanilla chests turn into the default wood chest.
- When a wooden replacement exists, the vanilla chest is removed from crafting recipes and the creative menu.
- With Boatload, naturally generated chest minecarts and chest boats get a chest that matches the biome.

**Mod support**
- Woodworks (with Blueprint): the main source of wooden blocks. Recommended.
- Quark (with Zeta): optional. Adds nether brick chests for Nether Fortresses and purpur chests for End Cities.
- Boatload: optional. Needed for chest minecart and chest boat variants.
- Every Compat (with Moonlight Lib): optional. Lets you use woods from other mods.

**Configuration**
- woodswap-common.toml: choose the default wood, set a wood for each structure (including modded ones), and turn features on or off.
- woodswap-vehicles.toml: set the wood for each biome. Unlisted biomes can detect it from their trees.
- Woodworks settings for wooden chests, bookshelves, ladders and beehives are also respected.

**Notes**
- World generation changes only appear in newly generated chunks.
- /place structure skips the replacement. To test, use /locate structure and travel to unexplored terrain.
- Woodworks has no oak ladder, bookshelf or beehive, because the vanilla ones are already oak.
