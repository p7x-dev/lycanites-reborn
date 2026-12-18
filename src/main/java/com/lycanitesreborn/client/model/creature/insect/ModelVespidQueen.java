package com.lycanitesreborn.client.model.creature.insect;

import com.lycanitesreborn.LycanitesReborn;
import com.lycanitesreborn.client.model.template.ModelTemplateInsect;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class ModelVespidQueen extends ModelTemplateInsect {

    public ModelVespidQueen() {
        this(1.0F);
    }

    public ModelVespidQueen(float shadowSize) {
        this.initModel("vespidqueen", LycanitesReborn.modInfo, "entity/vespidqueen");
        this.mouthScaleX = 2;
        this.mouthScaleY = 2;
    }
}
