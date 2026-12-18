package com.lycanitesreborn.client.model.creature.biped;

import com.lycanitesreborn.LycanitesReborn;
import com.lycanitesreborn.client.model.template.ModelTemplateBiped;


public class ModelWildkin extends ModelTemplateBiped {

    // ==================================================
    //                    Constructors
    // ==================================================
    public ModelWildkin() {
        this(1.0F);
    }

    public ModelWildkin(float shadowSize) {
        // Load Model:
        this.initModel("wildkin", LycanitesReborn.modInfo, "entity/wildkin");

        // Trophy:
        this.trophyScale = 0.8F;
        this.trophyOffset = new float[]{0.0F, 0.0F, -0.4F};
        this.trophyMouthOffset = new float[]{0.0F, -0.25F, 0.0F};
    }
}
