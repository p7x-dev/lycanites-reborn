package com.lycanitesreborn;

import com.lycanitesreborn.client.gui.screen.block.EquipmentForgeScreen;
import com.lycanitesreborn.client.gui.screen.block.EquipmentInfuserScreen;
import com.lycanitesreborn.client.gui.screen.block.EquipmentStationScreen;
import com.lycanitesreborn.client.gui.screen.block.SummoningPedestalScreen;
import com.lycanitesreborn.client.gui.screen.creature.CreatureInventoryScreen;
import com.lycanitesreborn.client.manager.ClientManager;
import com.lycanitesreborn.core.data.info.ModInfo;
import com.lycanitesreborn.core.data.info.ObjectLists;
import com.lycanitesreborn.core.manager.EffectManager;
import com.lycanitesreborn.core.event.GameEventListener;
import com.lycanitesreborn.core.data.info.altar.AltarInfo;
import com.lycanitesreborn.core.data.info.creature.CreatureInfo;
import com.lycanitesreborn.core.event.RegistryEvents;
import com.lycanitesreborn.core.manager.*;
import com.lycanitesreborn.core.network.proxy.ClientProxy;
import com.lycanitesreborn.client.manager.ModelManager;
import com.lycanitesreborn.client.manager.TextureManager;
import com.lycanitesreborn.core.manager.CommandManager;
import com.lycanitesreborn.core.compatibility.OculusCompat;
import com.lycanitesreborn.core.data.config.CoreConfig;
import com.lycanitesreborn.core.container.block.EquipmentForgeContainer;
import com.lycanitesreborn.core.container.block.EquipmentInfuserContainer;
import com.lycanitesreborn.core.container.block.EquipmentStationContainer;
import com.lycanitesreborn.core.container.block.SummoningPedestalContainer;
import com.lycanitesreborn.core.container.creature.CreatureContainer;
import com.lycanitesreborn.core.manager.DungeonManager;
import com.lycanitesreborn.core.entity.util.EntityFactory;
import com.lycanitesreborn.core.block.Material;
import com.lycanitesreborn.core.data.loaders.FileLoader;
import com.lycanitesreborn.core.data.loaders.StreamLoader;
import com.lycanitesreborn.core.manager.ProjectileManager;
import com.lycanitesreborn.core.item.consumable.holiday.ItemHalloweenTreat;
import com.lycanitesreborn.core.item.consumable.holiday.ItemWinterGift;
import com.lycanitesreborn.core.manager.EquipmentPartManager;
import com.lycanitesreborn.core.event.MobEventListener;
import com.lycanitesreborn.core.network.proxy.IProxy;
import com.lycanitesreborn.core.network.proxy.ServerProxy;
import com.lycanitesreborn.core.entity.spawner.StructureSpawnInjector;
import com.lycanitesreborn.core.event.SpawnerEventListener;
import com.lycanitesreborn.core.worldgen.data.WorldgenJsonDumper;
import com.lycanitesreborn.core.worldgen.structure.DungeonVirtualPack;
import com.lycanitesreborn.core.worldgen.structure.ModStructureTypes;
import com.lycanitesreborn.core.worldgen.structure.ModStructurePieceTypes;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;
import net.minecraftforge.fml.event.lifecycle.InterModProcessEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import static com.lycanitesreborn.core.util.helpers.LMHelperClass.fixMaxHealth;

@Mod(LycanitesReborn.MODID)
@Mod.EventBusSubscriber(modid = LycanitesReborn.MODID)
public class LycanitesReborn {
    public static final Logger LOGGER = LogManager.getLogger();

    public static final String MODID = "lycanitesreborn";
    public static final String name = "Lycanites Reborn";
    public static final String versionNumber = "2.3.3.4";
    public static final String versionMC = "1.20.1";
    public static final String version = versionNumber + " - MC " + versionMC;
    public static final String website = "https://lycanitesreborn.com";
    public static final String serviceAPI = "https://service.lycanitesreborn.com/api/v1";
    public static final String twitter = "https://twitter.com/Lycanite05";
    public static final String patreon = "https://www.patreon.com/lycanite";
    public static final String guilded = "https://www.guilded.gg/i/jpLvd6J2";
    public static final String discord = "https://discord.gg/bFpV3z4";

    public static final PacketManager PACKET_MANAGER = new PacketManager();

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.Keys.ITEMS, MODID);
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.Keys.BLOCKS, MODID);
    // TODO: move projectile registries to RegistryEvents
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister
            .create(ForgeRegistries.Keys.ENTITY_TYPES, MODID);

    public static EffectManager effectManager;

    public static ModInfo modInfo;
    public static boolean configReady = false;
    public static boolean earlyDebug = false;
    // Proxy:
    public static IProxy PROXY = DistExecutor.safeRunForDist(() -> ClientProxy::new, () -> ServerProxy::new);

    /**
     * Constructor
     **/

    public LycanitesReborn() {
        modInfo = new ModInfo(this, name, 1000);

        CoreConfig.buildSpec();
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, CoreConfig.SPEC);

        FileLoader.initAll(modInfo.modid);
        StreamLoader.initAll(modInfo.modid);

        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ITEMS.register(modEventBus);
        BLOCKS.register(modEventBus);
        ENTITY_TYPES.register(modEventBus);
        WorldGenManager.register(modEventBus);
        ObjectManager.registerContainers(modEventBus);

        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::clientSetup);
        modEventBus.addListener(this::addPackFinders);
        modEventBus.addListener(this::enqueueIMC);
        modEventBus.addListener(this::processIMC);
        modEventBus.addListener(GameEventListener::onRegisterCapabilities);
        modEventBus.register(RegistryEvents.getInstance());

        PROXY.registerEvents();
        ItemManager.register(modEventBus);

        MinecraftForge.EVENT_BUS.register(SpawnerEventListener.getInstance());
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(CommandManager.getInstance());
        MinecraftForge.EVENT_BUS.register(new GameEventListener());
        MinecraftForge.EVENT_BUS.register(MobEventManager.getInstance());
        MinecraftForge.EVENT_BUS.register(MobEventListener.getInstance());
        MinecraftForge.EVENT_BUS.register(StructureSpawnInjector.getInstance());

        PACKET_MANAGER.register();

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            try {
                Class<?> lib = Class.forName("net.liopyu.dyntopolib.DyntopoLib");
                lib.getMethod("register", IEventBus.class).invoke(null, modEventBus);
                Class<?> shapes = Class.forName("net.liopyu.dyntopolib.LycanitesShapes");
                shapes.getMethod("register").invoke(null);
            } catch (ClassNotFoundException ignored) {
                // dyntopolib not present — editor unavailable, mod runs fine
            } catch (ReflectiveOperationException e) {
                LOGGER.warn("DyntopoLib found but failed to initialize", e);
            }
        });

        this.loadContent();
    }

    public static void registryObjects() {
        // Blocks and Items:
        ItemManager.getInstance().startup(modInfo);
        // Equipment Parts:
        EquipmentPartManager.getInstance().loadAllFromJson(modInfo);
        // Creatures:
        CreatureManager.getInstance().startup(modInfo);
        // Projectiles:
        ProjectileManager.getInstance().startup(modInfo);
    }

    /**
     * Some initialization must be done after registries have been initialized so we
     * do them on common setup
     */
    public static void loadValues() {
        var creatureManager = CreatureManager.getInstance();
        for (CreatureInfo creatureInfo : creatureManager.creatures.values()) {
            ResourceLocation id = new ResourceLocation(LycanitesReborn.MODID, creatureInfo.getName());
            EntityType<?> t = ForgeRegistries.ENTITY_TYPES.getValue(id);
            if (t == null || !id.equals(ForgeRegistries.ENTITY_TYPES.getKey(t)))
                continue;
            creatureInfo.entityType = (EntityType<? extends LivingEntity>) t;
            EntityFactory.getInstance().addEntityType(creatureInfo.entityType, creatureInfo.entityConstructor,
                    creatureInfo.getName());
            creatureInfo.init();
        }
        ProjectileManager.getInstance().bindRegisteredTypes();
    }

    // Content Loading:
    public void loadContent() {
        // Elements:
        ElementManager.getInstance().loadAllFromJson(modInfo);

        // Vanilla Item Lists:
        ObjectLists.createVanillaLists();

        // Mob Effects:
        effectManager = EffectManager.getInstance();

        // Registry Objects (creatures must load before spawners so MobSpawn can resolve creature IDs):
        LycanitesReborn.registryObjects();

        // Spawners:
        SpawnerManager.getInstance().loadAllFromJson(modInfo);

        // Structure Spawn Injection (replaces tick-based StructureSpawnLocation):
        StructureSpawnInjector.getInstance().loadAllFromJson(modInfo);

        // Altars:
        AltarInfo.createAltars();

        // Mob Events:
        MobEventManager.getInstance().loadAllFromJson(modInfo);

        // Dungeons:
        DungeonManager.getInstance().loadAllFromJson(modInfo);

        // Treat Lists:
        ItemHalloweenTreat.createObjectLists();
        ItemWinterGift.createObjectLists();

        // World Gen:
        WorldGenManager.getInstance().setupFluidFeatures();
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        configReady = true;
        ObjectManager.setCurrentModInfo(modInfo);
        this.loadConfigs();
        // Initialize Material block lists
        Material.init();
        // Fix Health Limit:
        fixMaxHealth();
        // Mod Support:
        OculusCompat.init();
        loadValues();

        event.enqueueWork(() -> {
            ModStructureTypes.init();
            ModStructurePieceTypes.init();

            WorldGenManager.getInstance().setupFluidFeatures();
            WorldgenJsonDumper.dumpIfDev();
        });
    }

    /**
     * Registers a virtual datapack that dynamically generates worldgen structure,
     * structure_set, and biome tag JSONs from dungeon schematic configs.
     * This replaces the hard-coded JSON files and allows full customization
     * of dungeon biome placement through the schematic condition configs.
     */
    private void addPackFinders(final AddPackFindersEvent event) {
        if (event.getPackType() == PackType.SERVER_DATA) {
            event.addRepositorySource(consumer -> {
                Pack.ResourcesSupplier supplier = id -> new DungeonVirtualPack(id);

                Pack pack = Pack.readMetaAndCreate(
                        "lycanitesreborn_dynamic_dungeons",
                        Component.literal("Lycanites Reborn Dynamic Dungeons"),
                        true,
                        supplier,
                        PackType.SERVER_DATA,
                        Pack.Position.TOP,
                        PackSource.BUILT_IN
                );

                if (pack != null) {
                    consumer.accept(pack);
                }
            });
        }
    }

    @SubscribeEvent
    public void clientSetup(final FMLClientSetupEvent event) {
        ClientManager.getInstance().initLanguageManager();
        ClientManager.getInstance().registerEvents();
        TextureManager.getInstance().createTextures(modInfo);
        ModelManager.getInstance().createModels();
        ClientManager.getInstance().initBlockRenderTypes();
        // New menu screen registration
        event.enqueueWork(
                () -> {
                    MenuScreens.register(CreatureContainer.TYPE, CreatureInventoryScreen::new);
                    MenuScreens.register(SummoningPedestalContainer.TYPE, SummoningPedestalScreen::new);
                    MenuScreens.register(EquipmentForgeContainer.TYPE, EquipmentForgeScreen::new);
                    MenuScreens.register(EquipmentInfuserContainer.TYPE, EquipmentInfuserScreen::new);
                    MenuScreens.register(EquipmentStationContainer.TYPE, EquipmentStationScreen::new);
                });

    }

    public void loadConfigs() {
        ItemManager.getInstance().loadConfig();
        CreatureManager.getInstance().loadConfig();
        MobEventManager.getInstance().loadConfig();
        AltarInfo.loadGlobalSettings();
    }

    private void enqueueIMC(final InterModEnqueueEvent event) {
        // Example code to dispatch IMC to another mod
        // InterModComms.sendTo("modif", "methodname", () -> { LOGGER.info("Hello world
        // from the MDK"); return "Hello world";});
    }

    private void processIMC(final InterModProcessEvent event) {
        // Example code to receive and process InterModComms from other mods
        // LOGGER.info("Got IMC {}",
        // event.getIMCStream().map(m->m.getMessageSupplier().get()).collect(Collectors.toList()));
    }
}
