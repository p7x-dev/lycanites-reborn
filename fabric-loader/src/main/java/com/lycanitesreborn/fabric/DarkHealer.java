package com.lycanitesreborn.fabric;

import java.util.List;
import java.io.IOException;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

final class DarkHealer {
    private static final Identifier SONG = Identifier.of(LycanitesFabric.MOD_ID, "dark_healer");
    private static final Identifier FIRST = Identifier.of(LycanitesFabric.MOD_ID, "gojira_inspiration");
    private static final Identifier DEPARTURE = Identifier.of(LycanitesFabric.MOD_ID, "healer_departure");
    private static final SoundEvent MUSIC = SoundEvent.of(SONG);

    static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            var file = FabricLoader.getInstance().getConfigDir().resolve("lycanites-reborn/dark_healer.json");
            try {
                HealerWorld.get(server).chancePercent = HealerConfig.load(file);
            } catch (IOException | RuntimeException error) {
                LycanitesFabric.LOGGER.error("Cannot load {}, using 100% Dark Healer chance", file, error);
            }
        });
        Registry.register(Registries.SOUND_EVENT, SONG, MUSIC);
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, dealt, blocked) -> {
            if (!(entity instanceof ServerPlayerEntity player) || blocked || dealt <= 0 || !eligible(player)) return;
            var server = player.getServerWorld().getServer();
            var state = HealerWorld.get(server);
            if (state.inactive()) return;
            var mind = state.minds.computeIfAbsent(player.getUuid(), id -> new HealerMind());
            boolean ownShot = source.getSource() instanceof ProjectileEntity shot && shot.getOwner() == player;
            mind.hit(server.getOverworld().getTime(), dealt, ownShot ? "self_shot" : source.getName(),
                source.getAttacker() != null && !ownShot);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            long now = server.getOverworld().getTime();
            var state = HealerWorld.get(server);
            if (state.departed) return;
            if (now % 10 == 0) {
                for (var world : server.getWorlds()) HealerShadow.tick(world, state);
            }
            if (state.inactive()) return;
            for (var player : server.getPlayerManager().getPlayerList()) {
                // Check camera and mode every tick, even between threat scans.
                if (!eligible(player)) {
                    var mind = state.minds.get(player.getUuid());
                    if (mind != null) mind.suspendObservation();
                    continue;
                }
                if (now % 4 != 0) continue;
                observe(player, state, now);
                if (state.inactive()) break;
            }
        });
    }

    static void rescueFromKraken(ServerPlayerEntity player, net.minecraft.util.math.BlockPos anchor) {
        var world = player.getServerWorld();
        var healer = HealerWorld.get(world.getServer());
        if (!eligible(player) || healer.inactive() || player.getRandom().nextInt(100) >= healer.chancePercent) return;
        net.minecraft.util.math.BlockPos refuge = null;
        for (int i = 0; i < 32; i++) {
            double angle = i * Math.PI / 16;
            var column = anchor.add((int)(Math.cos(angle)*196), 0, (int)(Math.sin(angle)*196));
            if (!world.getWorldBorder().contains(column) || !world.isChunkLoaded(column)) continue;
            var pos = world.getTopPosition(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, column);
            var ground = world.getBlockState(pos.down());
            if (!world.isAir(pos) || !world.isAir(pos.up())) continue;
            if (!world.getEntitiesByClass(net.minecraft.entity.mob.HostileEntity.class,
                    new net.minecraft.util.math.Box(pos).expand(12), e -> e.isAlive()).isEmpty()) continue;
            if (ground.isOf(net.minecraft.block.Blocks.WATER)) {
                if (refuge == null) refuge = pos;
            } else if (ground.isSolidBlock(world, pos.down()) && ground.getFluidState().isEmpty()
                    && !ground.isOf(net.minecraft.block.Blocks.MAGMA_BLOCK)
                    && !ground.isOf(net.minecraft.block.Blocks.CACTUS)) {
                refuge = pos;
                break;
            }
        }
        if (refuge == null) return;
        player.stopRiding();
        player.teleport(world, refuge.getX()+.5, refuge.getY(), refuge.getZ()+.5, player.getYaw(), 0);
        player.fallDistance = 0;
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.WATER_BREATHING, 1200));
        player.sendMessage(Text.translatable("kraken.lycanitesreborn.rescue"), true);
    }

    static boolean eligible(ServerPlayerEntity p) {
        // The observer stays server-only. Spectator rendering never receives a model.
        return p.isAlive() && !p.isCreative() && !p.isSpectator()
            && !p.getAbilities().invulnerable && p.getCameraEntity() == p;
    }

    private static void observe(ServerPlayerEntity p, HealerWorld state, long now) {
        float hp = p.getHealth() + p.getAbsorptionAmount();
        float life = hp / p.getMaxHealth();
        var mind = state.minds.computeIfAbsent(p.getUuid(), id -> new HealerMind());
        var world = p.getServerWorld();
        List<MobEntity> threats = life > .5f && hp > 3 ? List.of()
            : world.getEntitiesByClass(MobEntity.class, p.getBoundingBox().expand(16),
                mob -> mob.isAlive() && mob.getTarget() == p && mob.squaredDistanceTo(p) <= 256);
        var danger = new HealerMind.Danger(life, hp, threats.size(),
            p.isOnFire() && !p.hasStatusEffect(StatusEffects.FIRE_RESISTANCE),
            p.isSubmergedInWater() && p.getAir() < 40 && !p.hasStatusEffect(StatusEffects.WATER_BREATHING),
            p.hasStatusEffect(StatusEffects.POISON) || p.hasStatusEffect(StatusEffects.WITHER),
            p.fallDistance > 6 && !p.hasStatusEffect(StatusEffects.SLOW_FALLING));
        boolean recovered = mind.recovered;
        boolean away = mind.leftDanger;
        var aid = state.decide(mind, now, danger, new HealerMind.Site(world.getRegistryKey().getValue().toString(),
            p.getBlockX(), p.getBlockY(), p.getBlockZ()), () -> world.getRandom().nextInt(100));
        if (mind.leftDanger != away || mind.recovered != recovered || aid != HealerMind.Aid.NONE) state.markDirty();
        if (aid == HealerMind.Aid.NONE) return;
        var server = world.getServer();
        if (aid == HealerMind.Aid.LEAVE) {
            state.departed = true;
            var departure = server.getAdvancementLoader().get(DEPARTURE);
            if (departure != null) p.getAdvancementTracker().grantCriterion(departure, "departure");
            server.getPlayerManager().broadcast(Text.translatable("dark_healer.lycanitesreborn.left"), true);
            return;
        }
        if (mind.lastAid == now) {
            p.sendMessage(Text.translatable("dark_healer.lycanitesreborn.seen"), true);
            p.playSoundToPlayer(MUSIC, SoundCategory.MUSIC, .65f, 1f);
            var first = server.getAdvancementLoader().get(FIRST);
            if (first != null) p.getAdvancementTracker().grantCriterion(first, "witness");
        }
        boolean rescue = aid == HealerMind.Aid.RESCUE;
        if (aid != HealerMind.Aid.WEAKEN) {
            if (rescue) {
                p.heal(Math.min(10, p.getMaxHealth() * .45f));
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 400, 1));
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 200, 1));
            }
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 160, rescue ? 2 : 1));
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 200, rescue ? 2 : 0));
            if (danger.burning()) p.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 400));
            if (danger.drowning()) p.addStatusEffect(new StatusEffectInstance(StatusEffects.WATER_BREATHING, 600));
            if (danger.falling()) p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 300));
            if (danger.poisoned()) {
                p.removeStatusEffect(StatusEffects.POISON);
                p.removeStatusEffect(StatusEffects.WITHER);
            }
        }
        if (aid != HealerMind.Aid.PROTECT) {
            for (var mob : threats) {
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 240, rescue ? 3 : 1));
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 160, rescue ? 2 : 0));
            }
        }
    }
}
