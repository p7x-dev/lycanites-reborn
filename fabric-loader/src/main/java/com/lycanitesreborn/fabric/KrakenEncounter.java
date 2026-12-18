package com.lycanitesreborn.fabric;

import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.block.Blocks;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.entity.*;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.*;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

final class KrakenEncounter {
    static final RegistryKey<World> INSIDE = RegistryKey.of(RegistryKeys.WORLD, id("kraken_interior"));
    static final EntityType<KrakenEntity> KRAKEN = Registry.register(Registries.ENTITY_TYPE, id("kraken"),
        FabricEntityTypeBuilder.create(SpawnGroup.MISC, KrakenEntity::new)
            .dimensions(EntityDimensions.fixed(18,20)).trackRangeBlocks(256).build());
    static final EntityType<KrakenHeart> HEART = Registry.register(Registries.ENTITY_TYPE, id("kraken_heart"),
        FabricEntityTypeBuilder.create(SpawnGroup.MISC, KrakenHeart::new)
            .dimensions(EntityDimensions.fixed(2.6f,3.8f)).trackRangeBlocks(96).build());

    static Identifier id(String path) { return Identifier.of(LycanitesFabric.MOD_ID, path); }

    static void register() {
        FabricDefaultAttributeRegistry.register(KRAKEN, PathAwareEntity.createMobAttributes()
            .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1));
        FabricDefaultAttributeRegistry.register(HEART, PathAwareEntity.createMobAttributes()
            .add(EntityAttributes.GENERIC_MAX_HEALTH, 320).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 9)
            .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, .26).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32));
        ServerTickEvents.END_SERVER_TICK.register(KrakenEncounter::tick);
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayerEntity player && player.getWorld().getRegistryKey() == INSIDE) {
                fail(player, KrakenState.get(player.getServerWorld().getServer()));
            }
        });
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, block, entity) ->
            world.getRegistryKey() != INSIDE || player.isCreative());
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.getRegistryKey() != INSIDE || player.isSpectator()) return ActionResult.PASS;
            boolean exit = hit.getBlockPos().equals(KrakenDungeon.EXIT);
            if (!exit && !hit.getBlockPos().equals(KrakenDungeon.CHEST)) return ActionResult.PASS;
            if (player instanceof ServerPlayerEntity p && world instanceof ServerWorld w) {
                var state = KrakenState.get(w.getServer());
                if (exit) {
                    if (leave(p, state)) fail(p, state);
                } else if (!state.data.getBoolean("Defeated") && !state.data.containsUuid("Heart")
                        && w.getBlockState(KrakenDungeon.CHEST).isOf(Blocks.CHEST)) {
                    var heart = new KrakenHeart(HEART, w);
                    heart.refreshPositionAndAngles(.5,65,50.5,180,0);
                    if (w.spawnEntity(heart)) {
                        state.data.putUuid("Heart", heart.getUuid());
                        state.markDirty();
                        w.playSound(null, KrakenDungeon.CHEST, net.minecraft.sound.SoundEvents.BLOCK_CHEST_OPEN,
                            net.minecraft.sound.SoundCategory.BLOCKS, 1, .6f);
                        w.removeBlock(KrakenDungeon.CHEST, false);
                    }
                }
            }
            return ActionResult.SUCCESS;
        });
    }

    private static void grant(ServerPlayerEntity p, String name) {
        var entry = p.getServerWorld().getServer().getAdvancementLoader().get(id("dungeon/"+name));
        if (entry != null) p.getAdvancementTracker().grantCriterion(entry, "earned");
    }

    private static String attempt(ServerPlayerEntity p) { return "Inside."+p.getUuid(); }

    private static void fail(ServerPlayerEntity p, KrakenState state) {
        if (!state.data.contains(attempt(p)) || state.data.getBoolean("Defeated")) return;
        grant(p, "unholy_confessions");
        state.data.remove(attempt(p));
        state.markDirty();
    }

    private static boolean leave(ServerPlayerEntity p, KrakenState state) {
        var server = p.getServerWorld().getServer();
        var world = surface(server, state);
        BlockPos at;
        if (state.data.contains(attempt(p))) at = BlockPos.fromLong(state.data.getLong(attempt(p)));
        else if (state.data.contains("Anchor")) at = BlockPos.fromLong(state.data.getLong("Anchor"));
        else at = world.getSpawnPos();
        var safe = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, at);
        p.teleport(world, safe.getX()+.5,safe.getY()+1,safe.getZ()+.5,p.getYaw(),0);
        if (p.getServerWorld() != world) return false;
        p.fallDistance = 0;
        p.addCommandTag("kraken_leaving");
        return true;
    }

    static void victory(ServerWorld inside, KrakenHeart heart, DamageSource source) {
        var state = KrakenState.get(inside.getServer());
        if (inside.getRegistryKey() != INSIDE || !state.data.containsUuid("Heart")
                || !heart.getUuid().equals(state.data.getUuid("Heart")) || state.data.getBoolean("Defeated")) return;
        state.data.putBoolean("Defeated", true);
        if (state.data.contains("Anchor")) {
            var wreckWorld = surface(inside.getServer(), state);
            KrakenWreckage.generate(wreckWorld, BlockPos.fromLong(state.data.getLong("Anchor")),
                Direction.fromHorizontal(state.data.getInt("Facing")));
            state.data.putBoolean("WreckageBuilt", true);
        }
        state.markDirty();
        DungeonLoot.drop(inside,heart,source,"bosses/kraken_heart");
        heart.dropStack(new net.minecraft.item.ItemStack(net.minecraft.item.Items.TRIDENT));
        for (var p : List.copyOf(inside.getPlayers())) {
            if (!p.isAlive() || p.isSpectator() || !state.data.contains(attempt(p))) continue;
            grant(p, "to_die_for");
            grant(p, "one_step_closer");
            p.playSoundToPlayer(net.minecraft.sound.SoundEvent.of(id("dungeon.victory")),
                net.minecraft.sound.SoundCategory.MUSIC, .75f, 1);
        }
    }

    private static ServerWorld surface(MinecraftServer server, KrakenState state) {
        if (state.data.contains("World")) {
            var world = server.getWorld(RegistryKey.of(RegistryKeys.WORLD, Identifier.of(state.data.getString("World"))));
            if (world != null) return world;
        }
        return server.getOverworld();
    }

    private static boolean surfaceNear(ServerPlayerEntity p, KrakenState state) {
        if (p.isSpectator() || !p.isAlive() || p.getWorld().getRegistryKey() == INSIDE
                || (!p.isTouchingWater() && !(p.getVehicle() instanceof BoatEntity))
                || p.getRandom().nextInt(5) != 0) return false;
        var world = p.getServerWorld();
        int start = p.getRandom().nextInt(4);
        for (int i = 0; i < 4; i++) {
            var facing = Direction.fromHorizontal((start + i) % 4);
            for (int distance = 110; distance >= 70; distance -= 10) {
                var column = p.getBlockPos().offset(facing.getOpposite(), distance);
                if (!world.isChunkLoaded(column) || !world.getWorldBorder().contains(column)) continue;
                var anchor = world.getTopPosition(Heightmap.Type.WORLD_SURFACE, column);
                var mouth = anchor.offset(facing, KrakenMaw.OFFSET);
                if (Math.abs(anchor.getY() - p.getY()) > 8 || !world.isChunkLoaded(mouth)
                        || !world.getFluidState(anchor.down()).isIn(FluidTags.WATER)
                        || !world.getFluidState(mouth.down()).isIn(FluidTags.WATER)
                        || !world.isAir(mouth) || !world.isAir(mouth.up())) continue;
                state.data.putLong("Anchor", anchor.asLong());
                state.data.putInt("Facing", facing.getHorizontal());
                state.data.putString("World", world.getRegistryKey().getValue().toString());
                state.unattendedTicks = 0;
                state.markDirty();
                LycanitesFabric.LOGGER.info("Kraken encounter selected a water anchor at {} in {}",
                    anchor, world.getRegistryKey().getValue());
                return true;
            }
        }
        return false;
    }

    private static void tick(MinecraftServer server) {
        if (server.getTicks()%4 != 0) return;
        var inside = server.getWorld(INSIDE);
        if (inside == null) return;
        var state = KrakenState.get(server);
        var data = state.data;
        var world = surface(server, state);
        if (data.getBoolean("Defeated") && !data.getBoolean("WreckageBuilt") && data.contains("Anchor")) {
            KrakenWreckage.generate(world, BlockPos.fromLong(data.getLong("Anchor")), Direction.fromHorizontal(data.getInt("Facing")));
            data.putBoolean("WreckageBuilt", true);
            state.markDirty();
        }
        for (var p : List.copyOf(server.getPlayerManager().getPlayerList())) {
            if (!p.isAlive() || !data.contains(attempt(p))) continue;
            if (data.getBoolean("Defeated")) {
                if (p.getServerWorld() != inside || leave(p,state)) {
                    data.remove(attempt(p));
                    state.markDirty();
                }
            } else if (p.getServerWorld() != inside) fail(p,state);
        }
        if (data.getBoolean("Defeated")) return;
        if (data.getInt("Layout") == KrakenDungeon.VERSION && !inside.getPlayers().isEmpty())
            KrakenDungeon.pulse(inside, data.containsUuid("Heart"));
        KrakenDungeon.waves(inside, data);
        UUID identity = data.getUuid("Identity");
        if (!data.contains("Anchor")) {
            if (server.getTicks() % 100 == 0) {
                for (var p : server.getPlayerManager().getPlayerList()) {
                    if (surfaceNear(p, state)) break;
                }
            }
            return;
        }
        var anchor = BlockPos.fromLong(data.getLong("Anchor"));
        var facing = Direction.fromHorizontal(data.getInt("Facing"));
        var center = Vec3d.ofBottomCenter(anchor);
        var kraken = world.getEntity(identity);
        boolean nearby = world.getPlayers().stream().anyMatch(p -> !p.isSpectator()
            && p.squaredDistanceTo(center) < 240 * 240);
        if (state.maySubmerge(nearby)) {
            if (kraken != null) kraken.discard();
            data.remove("Anchor");
            state.markDirty();
            return;
        }
        if (!world.isChunkLoaded(anchor)) return;
        if (kraken == null) {
            var entity = new KrakenEntity(KRAKEN,world);
            entity.setUuid(identity);
            entity.refreshPositionAndAngles(center.x, center.y-KrakenMaw.SUBMERGED, center.z, facing.asRotation(), 0);
            entity.setBodyYaw(facing.asRotation());
            entity.setHeadYaw(facing.asRotation());
            world.spawnEntity(entity);
            world.setWeather(0, 6000, true, true);
            return;
        }
        var portal = Vec3d.ofBottomCenter(anchor.offset(facing, KrakenMaw.OFFSET));
        if (kraken instanceof KrakenEntity body && body.age % 20 == 0)
            attackNearbyMobs(world, body, center, portal);
        // The vortex starts pulling before the full creature emerges, then keeps
        // drawing nearby swimmers toward the maw while the encounter is active.
        if (kraken.age % 5 == 0 && kraken.age >= 20) {
            double reveal = Math.min(1.0, kraken.age / (double)KrakenMaw.EMERGE_TICKS);
            for (var swimmer : world.getPlayers()) {
                double distance = swimmer.getPos().squaredDistanceTo(portal);
                if (swimmer.isSpectator() || !swimmer.isAlive() || swimmer.getCommandTags().contains("kraken_leaving")
                        || distance > 64 * 64 || distance < 7 * 7) continue;
                double falloff = 1.0 - Math.sqrt(distance) / 64.0;
                var pull = portal.subtract(swimmer.getPos()).normalize().multiply(.18 * reveal * falloff);
                swimmer.addVelocity(pull);
                swimmer.velocityModified = true;
            }
        }
        if (kraken.age < KrakenMaw.EMERGE_TICKS) return;
        for (var p : List.copyOf(world.getPlayers())) {
            if (!p.isAlive() || p.isSpectator()) continue;
            Vec3d delta = p.getPos().subtract(portal);
            var pos = p.getPos().subtract(center);
            if (p.getCommandTags().contains("kraken_leaving")) {
                if (delta.lengthSquared() < 225) continue;
                p.removeCommandTag("kraken_leaving");
            }
            if (KrakenMaw.contains(pos.x,pos.y,pos.z,facing.getOffsetX(),facing.getOffsetZ())) {
                if (data.getInt("Layout") < KrakenDungeon.VERSION && !data.containsUuid("Heart")
                        && inside.getPlayers().isEmpty() && data.getKeys().stream().noneMatch(k -> k.startsWith("Inside."))) {
                    KrakenDungeon.generate(inside, data.getBoolean("Built"));
                    data.putInt("Layout", KrakenDungeon.VERSION);
                    data.putBoolean("Built",true);
                    state.markDirty();
                }
                if (!data.getBoolean("Built")) continue;
                var returnPoint = p.getBlockPos();
                p.stopRiding();
                p.teleport(inside,.5,65,.5,0,0);
                if (p.getServerWorld() == inside) {
                    p.fallDistance = 0;
                    data.putBoolean("Seen."+p.getUuid(),true);
                    data.putLong(attempt(p),returnPoint.asLong());
                    state.markDirty();
                    grant(p,"root");
                    grant(p,"holy_diver");
                    p.sendMessage(Text.translatable("kraken.lycanitesreborn.exit"), true);
                }
            } else if (delta.lengthSquared()<62*62 && !data.getBoolean("Seen."+p.getUuid())) {
                state.data.putBoolean("Seen."+p.getUuid(),true);
                state.markDirty();
                if (delta.lengthSquared()>144 && p.getRotationVec(1).dotProduct(delta.normalize()) > -.3)
                    DarkHealer.rescueFromKraken(p, anchor);
            }
        }
    }

    private static void attackNearbyMobs(ServerWorld world, KrakenEntity kraken, Vec3d center, Vec3d mouth) {
        var area = new Box(BlockPos.ofFloored(center)).expand(64, 30, 64);
        for (MobEntity mob : world.getEntitiesByClass(MobEntity.class, area,
                entity -> entity.isAlive() && entity != kraken && !entity.isSpectator())) {
            Vec3d target = mob.getPos().add(0, mob.getHeight() * .45, 0);
            Vec3d relative = target.subtract(center);
            double toMouth = target.squaredDistanceTo(mouth);
            if (KrakenMaw.contains(relative.x, relative.y, relative.z,
                    Direction.fromHorizontal(kraken.getHorizontalFacing().getHorizontal()).getOffsetX(),
                    Direction.fromHorizontal(kraken.getHorizontalFacing().getHorizontal()).getOffsetZ())) {
                mob.damage(world.getDamageSources().mobAttack(kraken), mob.getHealth() + mob.getAbsorptionAmount() + 1);
                if (mob.isAlive()) mob.discard();
                world.spawnParticles(net.minecraft.particle.ParticleTypes.BUBBLE,
                    target.x, target.y, target.z, 14, .7, .7, .7, .08);
                world.playSound(null, mob.getBlockPos(), net.minecraft.sound.SoundEvents.ENTITY_PLAYER_BURP,
                    net.minecraft.sound.SoundCategory.HOSTILE, .8f, .65f);
                continue;
            }

            if (relative.y < -18 || relative.y > 18 || relative.horizontalLengthSquared() > 58 * 58) continue;
            boolean struck = false;
            for (int arm = 0; arm < 8; arm++) {
                double phase = kraken.age * .035 + arm * (Math.PI / 4.0);
                double angle = arm * (Math.PI / 4.0) + Math.sin(phase) * .16;
                double reach = 25 + Math.sin(phase * .7) * 5;
                Vec3d tip = center.add(Math.cos(angle) * reach, -2 + Math.sin(phase) * 2,
                    Math.sin(angle) * reach);
                if (target.squaredDistanceTo(tip) > 20) continue;
                Vec3d knockback = new Vec3d(relative.x, .7, relative.z).normalize().multiply(1.35);
                mob.addVelocity(knockback);
                mob.velocityModified = true;
                struck = true;
                break;
            }
            if (!struck && toMouth < 64 * 64) {
                Vec3d pull = mouth.subtract(target).normalize().multiply(.22);
                mob.addVelocity(pull);
                mob.velocityModified = true;
            }
        }
    }
}
