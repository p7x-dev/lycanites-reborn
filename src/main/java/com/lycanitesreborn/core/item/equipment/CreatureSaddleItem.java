package com.lycanitesreborn.core.item.equipment;

import com.lycanitesreborn.core.data.info.creature.CreatureType;
import com.lycanitesreborn.core.item.base.CreatureTypeItem;


public class CreatureSaddleItem extends CreatureTypeItem {

    public CreatureSaddleItem(Properties properties, CreatureType creatureType) {
        super(properties, creatureType.getSaddleName(), creatureType);
        this.setup();
        setup();
    }
}
