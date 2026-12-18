package com.lycanitesreborn.client.model.creature.biped;

import com.lycanitesreborn.LycanitesReborn;
import com.lycanitesreborn.client.model.template.ModelTemplateBiped;
import com.lycanitesreborn.client.renderer.entity.creature.CreatureRenderer;
import com.lycanitesreborn.client.renderer.util.CustomRenderStates;
import com.lycanitesreborn.client.renderer.layer.creature.LayerCreatureEffect;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class ModelPixen extends ModelTemplateBiped {

	// ==================================================
  	//                    Constructors
  	// ==================================================
    public ModelPixen() {
        this(1.0F);
    }

    public ModelPixen(float shadowSize) {
    	// Load Model:
    	this.initModel("pixen", LycanitesReborn.modInfo, "entity/pixen");

        // Scales:
        this.trophyScale = 1.8F;
        this.trophyOffset = new float[] {0.0F, -0.05F, -0.1F};
        this.wingScale = 4;
    }

    @Override
    public void addCustomLayers(CreatureRenderer renderer) {
        super.addCustomLayers(renderer);
        renderer.addLayer(new LayerCreatureEffect(renderer, "glow", true, CustomRenderStates.BLEND.ADD.id, true));
    }
}
