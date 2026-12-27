package com.monsieur;

import com.monsieur.entity.MonsieurEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartNames;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.util.Mth;

public class MonsieurModel extends HumanoidModel<MonsieurEntity> {
    private final ModelPart mask;
    private final ModelPart leftPupil;
    private final ModelPart rightPupil;

    public MonsieurModel(ModelPart root) {
        super(root);
        this.mask = this.head.getChild("mask");
        this.leftPupil = this.head.getChild("left_pupil");
        this.rightPupil = this.head.getChild("right_pupil");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        // Голова и второй слой (шляпа / волосы)
        PartDefinition head = partdefinition.addOrReplaceChild(PartNames.HEAD,
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                PartPose.offset(0.0F, -6.0F, 0.0F));

        partdefinition.addOrReplaceChild(PartNames.HAT,
                CubeListBuilder.create().texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.5F)),
                PartPose.offset(0.0F, -6.0F, 0.0F));

        // Согнутая 3D-маска поверх лица (z = -5.65F .. -4.65F — спереди перед глазами!)
        PartDefinition mask = head.addOrReplaceChild("mask",
                CubeListBuilder.create(),
                PartPose.offset(0.0F, 0.0F, -5.65F));

        // Правая сторона головы (зритель видит СЛЕВА): чёрная полоса сбоку + вырез для белого глаза
        mask.addOrReplaceChild("mask_right_half",
                CubeListBuilder.create().texOffs(16, 64).addBox(-4.0F, -8.0F, 0.0F, 4.0F, 8.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.25F, 0.0F));

        // Левая сторона головы (зритель видит СПРАВА): полностью белая сторона + багровый вырез и слеза
        mask.addOrReplaceChild("mask_left_half",
                CubeListBuilder.create().texOffs(0, 64).addBox(0.0F, -8.0F, 0.0F, 4.0F, 8.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.25F, 0.0F));

        // Маленькие УЗКИЕ глаза, спрятанные ГЛУБОКО ЗА МАСКОЙ (z = -4.25F, позади задней стенки маски -4.65F!)
        // Размеры: ширина 0.45F, высота 0.85F — узкие живые зрачки в глубине глазниц
        head.addOrReplaceChild("right_pupil",
                CubeListBuilder.create().texOffs(32, 64).addBox(-0.225F, -0.425F, -0.25F, 0.45F, 0.85F, 0.5F),
                PartPose.offset(-2.5F, -4.25F, -4.25F));

        head.addOrReplaceChild("left_pupil",
                CubeListBuilder.create().texOffs(36, 64).addBox(-0.225F, -0.425F, -0.25F, 0.45F, 0.85F, 0.5F),
                PartPose.offset(1.75F, -4.25F, -4.25F));

        // Тело и пиджак (2-й слой)
        PartDefinition body = partdefinition.addOrReplaceChild(PartNames.BODY,
                CubeListBuilder.create().texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F),
                PartPose.offset(0.0F, -6.0F, 0.0F));

        body.addOrReplaceChild("jacket",
                CubeListBuilder.create().texOffs(16, 32).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.25F)),
                PartPose.ZERO);

        // Правая рука и рукав (2-й слой)
        PartDefinition rightArm = partdefinition.addOrReplaceChild(PartNames.RIGHT_ARM,
                CubeListBuilder.create().texOffs(40, 16).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(-5.0F, -3.0F, 0.0F));

        rightArm.addOrReplaceChild("right_sleeve",
                CubeListBuilder.create().texOffs(40, 32).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.25F)),
                PartPose.ZERO);

        // Левая рука и рукав (2-й слой)
        PartDefinition leftArm = partdefinition.addOrReplaceChild(PartNames.LEFT_ARM,
                CubeListBuilder.create().texOffs(32, 48).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(5.0F, -3.0F, 0.0F));

        leftArm.addOrReplaceChild("left_sleeve",
                CubeListBuilder.create().texOffs(48, 48).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.25F)),
                PartPose.ZERO);

        // Правая нога и штанина (2-й слой)
        PartDefinition rightLeg = partdefinition.addOrReplaceChild(PartNames.RIGHT_LEG,
                CubeListBuilder.create().texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(-1.9F, 9.0F, 0.0F));

        rightLeg.addOrReplaceChild("right_pants",
                CubeListBuilder.create().texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.25F)),
                PartPose.ZERO);

        // Левая нога и штанина (2-й слой)
        PartDefinition leftLeg = partdefinition.addOrReplaceChild(PartNames.LEFT_LEG,
                CubeListBuilder.create().texOffs(16, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(1.9F, 9.0F, 0.0F));

        leftLeg.addOrReplaceChild("left_pants",
                CubeListBuilder.create().texOffs(0, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.25F)),
                PartPose.ZERO);

        return LayerDefinition.create(meshdefinition, 64, 128);
    }

    @Override
    public void setupAnim(MonsieurEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        this.head.y = -6.0F;
        this.hat.y = -6.0F;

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

        // Живое движение зрачков:
        // 1) Слежение за поворотом головы (когда игрок обходит моба или прыгает)
        float lookX = Mth.clamp(netHeadYaw / 35.0F, -1.0F, 1.0F) * 0.36F;
        float lookY = Mth.clamp(headPitch / 35.0F, -1.0F, 1.0F) * 0.28F;

        // 2) Резкие «живые» переводы взгляда (сканирование окружения: влево-вправо-вверх-вниз)
        float scanWave = Mth.sin(ageInTicks * 0.07F) + 0.5F * Mth.sin(ageInTicks * 0.19F);
        float dartX = Mth.clamp(scanWave * 0.28F, -0.32F, 0.32F);
        float dartY = Mth.clamp(Mth.cos(ageInTicks * 0.05F) * 0.18F, -0.20F, 0.20F);

        float totalX = Mth.clamp(lookX + dartX, -0.45F, 0.45F);
        float totalY = Mth.clamp(lookY + dartY, -0.35F, 0.35F);

        this.rightPupil.x = -2.5F + totalX;
        this.rightPupil.y = -4.25F + totalY;

        this.leftPupil.x = 1.75F + totalX;
        this.leftPupil.y = -4.25F + totalY;

        // Расслабленные руки за спиной на стадии 0
        if (entity.getStage() == 0) {
            this.rightArm.xRot = 0.35F;
            this.rightArm.yRot = 0.22F;
            this.rightArm.zRot = -0.10F;

            this.leftArm.xRot = 0.35F;
            this.leftArm.yRot = -0.22F;
            this.leftArm.zRot = 0.10F;
        }
    }
}
