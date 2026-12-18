package com.lycanitesreborn.fabric;

import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;

final class DungeonLoot {
    private DungeonLoot() {}
    static void drop(ServerWorld world, Entity boss, DamageSource source, String table) {
        var key=RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.of(LycanitesFabric.MOD_ID,table));
        LootTable loot=world.getServer().getReloadableRegistries().getLootTable(key);
        var builder=new LootContextParameterSet.Builder(world)
            .add(LootContextParameters.THIS_ENTITY,boss)
            .add(LootContextParameters.ORIGIN,boss.getPos())
            .add(LootContextParameters.DAMAGE_SOURCE,source)
            .luck(source.getAttacker() instanceof net.minecraft.entity.player.PlayerEntity p ? p.getLuck() : 0)
            ;
        if(source.getSource()!=null)builder.add(LootContextParameters.DIRECT_ATTACKING_ENTITY,source.getSource());
        if(source.getAttacker()!=null)builder.add(LootContextParameters.ATTACKING_ENTITY,source.getAttacker());
        if(source.getAttacker() instanceof net.minecraft.entity.player.PlayerEntity player)
            builder.add(LootContextParameters.LAST_DAMAGE_PLAYER,player);
        var parameters=builder.build(LootContextTypes.ENTITY);
        for(var stack:loot.generateLoot(parameters)) boss.dropStack(stack);
    }
}
