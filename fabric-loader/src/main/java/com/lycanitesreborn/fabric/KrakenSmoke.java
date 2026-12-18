package com.lycanitesreborn.fabric;

import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.resource.DataConfiguration;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.*;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.gen.GeneratorOptions;
import net.minecraft.world.gen.WorldPresets;
import net.minecraft.world.gen.chunk.*;
import net.minecraft.world.level.LevelInfo;

/** Opt-in runClient probe. Creates its own ocean save, never opens an existing world. */
final class KrakenSmoke {
    private static final String SAVE = "Kraken-" + System.currentTimeMillis();
    private static boolean started;
    private static volatile String shot;
    private static volatile boolean ready;
    private static int frame;
    private static volatile boolean visible;
    private static int waitTicks;

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            client.options.pauseOnLostFocus = false;
            client.options.getFov().setValue(100);
            if (!started && client.getOverlay() == null && client.currentScreen != null && client.world == null) {
                started = true;
                var info = new LevelInfo(SAVE, GameMode.CREATIVE, false, Difficulty.NORMAL, true,
                    new GameRules(), DataConfiguration.SAFE_MODE);
                client.createIntegratedServerLoader().createAndStart(SAVE,info,
                    new GeneratorOptions(345,false,false), registries -> {
                        var ocean = registries.get(RegistryKeys.BIOME).entryOf(BiomeKeys.OCEAN);
                        var flat = new FlatChunkGeneratorConfig(Optional.empty(), ocean, List.of());
                        flat.getLayers().add(new FlatChunkGeneratorLayer(1, Blocks.BEDROCK));
                        flat.getLayers().add(new FlatChunkGeneratorLayer(124, Blocks.STONE));
                        flat.getLayers().add(new FlatChunkGeneratorLayer(3, Blocks.WATER));
                        flat.updateLayerBlocks();
                        return WorldPresets.createDemoOptions(registries).with(registries, new FlatChunkGenerator(flat));
                    }, client.currentScreen);
            }
            if (client.player == null || client.currentScreen != null || client.getOverlay() != null) return;
            ready = true;
            if (!visible && client.world != null) {
                for (var entity : client.world.getEntities()) {
                    if (entity instanceof KrakenEntity && entity.age >= 125) {
                        visible = true;
                        LycanitesFabric.LOGGER.info("Kraken client at {}, camera at {}", entity.getPos(), client.player.getPos());
                    }
                }
            }
            String name = shot;
            if (name != null) {
                ScreenshotRecorder.saveScreenshot(client.runDirectory, name+".png", client.getFramebuffer(),
                    message -> LycanitesFabric.LOGGER.info("Kraken image {}", message.getString()));
                shot = null;
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(KrakenSmoke::step);
    }

    private static void use(ServerPlayerEntity p, BlockPos pos) {
        p.interactionManager.interactBlock(p,p.getServerWorld(),p.getMainHandStack(),Hand.MAIN_HAND,
            new BlockHitResult(Vec3d.ofCenter(pos),Direction.NORTH,pos,false));
    }

    private static void check(boolean ok, String context) {
        if (!ok) throw new IllegalStateException("Kraken smoke failed: "+context);
    }

    private static void earned(ServerPlayerEntity p, String name) {
        var entry = p.getServerWorld().getServer().getAdvancementLoader().get(KrakenEncounter.id("dungeon/"+name));
        check(entry != null && p.getAdvancementTracker().getProgress(entry).isDone(), name);
    }

    private static void step(MinecraftServer server) {
        if (!ready || !SAVE.equals(server.getSaveProperties().getLevelName())
                || server.getPlayerManager().getPlayerList().isEmpty() || shot != null) return;
        var p = server.getPlayerManager().getPlayerList().getFirst();
        var ocean = server.getOverworld();
        var inside = server.getWorld(KrakenEncounter.INSIDE);
        var state = KrakenState.get(server);
        var data = state.data;
        if (frame == 169 && !visible) {
            check(++waitTicks < 900, "Kraken never reached the client");
            return;
        }
        switch (++frame) {
            case 1 -> {
                check(inside != null && p.isCreative(), "creative world and interior");
                p.getAbilities().flying = true;
                p.sendAbilitiesUpdate();
                p.teleport(ocean,.5,75,149.5,180,-7);
                data.putLong("Anchor",new BlockPos(0,64,0).asLong());
                data.putInt("Facing",Direction.SOUTH.getHorizontal());
                data.putString("World",ocean.getRegistryKey().getValue().toString());
                state.markDirty();
            }
            case 170 -> shot = "01-surface";
            case 185 -> p.teleport(ocean,.5,73,86,180,-5);
            case 225 -> shot = "01-mouth";
            case 230 -> p.teleport(ocean,.5,65,54.5,180,0);
            case 260 -> {
                check(p.getServerWorld() == inside,"portal");
                earned(p,"holy_diver");
                p.teleport(inside,.5,65,6,0,16);
            }
            case 280 -> shot = "02-throat";
            case 300 -> p.teleport(inside,13,65,16,0,0);
            case 340 -> shot = "03-air";
            case 360 -> p.teleport(inside,.5,65,40,0,0);
            case 400 -> shot = "04-arena";
            case 420 -> {
                p.teleport(inside,.5,65,48,0,10);
                use(p,KrakenDungeon.CHEST);
                check(data.containsUuid("Heart"),"chest");
                p.teleport(inside,.5,65,42,0,0);
            }
            case 475 -> shot = "05-heart";
            case 500 -> {
                p.teleport(inside,.5,65,-2,180,0);
                use(p,KrakenDungeon.EXIT);
            }
            case 530 -> {
                earned(p,"unholy_confessions");
                check(p.getServerWorld() == ocean,"retreat");
                p.teleport(ocean,.5,65,54.5,180,0);
            }
            case 560 -> {
                check(p.getServerWorld() == inside,"return");
                p.teleport(inside,.5,65,47,0,0);
            }
            case 610 -> {
                var heart = (KrakenHeart)inside.getEntity(data.getUuid("Heart"));
                check(heart != null,"heart persists");
                heart.damage(p.getDamageSources().playerAttack(p),1000);
            }
            case 650 -> {
                earned(p,"to_die_for");
                earned(p,"one_step_closer");
                check(p.getServerWorld() == ocean && ocean.getEntity(data.getUuid("Identity")) == null,"victory");
                LycanitesFabric.LOGGER.info("Kraken creative smoke passed");
                shot = "06-victory";
            }
            case 700 -> MinecraftClient.getInstance().execute(MinecraftClient.getInstance()::scheduleStop);
        }
    }
}
