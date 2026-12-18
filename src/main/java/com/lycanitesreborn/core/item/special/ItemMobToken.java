package com.lycanitesreborn.core.item.special;

import com.lycanitesreborn.LycanitesReborn;
import com.lycanitesreborn.core.item.base.BaseItem;
import net.minecraft.world.item.Item;


public class ItemMobToken extends BaseItem {

    // ==================================================
    //                   Constructor
    // ==================================================
    public ItemMobToken(Item.Properties properties) {
        super(properties);
        this.itemName = "mobtoken";
        this.setup();
    }

    @Override
    public void setup() {
        this.setRegistryName(LycanitesReborn.MODID, this.itemName);
    }
}
