package com.hr1.silhouette.client;

import com.hr1.silhouette.SilhouetteMod;
import com.hr1.silhouette.entity.SilhouetteEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public final class SilhouetteEntityRenderer extends MobRenderer<SilhouetteEntity, SilhouetteEntityRenderState, SilhouetteEntityModel> {
    private static final ResourceLocation TEXTURE = SilhouetteMod.id("textures/entity/silhouette.png");

    public SilhouetteEntityRenderer(EntityRendererProvider.Context context) {
        super(context, new SilhouetteEntityModel(context.bakeLayer(ModEntityModelLayers.SILHOUETTE)), 0.35F);
    }

    @Override
    public SilhouetteEntityRenderState createRenderState() {
        return new SilhouetteEntityRenderState();
    }

    @Override
    public ResourceLocation getTextureLocation(SilhouetteEntityRenderState state) {
        return TEXTURE;
    }
}
