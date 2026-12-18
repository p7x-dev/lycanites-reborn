package com.lycanitesreborn.client.model.creature.insect;

import com.lycanitesreborn.LycanitesReborn;
import com.lycanitesreborn.client.model.template.ModelTemplateInsect;


public class ModelCalpod extends ModelTemplateInsect {

    // ==================================================
    //                    Constructors
    // ==================================================
    public ModelCalpod() {
        this(1.0F);
    }

    public ModelCalpod(float shadowSize) {
        // Load Model:
        this.initModel("calpod", LycanitesReborn.modInfo, "entity/calpod");

        // Looking:
        this.lookHeadScaleX = 0.5f;
        this.lookHeadScaleY = 0.5f;

        // Trophy:
        this.trophyScale = 0.8F;
        this.trophyOffset = new float[] {0.0F, 0.0F, -0.4F};
        this.trophyMouthOffset = new float[] {0.0F, -0.25F, 0.0F};
        this.bodyIsTrophy = true;
    }
}
