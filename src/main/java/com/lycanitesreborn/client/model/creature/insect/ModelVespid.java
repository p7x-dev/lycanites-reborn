package com.lycanitesreborn.client.model.creature.insect;

import com.lycanitesreborn.LycanitesReborn;
import com.lycanitesreborn.client.model.template.ModelTemplateInsect;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class ModelVespid extends ModelTemplateInsect {

    public ModelVespid() {
        this(1.0F);
    }

    public ModelVespid(float shadowSize) {
        this.initModel("vespid", LycanitesReborn.modInfo, "entity/vespid");
        this.mouthScaleX = 2;
        this.mouthScaleY = 2;
    }
}
