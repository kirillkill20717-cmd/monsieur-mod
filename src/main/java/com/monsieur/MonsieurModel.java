package com.monsieur;

import com.monsieur.entity.MonsieurEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartNames;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.util.Mth;

public class MonsieurModel extends HumanoidModel<MonsieurEntity> {
    // Режим рендера только головы в тёмной комнате Зеркала
    public static boolean mirrorHeadOnlyMode = false;

    private final ModelPart mask;
    private final ModelPart rightPupil;
    private final ModelPart leftPupil;

    public MonsieurModel(ModelPart root) {
        super(root);
        this.mask = this.head.getChild("mask");
        this.rightPupil = this.head.getChild("right_pupil");
        this.leftPupil = this.head.getChild("left_pupil");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        // Голова (базовый куб 8x8x8)
        PartDefinition head = partdefinition.addOrReplaceChild(PartNames.HEAD,
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                PartPose.offset(0.0F, -6.0F, 0.0F));

        // Второй слой головы (шляпа / волосы)
        partdefinition.addOrReplaceChild(PartNames.HAT,
                CubeListBuilder.create().texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.5F)),
                PartPose.offset(0.0F, -6.0F, 0.0F));

        // Согнутая 3D-маска поверх лица (левая часть с чёрной полосой < половины, правая белая с кровавой слезой)
        PartDefinition mask = head.addOrReplaceChild("mask",
                CubeListBuilder.create(),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        // Правая створка (с точки зрения игрока — левая сторона с чёрной полосой у края)
        mask.addOrReplaceChild("mask_right",
                CubeListBuilder.create().texOffs(0, 64).addBox(-4.5F, -8.2F, -1.0F, 5.0F, 8.4F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -4.75F, 0.0F, -0.22F, 0.0F));

        // Левая створка (с точки зрения игрока — правая белая сторона с красной глазницей и слезой)
        mask.addOrReplaceChild("mask_left",
                CubeListBuilder.create().texOffs(16, 64).addBox(-0.5F, -8.2F, -1.0F, 5.0F, 8.4F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -4.75F, 0.0F, 0.22F, 0.0F));

        // Узкие светящиеся зрачки глубоко за прорезями маски (опущены, чтобы не уходили наверх)
        head.addOrReplaceChild("right_pupil",
                CubeListBuilder.create().texOffs(32, 64).addBox(-0.22F, -0.42F, -0.2F, 0.45F, 0.85F, 0.4F),
                PartPose.offset(-2.15F, -3.75F, -4.25F));

        head.addOrReplaceChild("left_pupil",
                CubeListBuilder.create().texOffs(36, 64).addBox(-0.22F, -0.42F, -0.2F, 0.45F, 0.85F, 0.4F),
                PartPose.offset(2.15F, -3.75F, -4.25F));

        // Тело
        partdefinition.addOrReplaceChild(PartNames.BODY,
                CubeListBuilder.create().texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F),
                PartPose.offset(0.0F, -6.0F, 0.0F));

        // Руки (опущенные плечи)
        partdefinition.addOrReplaceChild(PartNames.RIGHT_ARM,
                CubeListBuilder.create().texOffs(40, 16).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(-5.0F, -3.0F, 0.0F));

        partdefinition.addOrReplaceChild(PartNames.LEFT_ARM,
                CubeListBuilder.create().texOffs(32, 48).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(5.0F, -3.0F, 0.0F));

        // Ноги
        partdefinition.addOrReplaceChild(PartNames.RIGHT_LEG,
                CubeListBuilder.create().texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(-1.9F, 9.0F, 0.0F));

        partdefinition.addOrReplaceChild(PartNames.LEFT_LEG,
                CubeListBuilder.create().texOffs(16, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(1.9F, 9.0F, 0.0F));

        return LayerDefinition.create(meshdefinition, 64, 128);
    }

    @Override
    public void setupAnim(MonsieurEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        // Если рендерим в Зеркале — скрываем тело, руки и ноги, оставляя только голову в темноте!
        boolean showBody = !mirrorHeadOnlyMode;
        this.body.visible = showBody;
        this.rightArm.visible = showBody;
        this.leftArm.visible = showBody;
        this.rightLeg.visible = showBody;
        this.leftLeg.visible = showBody;

        this.head.y = mirrorHeadOnlyMode ? 18.0F : -6.0F;
        this.hat.y = this.head.y;

        this.body.y = -6.0F;
        this.body.yScale = 1.25F;

        this.rightArm.y = -3.0F;
        this.rightArm.yScale = 1.25F;

        this.leftArm.y = -3.0F;
        this.leftArm.yScale = 1.25F;

        this.rightLeg.y = 9.0F;
        this.rightLeg.yScale = 1.25F;

        this.leftLeg.y = 9.0F;
        this.leftLeg.yScale = 1.25F;

        // Расслабленные руки за спиной на 1-й стадии
        if (entity.getStage() == 0 && !mirrorHeadOnlyMode) {
            this.rightArm.xRot = 0.35F;
            this.rightArm.yRot = 0.22F;
            this.rightArm.zRot = -0.10F;

            this.leftArm.xRot = 0.35F;
            this.leftArm.yRot = -0.22F;
            this.leftArm.zRot = 0.10F;
        }

        // Плавное слежение зрачков строго в пределах прорезей маски
        float lookX = Mth.clamp(netHeadYaw / 75.0F, -0.35F, 0.35F);
        float lookY = Mth.clamp(headPitch / 75.0F, -0.18F, 0.28F);

        this.rightPupil.x = -2.15F + lookX;
        this.rightPupil.y = -3.75F + lookY;

        this.leftPupil.x = 2.15F + lookX;
        this.leftPupil.y = -3.75F + lookY;
    }
}
