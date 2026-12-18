package com.lycanitesreborn.fabric;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.GoalSelector;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.minecraft.world.Difficulty;

final class CreatureTargets {
    private static final TagKey<EntityType<?>> HUNTERS = tag("hunts_players");

    private static TagKey<EntityType<?>> tag(String path) {
        return TagKey.of(RegistryKeys.ENTITY_TYPE, Identifier.of(LycanitesFabric.MOD_ID, path));
    }

    static void register(MobEntity mob, GoalSelector targets, String species) {
        boolean aquatic = mob instanceof SilexEntity;
        targets.add(2, new ActiveTargetGoal<>(mob, PlayerEntity.class, 10, true, false,
            player -> mob.getWorld().getDifficulty() != Difficulty.PEACEFUL
                && mob.getType().isIn(HUNTERS) && (!aquatic || player.isTouchingWater())
                && (!species.equals("grue") || mob.getWorld().getLightLevel(mob.getBlockPos()) < 12)
                && !mob.hasPassenger(player) && !mob.isTeammate(player)) {
            @Override
            public boolean canStart() {
                return mob.getType().isIn(HUNTERS) && super.canStart();
            }
        });
        var prey = tag("prey/" + species);
        targets.add(3, new ActiveTargetGoal<>(mob, MobEntity.class, 15, true, false,
            target -> target.getType() != mob.getType() && target.getType().isIn(prey)
                && !mob.isTeammate(target) && (!aquatic || target.isTouchingWater())) {
            @Override
            public boolean canStart() {
                return mob.getWorld().getRegistryManager().get(RegistryKeys.ENTITY_TYPE)
                    .getEntryList(prey).filter(entries -> entries.size() > 0).isPresent() && super.canStart();
            }
        });
    }
}
