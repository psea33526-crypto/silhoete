package com.hr1.silhouette.client;

import com.hr1.silhouette.SilhouetteMod;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;

public final class ModEntityModelLayers {
    public static final ModelLayerLocation SILHOUETTE = createMain("silhouette");

    private ModEntityModelLayers() {
    }

    public static void registerModelLayers() {
        EntityModelLayerRegistry.registerModelLayer(SILHOUETTE, SilhouetteEntityModel::getTexturedModelData);
    }

    private static ModelLayerLocation createMain(String name) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(SilhouetteMod.MOD_ID, name), "main");
    }
}
