package com.lycanitesreborn.core.item.consumable.entity;

import com.lycanitesreborn.core.data.info.creature.CreatureType;
import com.lycanitesreborn.core.item.base.CreatureTypeItem;


public class CreatureTreatItem extends CreatureTypeItem {

    public CreatureTreatItem(Properties properties, CreatureType creatureType) {
        super(properties, creatureType.getTreatName(), creatureType);
        this.setup();
    }
}
