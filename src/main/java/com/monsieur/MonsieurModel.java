package com.monsieur;

import com.monsieur.entity.MonsieurEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartNames;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

public class MonsieurModel extends HumanoidModel<MonsieurEntity> {
    public MonsieurModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        partdefinition.addOrReplaceChild(PartNames.HEAD,
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                PartPose.offset(0.0F, -13.0F, 0.0F));

        partdefinition.addOrReplaceChild(PartNames.HAT,
                CubeListBuilder.create().texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.5F)),
                PartPose.offset(0.0F, -13.0F, 0.0F));

        partdefinition.addOrReplaceChild(PartNames.BODY,
                CubeListBuilder.create().texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 18.0F, 4.0F),
                PartPose.offset(0.0F, -13.0F, 0.0F));

        partdefinition.addOrReplaceChild(PartNames.RIGHT_ARM,
                CubeListBuilder.create().texOffs(40, 16).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 18.0F, 4.0F),
                PartPose.offset(-5.0F, -11.0F, 0.0F));

        partdefinition.addOrReplaceChild(PartNames.LEFT_ARM,
                CubeListBuilder.create().texOffs(32, 48).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 18.0F, 4.0F),
                PartPose.offset(5.0F, -11.0F, 0.0F));

        partdefinition.addOrReplaceChild(PartNames.RIGHT_LEG,
                CubeListBuilder.create().texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 19.0F, 4.0F),
                PartPose.offset(-1.9F, 5.0F, 0.0F));

        partdefinition.addOrReplaceChild(PartNames.LEFT_LEG,
                CubeListBuilder.create().texOffs(16, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 19.0F, 4.0F),
                PartPose.offset(1.9F, 5.0F, 0.0F));

        return LayerDefinition.create(meshdefinition, 64, 64);
    }

    @Override
    public void setupAnim(MonsieurEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        // Возвращаем высоты частей тела, которые сбросил super.setupAnim()
        this.head.y = -13.0F;
        this.hat.y = -13.0F;
        this.body.y = -13.0F;
        this.rightArm.y = -11.0F;
        this.leftArm.y = -11.0F;
        this.rightLeg.y = 5.0F;
        this.leftLeg.y = 5.0F;

        if (entity.getStage() == 0) {
            this.rightArm.xRot = 0.45F;
            this.rightArm.yRot = -0.35F;
            this.rightArm.zRot = 0.1F;

            this.leftArm.xRot = 0.45F;
            this.leftArm.yRot = 0.35F;
            this.leftArm.zRot = -0.1F;
        }
    }
}
