package com.altnoir.poopsky.client.model;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.world.entity.LivingEntity;

public class SnailShellArmorModel extends HumanoidModel<net.minecraft.client.renderer.entity.state.HumanoidRenderState> {
    public SnailShellArmorModel() {
        super(createRoot());
        ModelPart shell = body.getChild("shell");
        shell.xScale = 1.5F;
        shell.yScale = 1.5F;
        shell.zScale = 1.5F;
    }

    private static ModelPart createRoot() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        PartDefinition root = mesh.getRoot();
        for (String part : new String[]{"head", "hat", "body", "right_arm", "left_arm", "right_leg", "left_leg"}) {
            root.addOrReplaceChild(part, CubeListBuilder.create(), PartPose.ZERO);
        }
        root.getChild("body").addOrReplaceChild("shell", CubeListBuilder.create()
                        .texOffs(0, 14).addBox(-3.5F, -8, -4, 7, 8, 8)
                        .texOffs(30, 25).addBox(-3.5F, -1.6F, -1, 7, 2, 6, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(0, 9, 0, -(float) Math.PI * 5 / 8, 0, 0));
        return LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }
}
