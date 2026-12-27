package com.biem.woodswap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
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
        return replace(state, kind -> WoodworksSettings.allowsInVillage(region, pos, kind),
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
                BlockState next = replace(old,
                        kind -> !village || WoodworksSettings.allowsInVillages(kind), () -> wood);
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

    private static BlockState replace(BlockState state, Predicate<String> villageAllows,
                                      Supplier<String> structureWood) {
        Block block = state.getBlock();
        Kind kind = vanillaKind(block);
        String quarkWood = null;

        // If Quark already swapped in a wooden variant, hand it back to Woodworks.
        if (kind == null && state.hasBlockEntity() && ModList.get().isLoaded("quark")) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (id.getNamespace().equals("quark") && id.getPath().endsWith("_chest")) {
                boolean trapped = id.getPath().startsWith("trapped_");
                String wood = id.getPath().substring(trapped ? 8 : 0, id.getPath().length() - 6);
                if (WOODS.contains(wood)) {
                    kind = trapped ? Kind.TRAPPED_CHEST : Kind.CHEST;
                    quarkWood = wood;
                }
            }
        }
        if (kind == null || !enabled(kind)) return state;
        if (!villageAllows.test(kind.name())) return state;

        String wood = structureWood.get();
        if (wood == null) wood = quarkWood != null ? quarkWood : Config.DEFAULT_WOOD.get();
        if (wood.startsWith("minecraft:")) wood = wood.substring("minecraft:".length());

        Optional<Block> target = find(kind, wood);

        if (target.isEmpty() && !WOODS.contains(wood)) target = find(kind, Config.DEFAULT_WOOD.get());
        if (target.isEmpty() && quarkWood != null && ModList.get().isLoaded("woodworks")) {
            target = Optional.of(kind == Kind.TRAPPED_CHEST ? Blocks.TRAPPED_CHEST : Blocks.CHEST);
        }
        return target.map(b -> b.withPropertiesOf(state)).orElse(state);
    }

    /** Block for a player-placed vanilla chest, or empty to leave it alone. */
    public static Optional<Block> placedChest(Block block) {
        Kind kind = vanillaKind(block);
        if ((kind != Kind.CHEST && kind != Kind.TRAPPED_CHEST)
                || !Config.CHESTS.get() || !Config.PLAYER_CHESTS.get()) return Optional.empty();
        return find(kind, Config.DEFAULT_WOOD.get());
    }

    /** Block state for the spawn bonus chest. */
    public static BlockState bonusChest(BlockState state) {
        if (!Config.CHESTS.get()) return state;
        return chestFor(Config.BONUS_CHEST_WOOD.get())
                .or(() -> chestFor("oak"))
                .map(b -> b.withPropertiesOf(state))
                .orElse(state);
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
        if (wood.indexOf(':') >= 0) return findModded(kind, wood);

        boolean chest = kind == Kind.CHEST || kind == Kind.TRAPPED_CHEST;
        // Woodworks calls its bamboo chest a closet.
        String container = wood.equals("bamboo") ? "closet" : "chest";
        String woodworks = switch (kind) {
            case CHEST -> wood + "_" + container;
            case TRAPPED_CHEST -> "trapped_" + wood + "_" + container;
            case BOOKSHELF -> wood + "_bookshelf";
            case CHISELED_BOOKSHELF -> "chiseled_" + wood + "_bookshelf";
            case LADDER -> wood + "_ladder";
            case BEEHIVE -> wood + "_beehive";
        };
        Optional<Block> result = lookup("woodworks", woodworks);
        if (result.isPresent() || !chest) return result;
        if (!WOODS.contains(wood) && !Config.QUARK_STONE_CHESTS.get()) return result;
        return lookup("quark", (kind == Kind.TRAPPED_CHEST ? "trapped_" : "") + wood + "_chest");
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
            case TRAPPED_CHEST -> everyComp("abnww/" + folder + "trapped_" + type + "_closet")
                    .or(() -> everyComp("abnww/" + folder + "trapped_" + type + "_chest"))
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
        return woodFor(here);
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
