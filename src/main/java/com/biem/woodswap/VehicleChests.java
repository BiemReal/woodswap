package com.biem.woodswap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.ChestBoat;
import net.minecraft.world.entity.vehicle.MinecartChest;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.RandomBooleanFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.RandomFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleRandomFeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import java.util.LinkedHashMap;
import java.util.Map;
import net.neoforged.fml.ModList;

import java.util.Optional;

/** Gives generated chest minecarts and chest boats a biome-based chest, using Boatload. */
public final class VehicleChests {
    public static void apply(WorldGenRegion region, Entity entity) {
        boolean cart = entity instanceof MinecartChest;
        if (!cart && !(entity instanceof ChestBoat)) return;

        if (!(cart ? VehicleConfig.MINECARTS : VehicleConfig.CHEST_BOATS).get()) return;
        var component = BuiltInRegistries.DATA_COMPONENT_TYPE
                .getOptional(ResourceLocation.fromNamespaceAndPath("boatload", "chest"));
        if (component.isEmpty()) return;

        BlockPos pos = entity.blockPosition();
        int surface = region.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, pos.getX(), pos.getZ());
        Holder<Biome> biome = region.getBiome(new BlockPos(pos.getX(), surface, pos.getZ()));
        String fallback = Replacer.defaultWood(region.getLevel().dimension());
        Optional<Block> chest = Replacer.chestFor(wood(biome, fallback));
        if (chest.isEmpty()) chest = Replacer.chestFor(fallback);
        if (chest.isEmpty()) chest = Replacer.chestFor(Config.DEFAULT_WOOD.get());
        if (chest.isEmpty()) return;

        ItemStack stack = new ItemStack(cart ? Items.CHEST_MINECART : Items.OAK_CHEST_BOAT);
        set(region, stack, component.get(), new ItemStack(chest.get()));
        EntityType.createDefaultStackConfig(region.getLevel(), stack, null).accept(entity);
    }

    /** Boatload's component is encoded like a plain item stack, so build it through its codec. */
    private static <T> void set(WorldGenRegion region, ItemStack target, DataComponentType<T> type, ItemStack chest) {
        CompoundTag tag = (CompoundTag) chest.save(region.registryAccess());
        type.codecOrThrow()
                .parse(region.registryAccess().createSerializationContext(NbtOps.INSTANCE), tag)
                .result()
                .ifPresent(value -> target.set(type, value));
    }

    private static void addTrees(PlacedFeature placed, double chance, Map<String, Double> chances) {
        var config = placed.feature().value().config();
        if (config instanceof TreeConfiguration tree) {
            Block log = tree.trunkProvider.getState(RandomSource.create(0), BlockPos.ZERO).getBlock();
            woodOf(log).ifPresent(wood -> chances.merge(wood, chance, Double::sum));
        } else if (config instanceof RandomFeatureConfiguration random) {
            double left = chance;
            for (var option : random.features) {
                addTrees(option.feature.value(), left * option.chance, chances);
                left *= 1 - option.chance;
            }
            addTrees(random.defaultFeature.value(), left, chances);
        } else if (config instanceof SimpleRandomFeatureConfiguration simple) {
            double each = chance / simple.features.size();
            simple.features.forEach(option -> addTrees(option.value(), each, chances));
        } else if (config instanceof RandomBooleanFeatureConfiguration either) {
            addTrees(either.featureTrue.value(), chance / 2, chances);
            addTrees(either.featureFalse.value(), chance / 2, chances);
        }
    }

    private static String wood(Holder<Biome> biome, String fallback) {
        return listedWood(biome).or(() -> treeWood(biome)).orElse(fallback);
    }

    /** Wood listed for this biome in biomeWoods. */
    static Optional<String> listedWood(Holder<Biome> biome) {
        String id = biome.unwrapKey().map(k -> k.location().toString()).orElse("");
        for (String entry : Config.BIOMES.get()) {
            String[] parts = entry.split("=");
            if (parts.length == 2 && parts[0].trim().equals(id)) return Optional.of(parts[1].trim());
        }
        return Optional.empty();
    }

    /** Most common tree wood of the biome, or empty if detection is off or it has no trees. */
    static Optional<String> treeWood(Holder<Biome> biome) {
        if (!Config.DETECT_TREES.get()) return Optional.empty();
        Map<String, Double> chances = new LinkedHashMap<>();
        biome.value().getGenerationSettings().features().forEach(step ->
                step.forEach(placed -> addTrees(placed.value(), 1.0, chances)));
        return chances.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey);
    }

    private static Optional<String> woodOf(Block log) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(log);
        String path = id.getPath();
        if (!path.endsWith("_log") && !path.endsWith("_stem")) return Optional.empty();
        String type = path.substring(0, path.lastIndexOf('_'));
        return Optional.of(id.getNamespace().equals("minecraft") ? type : id.getNamespace() + ":" + type);
    }
}
