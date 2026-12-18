package com.lycanitesreborn.client.event.tooltip;

import com.lycanitesreborn.LycanitesReborn;
import com.lycanitesreborn.client.tooltip.*;
import com.lycanitesreborn.core.item.tooltip.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = LycanitesReborn.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class EquipmentTooltipClientRegistration {
    @SubscribeEvent
    public static void registerFactories(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(EquipmentSeparatorTooltipComponent.class, EquipmentSeparatorClientTooltipComponent::new);
        event.register(EquipmentStatBarTooltipComponent.class, EquipmentStatBarClientTooltipComponent::new);
        event.register(EquipmentElementTitleComponent.class, EquipmentElementTitleClientComponent::new);
        event.register(EquipmentElementIconsComponent.class, EquipmentElementIconsClientComponent::new);
        event.register(EquipmentSlotIconTooltipComponent.class, EquipmentSlotIconClientTooltipComponent::new);
        event.register(EquipmentSlotTitleComponent.class, EquipmentSlotTitleClientComponent::new);
        event.register(EquipmentSlotRowTooltipComponent.class, EquipmentSlotRowClientTooltipComponent::new);

    }

}
