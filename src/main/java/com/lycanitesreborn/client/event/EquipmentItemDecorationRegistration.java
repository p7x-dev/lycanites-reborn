package com.lycanitesreborn.client.event;

import com.lycanitesreborn.LycanitesReborn;
import com.lycanitesreborn.client.renderer.item.EquipmentItemDecorator;
import com.lycanitesreborn.core.manager.ObjectManager;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterItemDecorationsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = LycanitesReborn.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class EquipmentItemDecorationRegistration {
    @SubscribeEvent
    public static void registerItemDecorations(RegisterItemDecorationsEvent event) {
        Item equipmentItem = ObjectManager.getItem("equipment");
        if (equipmentItem != null) {
            event.register(equipmentItem, new EquipmentItemDecorator());
        }
    }
}
