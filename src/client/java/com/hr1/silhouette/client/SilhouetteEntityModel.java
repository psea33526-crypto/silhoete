package com.hr1.silhouette.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

import java.io.IOException;

public final class SilhouetteEntityModel extends EntityModel<SilhouetteEntityRenderState> {
    // Runtime uses the exported Minecraft JSON while the .bbmodel stays as editable source.
    private static final String MODEL_RESOURCE = "/assets/silhouette/models/entity/silhouette.json";
    private static final LayerDefinition TEXTURED_MODEL_DATA = createTexturedModelData();

    public SilhouetteEntityModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition getTexturedModelData() {
        return TEXTURED_MODEL_DATA;
    }

    @Override
    public void setupAnim(SilhouetteEntityRenderState state) {
        super.setupAnim(state);
        // The exported Blockbench model already matches the in-game upright pose.
        this.root().xRot = 0.0F;
    }

    private static LayerDefinition createTexturedModelData() {
        try {
            return BlockbenchEntityModelLoader.load(MODEL_RESOURCE, 64, 64);
        } catch (IOException exception) {
            return fallbackTexturedModelData();
        }
    }

    private static LayerDefinition fallbackTexturedModelData() {
        net.minecraft.client.model.geom.builders.MeshDefinition mesh = new net.minecraft.client.model.geom.builders.MeshDefinition();
        net.minecraft.client.model.geom.builders.PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("head", net.minecraft.client.model.geom.builders.CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F), net.minecraft.client.model.geom.PartPose.offset(0.0F, 4.0F, 0.0F));
        root.addOrReplaceChild("body", net.minecraft.client.model.geom.builders.CubeListBuilder.create().texOffs(32, 0).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F), net.minecraft.client.model.geom.PartPose.offset(0.0F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_arm", net.minecraft.client.model.geom.builders.CubeListBuilder.create().texOffs(48, 16).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F), net.minecraft.client.model.geom.PartPose.offset(-5.0F, 14.0F, 0.0F));
        root.addOrReplaceChild("right_arm", net.minecraft.client.model.geom.builders.CubeListBuilder.create().texOffs(48, 16).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F), net.minecraft.client.model.geom.PartPose.offset(5.0F, 14.0F, 0.0F));
        root.addOrReplaceChild("left_leg", net.minecraft.client.model.geom.builders.CubeListBuilder.create().texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), net.minecraft.client.model.geom.PartPose.offset(-2.0F, 24.0F, 0.0F));
        root.addOrReplaceChild("right_leg", net.minecraft.client.model.geom.builders.CubeListBuilder.create().texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), net.minecraft.client.model.geom.PartPose.offset(2.0F, 24.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }
}
