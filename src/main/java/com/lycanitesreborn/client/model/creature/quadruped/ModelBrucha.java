package com.lycanitesreborn.client.model.creature.quadruped;

import com.lycanitesreborn.LycanitesReborn;
import com.lycanitesreborn.client.model.template.ModelTemplateQuadruped;


public class ModelBrucha extends ModelTemplateQuadruped {

    // ==================================================
    //                    Constructors
    // ==================================================
    public ModelBrucha() {
        this(1.0F);
    }

    public ModelBrucha(float shadowSize) {
        // Load Model:
        this.initModel("brucha", LycanitesReborn.modInfo, "entity/brucha");

        // Trophy:
        this.trophyScale = 0.8F;
        this.trophyOffset = new float[] {0.0F, 0.0F, -0.4F};
        this.trophyMouthOffset = new float[] {0.0F, -0.25F, 0.0F};
    }
}
