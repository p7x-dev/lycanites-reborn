package com.lycanitesreborn.client.model.creature.elemental;

import com.lycanitesreborn.client.manager.ClientManager;
import com.lycanitesreborn.LycanitesReborn;
import com.lycanitesreborn.client.model.template.ModelTemplateElemental;
import com.lycanitesreborn.client.renderer.entity.creature.CreatureRenderer;
import com.lycanitesreborn.client.renderer.layer.creature.LayerCreatureBase;
import com.lycanitesreborn.client.renderer.layer.creature.LayerCreatureEffect;
import com.lycanitesreborn.core.entity.base.BaseCreatureEntity;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Vector2f;

@OnlyIn(Dist.CLIENT)
public class ModelCinder extends ModelTemplateElemental {
    public ModelCinder() {
        this(1.0F);
    }
    
    public ModelCinder(float shadowSize) {

		// Load Model:
		this.initModel("cinder", LycanitesReborn.modInfo, "entity/cinder");

		// Trophy:
		this.trophyScale = 1.2F;
		this.trophyOffset = new float[] {0.0F, 0.0F, -0.4F};
    }

	@Override
	public void addCustomLayers(CreatureRenderer renderer) {
		super.addCustomLayers(renderer);
		renderer.addLayer(new LayerCreatureEffect(renderer, "eyes"));
	}

	@Override
	public int getBrightness(String partName, LayerCreatureBase layer, BaseCreatureEntity entity, int brightness) {
		return ClientManager.FULL_BRIGHT;
	}

	@Override
	public boolean getGlow(BaseCreatureEntity entity, LayerCreatureBase layer) {
		if(layer != null) {
			return super.getGlow(entity, layer);
		}
		return true;
	}

	@Override
	public Vector2f getBaseTextureOffset(String partName, Entity entity, boolean trophy, float loop) {
    	if(partName.contains("effect")) {
    		return super.getBaseTextureOffset(partName, entity, trophy, loop);
		}
		return new Vector2f(loop, 0);
	}
}
