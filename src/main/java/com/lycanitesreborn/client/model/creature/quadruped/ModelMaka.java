package com.lycanitesreborn.client.model.creature.quadruped;

import com.lycanitesreborn.LycanitesReborn;
import com.lycanitesreborn.client.model.template.ModelTemplateQuadruped;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class ModelMaka extends ModelTemplateQuadruped {

    public ModelMaka() {
        this(1.0F);
    }
    
    public ModelMaka(float shadowSize) {
    	this.initModel("Maka", LycanitesReborn.modInfo, "entity/maka");

        this.trophyScale = 0.6F;
        this.trophyOffset = new float[] {0.0F, 0.0F, -0.4F};
    }

}
