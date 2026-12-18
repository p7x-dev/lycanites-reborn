package com.lycanitesreborn.fabric;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/** A rare hunter shelter placed directly during terrain generation, including open village lots. */
final class VillageOutposts extends Feature<DefaultFeatureConfig> {
    private static final Feature<DefaultFeatureConfig> FEATURE = Registry.register(Registries.FEATURE,
        Identifier.of(LycanitesFabric.MOD_ID, "village_outpost"), new VillageOutposts());

    private VillageOutposts() { super(DefaultFeatureConfig.CODEC); }

    static void register() {
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Feature.SURFACE_STRUCTURES,
            RegistryKey.of(RegistryKeys.PLACED_FEATURE, Identifier.of(LycanitesFabric.MOD_ID, "village_outpost")));
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        if (world.toServerWorld().getRegistryKey() != World.OVERWORLD) return false;
        BlockPos origin = context.getOrigin();
        if (!world.getWorldBorder().contains(origin)) return false;
        for (int dx : new int[] {-4, 0, 4}) for (int dz : new int[] {-4, 0, 4}) {
            BlockPos check = origin.add(dx, 0, dz);
            if (!world.isValidForSetBlock(check) || !world.getBlockState(check.down()).isSolidBlock(world, check.down())) return false;
        }
        Block ground = world.getBlockState(origin.down()).getBlock();
        if (ground != Blocks.GRASS_BLOCK && ground != Blocks.DIRT && ground != Blocks.COARSE_DIRT
                && ground != Blocks.PODZOL && ground != Blocks.GRAVEL && ground != Blocks.DIRT_PATH) return false;
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) for (int y = 0; y <= 4; y++) {
            BlockPos pos = origin.add(x, y, z);
            if (!world.isValidForSetBlock(pos)) return false;
            if (y > 0 && !world.getBlockState(pos).isAir() && !world.getBlockState(pos).isReplaceable()) return false;
        }
        build(world, origin, context.getRandom().nextLong());
        return true;
    }

    private static void build(StructureWorldAccess world, BlockPos origin, long seed) {
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++)
            world.setBlockState(origin.add(x, 0, z), Blocks.COBBLESTONE.getDefaultState(), Block.NOTIFY_LISTENERS);
        for (int x : new int[] {-2, 2}) for (int z : new int[] {-2, 2}) for (int y = 1; y <= 3; y++)
            world.setBlockState(origin.add(x, y, z), Blocks.SPRUCE_LOG.getDefaultState(), Block.NOTIFY_LISTENERS);
        for (int x = -1; x <= 1; x++) {
            world.setBlockState(origin.add(x, 1, -2), Blocks.SPRUCE_PLANKS.getDefaultState(), Block.NOTIFY_LISTENERS);
            world.setBlockState(origin.add(x, 2, -2), Blocks.SPRUCE_PLANKS.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        for (int z : new int[] {-1, 0, 1}) for (int side : new int[] {-2, 2})
            world.setBlockState(origin.add(side, 2, z), Blocks.SPRUCE_PLANKS.getDefaultState(), Block.NOTIFY_LISTENERS);
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++)
            world.setBlockState(origin.add(x, 4, z), Blocks.SPRUCE_PLANKS.getDefaultState(), Block.NOTIFY_LISTENERS);
        world.setBlockState(origin.add(-1, 3, 0), Blocks.LANTERN.getDefaultState(), Block.NOTIFY_LISTENERS);
        world.setBlockState(origin.add(1, 1, 1), Blocks.CRAFTING_TABLE.getDefaultState(), Block.NOTIFY_LISTENERS);
        BlockPos chest = origin.add(0, 1, -1);
        world.setBlockState(chest, Blocks.CHEST.getDefaultState(), Block.NOTIFY_LISTENERS);
        if (world.getBlockEntity(chest) instanceof ChestBlockEntity blockEntity)
            blockEntity.setLootTable(RegistryKey.of(RegistryKeys.LOOT_TABLE,
                Identifier.of(LycanitesFabric.MOD_ID, "chests/village_outpost")), seed);
    }
}
