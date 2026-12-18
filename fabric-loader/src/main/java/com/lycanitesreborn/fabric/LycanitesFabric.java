package com.lycanitesreborn.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.Block;
import net.minecraft.block.FluidBlock;
import net.minecraft.item.BlockItem;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterials;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterials;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.text.Text;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.PlacedFeature;
import net.minecraft.fluid.Fluids;
import net.minecraft.world.World;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Fabric bootstrap kept separate from the NeoForge entrypoint during the API port. */
public final class LycanitesFabric implements ModInitializer {
    public static final String MOD_ID = "lycanitesreborn";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    static {
        OreConfig.load();
        DungeonConfig.load();
    }
    public static final EntityType<SprigganEntity> SPRIGGAN = Registry.register(
        Registries.ENTITY_TYPE,
        Identifier.of(MOD_ID, "spriggan"),
        FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, SprigganEntity::new)
            .dimensions(net.minecraft.entity.EntityDimensions.fixed(0.7f, 1.5f))
            .trackRangeBlocks(10)
            .build()
    );
    public static final EntityType<GrueEntity> GRUE = Registry.register(
        Registries.ENTITY_TYPE,
        Identifier.of(MOD_ID, "grue"),
        FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, GrueEntity::new)
            .dimensions(net.minecraft.entity.EntityDimensions.fixed(0.9f, 1.3f))
            .trackRangeBlocks(10)
            .build()
    );
    public static final EntityType<SilexEntity> SILEX = Registry.register(Registries.ENTITY_TYPE,
        Identifier.of(MOD_ID, "silex"), FabricEntityTypeBuilder.create(SpawnGroup.WATER_CREATURE, SilexEntity::new)
            .dimensions(net.minecraft.entity.EntityDimensions.fixed(0.85f, 0.65f)).trackRangeBlocks(10).build());
    public static final Item SILEX_SPAWN_EGG = Registry.register(Registries.ITEM,
        Identifier.of(MOD_ID, "silex_spawn_egg"), new SpawnEggItem(SILEX, 0x135382, 0xa5f8e9, new Item.Settings()));

    public static final Item SPRIGGAN_SPAWN_EGG = Registry.register(
        Registries.ITEM,
        Identifier.of(MOD_ID, "spriggan_spawn_egg"),
        new SpawnEggItem(SPRIGGAN, 0x6a8f3a, 0xd7b54a, new Item.Settings())
    );
    public static final Item GRUE_SPAWN_EGG = Registry.register(
        Registries.ITEM,
        Identifier.of(MOD_ID, "grue_spawn_egg"),
        new SpawnEggItem(GRUE, 0x171126, 0x8e4ed6, new Item.Settings())
    );
    public static final Item SUMMONING_STAFF = Registry.register(
        Registries.ITEM,
        Identifier.of(MOD_ID, "summoning_staff"),
        new SummoningStaffItem(new Item.Settings())
    );
    public static final Item ELEMENTAL_STAFF = Registry.register(
        Registries.ITEM,
        Identifier.of(MOD_ID, "elemental_staff"),
        new ElementalStaffItem(new Item.Settings())
    );
    public static final Item KRAKEN_SCALE = Registry.register(Registries.ITEM,
        Identifier.of(MOD_ID, "kraken_scale"), new Item(new Item.Settings()));
    public static final Item SCULK_HEART = Registry.register(Registries.ITEM, Identifier.of(MOD_ID,"sculk_heart"), new Item(new Item.Settings()));
    public static final Item VOID_CROWN = Registry.register(Registries.ITEM, Identifier.of(MOD_ID,"void_crown"), new Item(new Item.Settings()));
    public static final Item EMBER_CORE = Registry.register(Registries.ITEM, Identifier.of(MOD_ID,"ember_core"), new Item(new Item.Settings()));
    public static final Item KRAKEN_CORE = Registry.register(Registries.ITEM, Identifier.of(MOD_ID,"kraken_core"), new Item(new Item.Settings()));
    public static final Item KRAKEN_CUTLASS = Registry.register(Registries.ITEM, Identifier.of(MOD_ID,"kraken_cutlass"),
        new SwordItem(ToolMaterials.IRON, new Item.Settings().attributeModifiers(SwordItem.createAttributeModifiers(ToolMaterials.IRON, 5, -2.2f))));
    public static final Item ABYSSAL_PIKE = Registry.register(Registries.ITEM, Identifier.of(MOD_ID,"abyssal_pike"),
        new SwordItem(ToolMaterials.DIAMOND, new Item.Settings().attributeModifiers(SwordItem.createAttributeModifiers(ToolMaterials.DIAMOND, 6, -2.8f))));
    public static final Item KRAKEN_HARPOON = Registry.register(Registries.ITEM, Identifier.of(MOD_ID,"kraken_harpoon"),
        new SwordItem(ToolMaterials.DIAMOND, new Item.Settings().attributeModifiers(SwordItem.createAttributeModifiers(ToolMaterials.DIAMOND, 7, -2.9f))));
    public static final Item ABYSSAL_PEARL = Registry.register(Registries.ITEM, Identifier.of(MOD_ID,"abyssal_pearl"),
        new Item(new Item.Settings()));
    public static final Item STORMGLASS = Registry.register(Registries.ITEM, Identifier.of(MOD_ID,"stormglass"),
        new Item(new Item.Settings()));
    public static final Item KRAKEN_HELMET = registerArmor("kraken_helmet", ArmorItem.Type.HELMET);
    public static final Item KRAKEN_CHESTPLATE = registerArmor("kraken_chestplate", ArmorItem.Type.CHESTPLATE);
    public static final Item KRAKEN_LEGGINGS = registerArmor("kraken_leggings", ArmorItem.Type.LEGGINGS);
    public static final Item KRAKEN_BOOTS = registerArmor("kraken_boots", ArmorItem.Type.BOOTS);
    public static final Block INCUBATOR = Registry.register(
        Registries.BLOCK,
        Identifier.of(MOD_ID, "soul_incubator"),
        new IncubatorBlock(Block.Settings.create().strength(3.0f).requiresTool())
    );
    public static final Block SHADOW_ORE = Registry.register(Registries.BLOCK, Identifier.of(MOD_ID,"shadow_ore"),
        new Block(Block.Settings.copy(Blocks.DEEPSLATE_IRON_ORE).strength(4.5f).requiresTool().luminance(state -> 3)));
    public static final Item SHADOW_ORE_ITEM = registerBlockItem("shadow_ore", SHADOW_ORE);
    public static final Block EMBER_ORE = Registry.register(Registries.BLOCK, Identifier.of(MOD_ID,"ember_ore"),
        new Block(Block.Settings.copy(Blocks.NETHER_QUARTZ_ORE).strength(3.0f).requiresTool().luminance(state -> 5)));
    public static final Item EMBER_ORE_ITEM = registerBlockItem("ember_ore", EMBER_ORE);
    public static final Block END_ORE = Registry.register(Registries.BLOCK, Identifier.of(MOD_ID,"end_ore"),
        new Block(Block.Settings.copy(Blocks.END_STONE).strength(4.0f).requiresTool().luminance(state -> 5)));
    public static final Item END_ORE_ITEM = registerBlockItem("end_ore", END_ORE);
    public static final Item INCUBATOR_ITEM = Registry.register(
        Registries.ITEM,
        Identifier.of(MOD_ID, "soul_incubator"),
        new BlockItem(INCUBATOR, new Item.Settings())
    );
    public static final Block ACID = registerFluidBlock("acid", Fluids.WATER);
    public static final Block OOZE = registerFluidBlock("ooze", Fluids.WATER);
    public static final Block POISON = registerFluidBlock("poison", Fluids.WATER);
    public static final Block MOGLAVA = registerFluidBlock("moglava", Fluids.LAVA);
    public static final Item ACID_ITEM = registerBlockItem("acid", ACID);
    public static final Item OOZE_ITEM = registerBlockItem("ooze", OOZE);
    public static final Item POISON_ITEM = registerBlockItem("poison", POISON);
    public static final Item MOGLAVA_ITEM = registerBlockItem("moglava", MOGLAVA);
    private static final Item TAB_ICON = Registry.register(Registries.ITEM,
        Identifier.of(MOD_ID, "lycanites_reborn_icon"), new Item(new Item.Settings()));
    public static final ItemGroup MAIN_GROUP = Registry.register(Registries.ITEM_GROUP,
        Identifier.of(MOD_ID, "main"), FabricItemGroup.builder()
            .displayName(Text.translatable("itemGroup.lycanitesreborn.main"))
            .icon(() -> new ItemStack(TAB_ICON))
            .entries((context, entries) -> {
                for (Item item : Registries.ITEM) {
                    if (item != TAB_ICON && MOD_ID.equals(Registries.ITEM.getId(item).getNamespace())) {
                        entries.add(item);
                    }
                }
            })
            .build());

    private static Block registerFluidBlock(String name, net.minecraft.fluid.FlowableFluid fluid) {
        return Registry.register(Registries.BLOCK, Identifier.of(MOD_ID, name),
            new FluidBlock(fluid, Block.Settings.create().noCollision().strength(100.0f).dropsNothing()));
    }

    private static Item registerBlockItem(String name, Block block) {
        return Registry.register(Registries.ITEM, Identifier.of(MOD_ID, name),
            new BlockItem(block, new Item.Settings()));
    }

    private static Item registerArmor(String name, ArmorItem.Type type) {
        return Registry.register(Registries.ITEM, Identifier.of(MOD_ID, name),
            new ArmorItem(ArmorMaterials.DIAMOND, type, new Item.Settings().maxDamage(type.getMaxDamage(33))));
    }

    @Override
    public void onInitialize() {
        KrakenArmorEffects.register();
        DarkHealer.register();
        KrakenEncounter.register();
        LOGGER.info("Loading Lycanites Reborn for Minecraft 1.21.1");
        RebornFoods.register();
        CreatureCatalog.register();
        FabricDefaultAttributeRegistry.register(SILEX, PathAwareEntity.createMobAttributes()
            .add(EntityAttributes.GENERIC_MAX_HEALTH, 8).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.35));
        FabricDefaultAttributeRegistry.register(SPRIGGAN, HostileEntity.createHostileAttributes()
            .add(EntityAttributes.GENERIC_MAX_HEALTH, 20.0)
            .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.25)
            .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 4.0));
        FabricDefaultAttributeRegistry.register(GRUE, HostileEntity.createHostileAttributes()
            .add(EntityAttributes.GENERIC_MAX_HEALTH, 16.0)
            .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.30)
            .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 3.0));
        registerFluidFeatures("acid", "has_acid_pools");
        registerFluidFeatures("ooze", "has_ooze_pools");
        registerFluidFeatures("poison", "has_poison_pools");
        registerFluidFeatures("moglava", "has_moglava_pools");
        ProceduralDungeons.register();
        VillageOutposts.register();
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld().and(ctx -> OreConfig.shadow), GenerationStep.Feature.UNDERGROUND_ORES,
            RegistryKey.of(RegistryKeys.PLACED_FEATURE, Identifier.of(MOD_ID,"shadow_ore")));
        BiomeModifications.addFeature(BiomeSelectors.foundInTheNether().and(ctx -> OreConfig.ember), GenerationStep.Feature.UNDERGROUND_ORES,
            RegistryKey.of(RegistryKeys.PLACED_FEATURE, Identifier.of(MOD_ID,"ember_ore")));
        BiomeModifications.addFeature(BiomeSelectors.foundInTheEnd().and(ctx -> OreConfig.end), GenerationStep.Feature.UNDERGROUND_ORES,
            RegistryKey.of(RegistryKeys.PLACED_FEATURE, Identifier.of(MOD_ID,"end_ore")));
    }

    private static void registerFluidFeatures(String fluid, String biomeTag) {
        var selector = BiomeSelectors.tag(net.minecraft.registry.tag.TagKey.of(RegistryKeys.BIOME,
            Identifier.of(MOD_ID, biomeTag)));
        RegistryKey<PlacedFeature> lake = RegistryKey.of(RegistryKeys.PLACED_FEATURE,
            Identifier.of(MOD_ID, fluid + "_lake"));
        BiomeModifications.addFeature(selector, GenerationStep.Feature.LAKES, lake);
    }

    public static final class SprigganEntity extends PathAwareEntity {
        private int grovePulse;
        SprigganEntity(EntityType<? extends PathAwareEntity> type, World world) {
            super(type, world);
        }

        @Override
        public void tick() {
            super.tick();
            if (getWorld().isClient || ++grovePulse < 100) return;
            grovePulse = 0;
            var below = getWorld().getBlockState(getBlockPos().down()).getBlock();
            if (below == Blocks.GRASS_BLOCK || below == Blocks.MOSS_BLOCK || below == Blocks.MOSS_CARPET) {
                if (getHealth() < getMaxHealth()) heal(1.0f);
                if (getWorld().isNight()) addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                    net.minecraft.entity.effect.StatusEffects.SPEED, 50, 0, true, false));
            }
        }

        @Override
        protected void initGoals() {
            CreatureTargets.register(this, targetSelector, "spriggan");
            goalSelector.add(0, new SwimGoal(this));
            goalSelector.add(2, new MeleeAttackGoal(this, 1.0, false));
            targetSelector.add(1, new net.minecraft.entity.ai.goal.RevengeGoal(this));
            goalSelector.add(7, new WanderAroundFarGoal(this, 1.0));
            goalSelector.add(8, new LookAtEntityGoal(this, PlayerEntity.class, 8.0f));
        }
    }

    public static final class GrueEntity extends PathAwareEntity {
        private int shadowPulse;
        GrueEntity(EntityType<? extends PathAwareEntity> type, World world) {
            super(type, world);
        }

        @Override
        public void tick() {
            super.tick();
            if (getWorld().isClient || ++shadowPulse < 20) return;
            shadowPulse = 0;
            var target = getTarget();
            if (target == null || !target.isAlive()) return;
            int light = getWorld().getLightLevel(getBlockPos());
            if (light <= 4 && squaredDistanceTo(target) <= 144) {
                addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                    net.minecraft.entity.effect.StatusEffects.SPEED, 30, 0, true, false));
            } else if (light >= 12) {
                setTarget(null);
            }
        }

        @Override
        protected void initGoals() {
            CreatureTargets.register(this, targetSelector, "grue");
            goalSelector.add(0, new SwimGoal(this));
            goalSelector.add(2, new MeleeAttackGoal(this, 1.2, true));
            targetSelector.add(1, new net.minecraft.entity.ai.goal.RevengeGoal(this));
            goalSelector.add(7, new WanderAroundFarGoal(this, 1.1));
            goalSelector.add(8, new LookAtEntityGoal(this, PlayerEntity.class, 10.0f));
        }
    }
}
