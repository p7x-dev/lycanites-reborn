package com.lycanitesmobs.fabric;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.world.World;

final class KrakenHeart extends PathAwareEntity {
    private final ServerBossBar bar = new ServerBossBar(getDisplayName(), BossBar.Color.RED, BossBar.Style.NOTCHED_10);

    KrakenHeart(EntityType<? extends KrakenHeart> type, World world) {
        super(type, world);
        setPersistent();
    }

    @Override protected void initGoals() {
        goalSelector.add(1, new MeleeAttackGoal(this, 1, true));
        targetSelector.add(1, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    @Override public void onStartedTrackingBy(ServerPlayerEntity player) {
        super.onStartedTrackingBy(player);
        bar.addPlayer(player);
    }

    @Override public void onStoppedTrackingBy(ServerPlayerEntity player) {
        bar.removePlayer(player);
        super.onStoppedTrackingBy(player);
    }

    @Override public boolean canUsePortals(boolean vehicles) { return false; }

    @Override public void tick() {
        super.tick();
        if (!(getWorld() instanceof ServerWorld world) || !isAlive()) return;
        var data = KrakenState.get(world.getServer()).data;
        if (world.getRegistryKey() != KrakenEncounter.INSIDE || !data.containsUuid("Heart")
                || !getUuid().equals(data.getUuid("Heart")) || data.getBoolean("Defeated")) {
            discard();
            return;
        }
        bar.setPercent(getHealth() / getMaxHealth());
        if (age % 100 == 80) world.spawnParticles(net.minecraft.particle.ParticleTypes.SONIC_BOOM,
            getX(), getY()+1, getZ(), 1, 0, 0, 0, 0);
        if (age % 100 == 0) {
            for (var player : world.getPlayers()) {
                if (player.isSpectator() || player.isCreative() || squaredDistanceTo(player) > 64) continue;
                player.damage(getDamageSources().mobAttack(this), 6);
                player.takeKnockback(1, getX()-player.getX(), getZ()-player.getZ());
            }
        }
    }

    @Override public void onDeath(DamageSource source) {
        super.onDeath(source);
        if (getWorld() instanceof ServerWorld world) KrakenEncounter.victory(world, this);
    }
}
