package com.lycanitesreborn.fabric;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.network.ServerPlayerEntity;

final class KrakenArmorEffects {
    private KrakenArmorEffects() {}

    static void register() {
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            for (ServerPlayerEntity player : world.getPlayers()) {
                if (player.age % 20 != 0) continue;
                boolean fullSet = player.getEquippedStack(net.minecraft.entity.EquipmentSlot.HEAD).isOf(LycanitesFabric.KRAKEN_HELMET)
                    && player.getEquippedStack(net.minecraft.entity.EquipmentSlot.CHEST).isOf(LycanitesFabric.KRAKEN_CHESTPLATE)
                    && player.getEquippedStack(net.minecraft.entity.EquipmentSlot.LEGS).isOf(LycanitesFabric.KRAKEN_LEGGINGS)
                    && player.getEquippedStack(net.minecraft.entity.EquipmentSlot.FEET).isOf(LycanitesFabric.KRAKEN_BOOTS);
                if (fullSet && player.isSubmergedInWater()) {
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.WATER_BREATHING, 40, 0, true, false, true));
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.CONDUIT_POWER, 40, 0, true, false, true));
                }
            }
        });
    }
}
