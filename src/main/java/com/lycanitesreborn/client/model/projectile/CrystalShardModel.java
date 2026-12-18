package com.lycanitesreborn.client.model.projectile;

import com.lycanitesreborn.client.manager.ClientManager;
import com.lycanitesreborn.LycanitesReborn;
import com.lycanitesreborn.client.model.projectile.base.ProjectileObjModel;
import com.lycanitesreborn.client.renderer.layer.projectile.LayerProjectileBase;
import com.lycanitesreborn.core.entity.base.BaseProjectileEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Vector4f;

@OnlyIn(Dist.CLIENT)
public class CrystalShardModel extends ProjectileObjModel {
    public CrystalShardModel() {
        this(1.0F);
    }

    public CrystalShardModel(float shadowSize) {

        // Load Model:
        this.initModel("crystalshard", LycanitesReborn.modInfo, "projectile/crystalshard");
    }

    @Override
    public void animatePart(String partName, BaseProjectileEntity entity, float time, float distance, float loop, float lookY, float lookX, float scale) {
        super.animatePart(partName, entity, time, distance, loop, lookY, lookX, scale);
        this.rotate(0, 0, loop * 8);
    }

    /**
     * Returns the coloring to be used for this part and layer.
     **/
    @Override
    public Vector4f getPartColor(String partName, BaseProjectileEntity entity, LayerProjectileBase layer, float loop) {
        float glowSpeed = 40;
        float glow = loop * glowSpeed % 360;
        float color = ((float) Math.cos(Math.toRadians(glow)) * 0.1f) + 0.9f;
        return new Vector4f(color, color, color, 1);
    }

    @Override
    public int getBrightness(String partName, LayerProjectileBase layer, BaseProjectileEntity entity, int brightness) {
        return ClientManager.FULL_BRIGHT;
    }
}
