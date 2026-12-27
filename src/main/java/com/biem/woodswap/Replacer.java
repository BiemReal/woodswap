package com.biem.woodswap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;

public final class Replacer {
    private static final Set<String> WOODS = Set.of("oak", "spruce", "birch", "jungle", "acacia",
            "dark_oak", "mangrove", "cherry", "bamboo", "crimson", "warped");

    private enum Kind { CHEST, TRAPPED_CHEST, BOOKSHELF, CHISELED_BOOKSHELF, LADDER, BEEHIVE }

    public static BlockState replace(WorldGenRegion region, BlockPos pos, BlockState state) {
        return replace(state, region.getLevel().dimension(),
                kind -> WoodworksSettings.allowsInVillage(region, pos, kind),
                () -> structureWood(region, pos));
    }

    /** /place structure writes straight into the ServerLevel, so swap the blocks afterwards. */
    public static void replacePlaced(ServerLevel level, StructureStart start) {
        Holder<Structure> holder = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .wrapAsHolder(start.getStructure());
        boolean village = holder.is(StructureTags.VILLAGE);
        String wood = woodFor(List.of(holder));
        for (StructurePiece piece : start.getPieces()) {
            BoundingBox box = piece.getBoundingBox();
            for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(),
                    box.maxX(), box.maxY(), box.maxZ())) {
                BlockState old = level.getBlockState(pos);
                BlockState next = replace(old, level.dimension(),
                        kind -> !village || WoodworksSettings.allowsInVillages(kind),
                        () -> wood != null ? wood : biomeWoodAt(level, pos, Heightmap.Types.OCEAN_FLOOR));
                if (next != old) swap(level, pos, next);
            }
        }
    }

    /** Swaps a block without losing its loot table or contents. */
    private static void swap(ServerLevel level, BlockPos pos, BlockState state) {
        BlockEntity old = level.getBlockEntity(pos);
        CompoundTag data = old == null ? null : old.saveWithoutMetadata(level.registryAccess());
        // Removed first, so the old chest doesn't drop its items.
        level.removeBlockEntity(pos);
        level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        BlockEntity placed = level.getBlockEntity(pos);
        if (data != null && placed != null) {
            placed.loadWithComponents(data, level.registryAccess());
            placed.setChanged();
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
        }
    }

    /** Wood listed for this dimension, or null. */
    private static String dimensionWood(ResourceKey<Level> dimension) {
        for (String entry : Config.DIMENSION_WOODS.get()) {
            String[] parts = entry.split("=");
            if (parts.length == 2 && parts[0].trim().equals(dimension.location().toString())) {
                return parts[1].trim();
            }
        }
        return null;
    }

    /** Wood used when no structure entry matches. */
    static String defaultWood(ResourceKey<Level> dimension) {
        String wood = dimensionWood(dimension);
        return wood != null ? wood : Config.DEFAULT_WOOD.get();
    }

    private static BlockState replace(BlockState state, ResourceKey<Level> dimension,
                                      Predicate<String> villageAllows,
                                      Supplier<String> structureWood) {
        Block block = state.getBlock();
        Kind kind = vanillaKind(block);
        String quarkWood = null;

        // Wooden variants from Quark or No Man's Land are handed back to Woodworks.
        if (kind == null && ModList.get().isLoaded("woodworks")) {
            Variant variant = variantOf(block);
            if (variant != null) {
                kind = variant.kind();
                quarkWood = variant.wood();
            }
        }
        // Ashen chests (ID "ancient") are replaced only while Quark's Ancient Wood module is off.
        if (kind == null && ModList.get().isLoaded("woodworks")) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (id.getNamespace().equals("quark") && "ancient".equals(chestWood(id.getPath()))
                    && !QuarkSettings.ancientWoodEnabled()) {
                kind = isTrappedChest(id.getPath()) ? Kind.TRAPPED_CHEST : Kind.CHEST;
            }
        }
        if (kind == null || !enabled(kind)) return state;
        if (!villageAllows.test(kind.name())) return state;

        String wood = structureWood.get();
        boolean ownDefault = dimensionWood(dimension) != null;
        if (wood == null) wood = quarkWood != null && !ownDefault ? quarkWood : defaultWood(dimension);
        if (wood.startsWith("minecraft:")) wood = wood.substring("minecraft:".length());

        Optional<Block> target = find(kind, wood);

        if (target.isEmpty() && !WOODS.contains(wood)) target = find(kind, defaultWood(dimension));
        if (target.isEmpty() && !WOODS.contains(wood)) target = find(kind, Config.DEFAULT_WOOD.get());
        if (target.isEmpty() && quarkWood != null && (kind == Kind.CHEST || kind == Kind.TRAPPED_CHEST)) {
            target = Optional.of(kind == Kind.TRAPPED_CHEST ? Blocks.TRAPPED_CHEST : Blocks.CHEST);
        }
        return target.map(b -> b.withPropertiesOf(state)).orElse(state);
    }

    /** Block for a player-placed vanilla chest, or empty to leave it alone. */
    public static Optional<Block> placedChest(Block block, ResourceKey<Level> dimension) {
        Kind kind = vanillaKind(block);
        // Quark and No Man's Land variants keep their own wood.
        if (kind == null) {
            Variant variant = variantOf(block);
            boolean chest = variant != null
                    && (variant.kind() == Kind.CHEST || variant.kind() == Kind.TRAPPED_CHEST);
            return chest && !Config.PLAYER_CHESTS.get() ? Optional.empty() : woodworksFor(block);
        }
        if ((kind != Kind.CHEST && kind != Kind.TRAPPED_CHEST)
                || !Config.CHESTS.get() || !Config.PLAYER_CHESTS.get()) return Optional.empty();
        return find(kind, defaultWood(dimension))
                .or(() -> find(kind, Config.DEFAULT_WOOD.get()));
    }

    /** Block state for the spawn bonus chest. */
    public static BlockState bonusChest(BlockState state) {
        if (!Config.CHESTS.get()) return state;
        return chestFor(Config.BONUS_CHEST_WOOD.get())
                .or(() -> chestFor("oak"))
                .map(b -> b.withPropertiesOf(state))
                .orElse(state);
    }

    static Optional<Block> placedChestFor(ResourceKey<Level> dimension) {
        return chestFor(defaultWood(dimension)).or(() -> chestFor(Config.DEFAULT_WOOD.get()));
    }

    private record Variant(Kind kind, String wood) {}

    /** Mods whose vanilla-wood blocks are replaced by Woodworks ones. */
    private static final Set<String> VARIANT_MODS = Set.of("quark", "nomansland");

    private static Variant variantOf(Block block) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        if (!VARIANT_MODS.contains(id.getNamespace())) return null;
        String path = id.getPath();
        Kind kind;
        String wood;
        if (path.endsWith("_chest")) {
            kind = isTrappedChest(path) ? Kind.TRAPPED_CHEST : Kind.CHEST;
            wood = chestWood(path);
        } else if (path.endsWith("_bookshelf")) {
            wood = path.substring(0, path.length() - "_bookshelf".length());
            boolean chiseled = wood.startsWith("chiseled_") || wood.endsWith("_chiseled");
            kind = chiseled ? Kind.CHISELED_BOOKSHELF : Kind.BOOKSHELF;
            wood = wood.replace("chiseled_", "").replace("_chiseled", "");
        } else if (path.endsWith("_ladder")) {
            kind = Kind.LADDER;
            wood = path.substring(0, path.length() - "_ladder".length());
        } else if (path.endsWith("_beehive")) {
            kind = Kind.BEEHIVE;
            wood = path.substring(0, path.length() - "_beehive".length());
        } else {
            return null;
        }
        return WOODS.contains(wood) ? new Variant(kind, wood) : null;
    }

    /** Woodworks version of a Quark or No Man's Land wooden block, or empty. */
    static Optional<Block> woodworksFor(Block block) {
        Variant variant = variantOf(block);
        if (variant == null || !enabled(variant.kind()) || !ModList.get().isLoaded("woodworks")) {
            return Optional.empty();
        }
        return find(variant.kind(), variant.wood()).filter(found -> found != block);
    }

    static boolean isTrappedChest(String path) {
        return path.startsWith("trapped_") || path.endsWith("_trapped_chest");
    }

    /** Wood part of oak_chest, oak_trapped_chest or trapped_oak_chest, else null. */
    static String chestWood(String path) {
        if (!path.endsWith("_chest")) return null;
        String wood = path.substring(0, path.length() - "_chest".length());
        if (wood.startsWith("trapped_")) return wood.substring("trapped_".length());
        if (wood.endsWith("_trapped")) return wood.substring(0, wood.length() - "_trapped".length());
        return wood;
    }

    static Optional<Block> trappedChestFor(ResourceKey<Level> dimension) {
        return find(Kind.TRAPPED_CHEST, defaultWood(dimension))
                .or(() -> find(Kind.TRAPPED_CHEST, Config.DEFAULT_WOOD.get()));
    }

    static Optional<Block> chestFor(String wood) {
        return find(Kind.CHEST, wood);
    }

    private static Kind vanillaKind(Block b) {
        if (b == Blocks.CHEST) return Kind.CHEST;
        if (b == Blocks.TRAPPED_CHEST) return Kind.TRAPPED_CHEST;
        if (b == Blocks.BOOKSHELF) return Kind.BOOKSHELF;
        if (b == Blocks.CHISELED_BOOKSHELF) return Kind.CHISELED_BOOKSHELF;
        if (b == Blocks.LADDER) return Kind.LADDER;
        if (b == Blocks.BEEHIVE) return Kind.BEEHIVE;
        return null;
    }

    private static boolean enabled(Kind kind) {
        return switch (kind) {
            case CHEST, TRAPPED_CHEST -> Config.CHESTS.get();
            case BOOKSHELF, CHISELED_BOOKSHELF -> Config.BOOKSHELVES.get();
            case LADDER -> Config.LADDERS.get();
            case BEEHIVE -> Config.BEEHIVES.get();
        };
    }

    /** Woodworks first, then Quark. Empty means keep the block as it is. */
    private static Optional<Block> find(Kind kind, String wood) {
        if ((WOODS.contains(wood) || wood.contains(":")) && !WoodworksSettings.allows(kind.name())) {
            return Optional.empty();
        }

        // "namespace:type" is a modded wood, generated by Every Compat.
        if (wood.startsWith("minecraft:")) wood = wood.substring("minecraft:".length());
        String modded = wood;
        if (wood.indexOf(':') >= 0) return findOwn(kind, modded).or(() -> findModded(kind, modded));

        boolean chest = kind == Kind.CHEST || kind == Kind.TRAPPED_CHEST;
        // Woodworks calls its bamboo chest a closet.
        String container = wood.equals("bamboo") ? "closet" : "chest";
        String woodworks = switch (kind) {
            case CHEST -> wood + "_" + container;
            case TRAPPED_CHEST -> wood + "_trapped_" + container;
            case BOOKSHELF -> wood + "_bookshelf";
            case CHISELED_BOOKSHELF -> "chiseled_" + wood + "_bookshelf";
            case LADDER -> wood + "_ladder";
            case BEEHIVE -> wood + "_beehive";
        };
        Optional<Block> result = lookup("woodworks", woodworks);
        if (result.isEmpty() && kind == Kind.TRAPPED_CHEST) {
            result = lookup("woodworks", "trapped_" + wood + "_" + container);
        }
        if (result.isPresent() || !chest) return result;
        if (!WOODS.contains(wood) && !Config.QUARK_STONE_CHESTS.get()) return result;
        if (kind != Kind.TRAPPED_CHEST) return lookup("quark", wood + "_chest");
        String name = wood;
        return lookup("quark", name + "_trapped_chest").or(() -> lookup("quark", "trapped_" + name + "_chest"));
    }

    /** Blocks the wood's own mod ships, such as nomansland:willow_bookshelf. */
    private static Optional<Block> findOwn(Kind kind, String wood) {
        String[] parts = wood.split(":", 2);
        String mod = parts[0];
        String type = parts[1];
        return switch (kind) {
            case CHEST -> lookup(mod, type + "_chest").or(() -> lookup(mod, type + "_closet"));
            case TRAPPED_CHEST -> lookup(mod, type + "_trapped_chest")
                    .or(() -> lookup(mod, "trapped_" + type + "_chest"))
                    .or(() -> lookup(mod, type + "_trapped_closet"))
                    .or(() -> lookup(mod, "trapped_" + type + "_closet"));
            case BOOKSHELF -> lookup(mod, type + "_bookshelf");
            case CHISELED_BOOKSHELF -> lookup(mod, "chiseled_" + type + "_bookshelf");
            case LADDER -> lookup(mod, type + "_ladder");
            case BEEHIVE -> lookup(mod, type + "_beehive");
        };
    }

    /** Every Compat IDs look like everycomp:<module>/<wood mod>/<block>. */
    private static Optional<Block> findModded(Kind kind, String wood) {
        String[] parts = wood.split(":", 2);
        String folder = parts[0] + "/";
        String type = parts[1];
        return switch (kind) {
            // Woodworks closet (bamboo-like woods), then Woodworks chest, then Quark chest.
            case CHEST -> everyComp("abnww/" + folder + type + "_closet")
                    .or(() -> everyComp("abnww/" + folder + type + "_chest"))
                    .or(() -> everyComp("q/" + folder + type + "_chest"));
            case TRAPPED_CHEST -> everyComp("abnww/" + folder + type + "_trapped_closet")
                    .or(() -> everyComp("abnww/" + folder + "trapped_" + type + "_closet"))
                    .or(() -> everyComp("abnww/" + folder + type + "_trapped_chest"))
                    .or(() -> everyComp("abnww/" + folder + "trapped_" + type + "_chest"))
                    .or(() -> everyComp("q/" + folder + type + "_trapped_chest"))
                    .or(() -> everyComp("q/" + folder + "trapped_" + type + "_chest"));
            case BOOKSHELF -> everyComp("abnww/" + folder + type + "_bookshelf");
            case CHISELED_BOOKSHELF -> everyComp("abnww/" + folder + "chiseled_" + type + "_bookshelf");
            case LADDER -> everyComp("abnww/" + folder + type + "_ladder");
            case BEEHIVE -> everyComp("abnww/" + folder + type + "_beehive");
        };
    }

    private static Optional<Block> everyComp(String path) {
        return lookup("everycomp", path);
    }

    private static Optional<Block> lookup(String namespace, String path) {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath(namespace, path));
    }

    /** Wood configured for a structure piece containing pos, or null. */
    private static String structureWood(WorldGenRegion region, BlockPos pos) {
        StructureManager manager = region.getLevel().structureManager().forWorldGenRegion(region);
        Registry<Structure> registry = region.registryAccess().registryOrThrow(Registries.STRUCTURE);

        List<Holder<Structure>> here = new ArrayList<>();
        manager.getAllStructuresAt(pos).forEach((structure, refs) -> {
            List<StructureStart> starts = new ArrayList<>();
            manager.fillStartsForStructure(structure, refs, starts::add);
            for (StructureStart start : starts) {
                for (StructurePiece piece : start.getPieces()) {
                    if (piece.getBoundingBox().isInside(pos)) {
                        here.add(registry.wrapAsHolder(structure));
                        return;
                    }
                }
            }
        });
        String wood = woodFor(here);
        if (wood != null || here.isEmpty()) return wood;
        return biomeWoodAt(region, pos, Heightmap.Types.OCEAN_FLOOR_WG);
    }

    /**
     * The biome list at the block, then at the surface above it, then the surface biome's trees.
     * The surface keeps cave biomes from hiding the land above underground structures.
     */
    private static String biomeWoodAt(WorldGenLevel level, BlockPos pos, Heightmap.Types type) {
        int height = level.getHeight(type, pos.getX(), pos.getZ());
        Holder<Biome> surface = level.getBiome(new BlockPos(pos.getX(), height, pos.getZ()));
        return VehicleChests.listedWood(level.getBiome(pos))
                .or(() -> VehicleChests.listedWood(surface))
                .or(() -> VehicleChests.treeWood(surface))
                .orElse(null);
    }

    private static String woodFor(List<Holder<Structure>> here) {
        // Config order decides which wins where structures overlap.
        for (Map.Entry<String, String> entry : Config.structureWoods().entrySet()) {
            String key = entry.getKey();
            for (Holder<Structure> holder : here) {
                boolean match = key.startsWith("#")
                        ? holder.is(TagKey.create(Registries.STRUCTURE, ResourceLocation.parse(key.substring(1))))
                        : holder.unwrapKey().map(k -> k.location().toString().equals(key)).orElse(false);
                if (match) return entry.getValue();
            }
        }
        return null;
    }
}
