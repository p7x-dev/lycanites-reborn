package com.lycanitesreborn.client.model.creature.biped;

import com.lycanitesreborn.LycanitesReborn;
import com.lycanitesreborn.client.model.template.ModelTemplateBiped;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class ModelKathoga extends ModelTemplateBiped {

	// ==================================================
  	//                    Constructors
  	// ==================================================
    public ModelKathoga() {
        this(1.0F);
    }

    public ModelKathoga(float shadowSize) {

		// Load Model:
		this.initModel("kathoga", LycanitesReborn.modInfo, "entity/kathoga");

		// Head/Neck:
		this.lookHeadScaleX = 0.5F;
		this.lookHeadScaleY = 0.5F;
		this.lookNeckScaleX = 0.5F;
		this.lookNeckScaleY = 0.5F;
		this.bigChildHead = true;

		// Trophy:
		this.trophyScale = 1.2F;
		this.trophyOffset = new float[] {0.0F, 0.0F, -0.4F};
    }
}
