package com.lycanitesreborn.fabric;

import com.google.gson.Gson;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;

final class RebornFoods {
    private record Definition(String name, int maxStackSize, Food food) {}
    private record Food(int hunger, float saturation, boolean alwaysEdible, boolean fast, List<Effect> effects) {}
    private record Effect(String effectId, int duration, int amplifier, float chance) {}

    static void register() {
        try (var reader = new InputStreamReader(RebornFoods.class.getResourceAsStream("/lycanites-foods.json"),
                                                StandardCharsets.UTF_8)) {
            for (Definition def : new Gson().fromJson(reader, Definition[].class)) {
                Food food = def.food;
                var builder = new FoodComponent.Builder().nutrition(food.hunger).saturationModifier(food.saturation);
                if (food.alwaysEdible) builder.alwaysEdible();
                if (food.fast) builder.snack();
                for (Effect effect : food.effects) {
                    var id = Identifier.of(effect.effectId);
                    if (!Registries.STATUS_EFFECT.containsId(id)) {
                        LycanitesFabric.LOGGER.debug("Effect {} unavailable for {}", id, def.name);
                        continue;
                    }
                    var entry = Registries.STATUS_EFFECT.getEntry(Registries.STATUS_EFFECT.get(id));
                    builder.statusEffect(new StatusEffectInstance(entry, effect.duration * 20, effect.amplifier), effect.chance);
                }
                Registry.register(Registries.ITEM, Identifier.of(LycanitesFabric.MOD_ID, def.name),
                    new Item(new Item.Settings().maxCount(def.maxStackSize).food(builder.build())));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
