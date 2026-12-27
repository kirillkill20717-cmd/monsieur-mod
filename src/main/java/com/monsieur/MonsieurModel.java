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

        // Согнутая 3D-маска поверх лица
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

        // Маленькие узкие зрачки за маской
        head.addOrReplaceChild("right_pupil",
                CubeListBuilder.create().texOffs(32, 64).addBox(-0.225F, -0.425F, -0.25F, 0.45F, 0.85F, 0.5F),
                PartPose.offset(-2.5F, -3.75F, -4.25F));

        head.addOrReplaceChild("left_pupil",
                CubeListBuilder.create().texOffs(36, 64).addBox(-0.225F, -0.425F, -0.25F, 0.45F, 0.85F, 0.5F),
                PartPose.offset(1.75F, -3.75F, -4.25F));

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

    // Вспомогательная функция для супер-плавного перехода (Ease-In-Out)
    private static float smoothProgress(float ticks, float startTick, float endTick) {
        float t = Mth.clamp((ticks - startTick) / (endTick - startTick), 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    @Override
    public void setupAnim(MonsieurEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        // Базовые масштабы и высоты
        this.rightLeg.y = 9.0F;
        this.rightLeg.yScale = 1.25F;
        this.leftLeg.y = 9.0F;
        this.leftLeg.yScale = 1.25F;

        // Зрачки всегда следят за игроком
        float lookX = Mth.clamp(netHeadYaw / 45.0F, -1.0F, 1.0F) * 0.25F;
        float lookY = Mth.clamp(headPitch / 45.0F, -0.5F, 1.0F) * 0.16F;

        this.rightPupil.x = -2.5F + lookX;
        this.rightPupil.y = -3.75F + lookY;
        this.leftPupil.x = 1.75F + lookX;
        this.leftPupil.y = -3.75F + lookY;

        // --- ТЕСТОВАЯ АНИМАЦИЯ (+ХАРИЗМА) ---
        // Фаза 1 (0..30 тиков): стоит с руками за спиной, голова чуть наклонена на игрока
        // Фаза 2 (30..75 тиков): медленно выводит руки из-за спины и скрещивает на груди
        // Фаза 3 (65..95 тиков): вытягивается вверх и гордо приподнимает подбородок
        float armsOutProgress = smoothProgress(ageInTicks, 30.0F, 52.0F);   // Выпрямление рук из-за спины
        float armsCrossProgress = smoothProgress(ageInTicks, 50.0F, 80.0F); // Скрещивание на груди
        float tallPrideProgress = smoothProgress(ageInTicks, 65.0F, 95.0F); // Вытягивание + подъём головы

        // 1. Вытягивание тела (рост + осанка)
        float stretch = 0.06F * tallPrideProgress; // +6% к высоте торса
        float liftY = 0.9F * tallPrideProgress;    // Смещение вверх, чтобы ноги не ушли под землю

        this.body.y = -6.0F - liftY;
        this.body.yScale = 1.25F + stretch;
        this.body.xRot = -0.05F * tallPrideProgress; // Лёгкий гордый прогиб спины назад

        this.head.y = -6.0F - liftY;
        this.hat.y = -6.0F - liftY;

        // 2. Голова: сначала любопытный наклон набок к игроку, потом гордо приподнимает подбородок
        float initialHeadTilt = 0.16F * (1.0F - 0.5F * tallPrideProgress); // Сначала наклон сильнее, потом выравнивается наполовину
        float chinUp = -0.14F * tallPrideProgress; // Отрицательный xRot поднимает лицо/подбородок вверх!

        this.head.zRot += initialHeadTilt;
        this.head.xRot += chinUp;
        this.hat.copyFrom(this.head);

        // 3. Движение рук (только когда не бежит/не машет ими при ходьбе)
        this.rightArm.y = -3.0F - liftY;
        this.rightArm.yScale = 1.25F + stretch;
        this.leftArm.y = -3.0F - liftY;
        this.leftArm.yScale = 1.25F + stretch;

        // Поза А: руки за спиной
        float rX = 0.35F, rY = 0.22F, rZ = -0.10F;
        float lX = 0.35F, lY = -0.22F, lZ = 0.10F;

        // Переход в Позу Б: руки выпрямляются по швам с лёгким разворотом плеч
        rX = Mth.lerp(armsOutProgress, rX, -0.05F);
        rY = Mth.lerp(armsOutProgress, rY, 0.0F);
        rZ = Mth.lerp(armsOutProgress, rZ, 0.08F);

        lX = Mth.lerp(armsOutProgress, lX, -0.05F);
        lY = Mth.lerp(armsOutProgress, lY, 0.0F);
        lZ = Mth.lerp(armsOutProgress, lZ, -0.08F);

        // Переход в Позу В: руки скрещиваются на груди (одна чуть выше другой, чтобы не мерцали текстуры)
        rX = Mth.lerp(armsCrossProgress, rX, -0.82F);
        rY = Mth.lerp(armsCrossProgress, rY, -0.48F);
        rZ = Mth.lerp(armsCrossProgress, rZ, -0.38F);

        lX = Mth.lerp(armsCrossProgress, lX, -0.72F);
        lY = Mth.lerp(armsCrossProgress, lY, 0.48F);
        lZ = Mth.lerp(armsCrossProgress, lZ, 0.38F);

        // Лёгкое живое «дыхание» после завершения анимации
        float breath = Mth.sin(ageInTicks * 0.08F) * 0.025F * tallPrideProgress;

        this.rightArm.xRot = rX + breath;
        this.rightArm.yRot = rY;
        this.rightArm.zRot = rZ + breath;

        this.leftArm.xRot = lX + breath;
        this.leftArm.yRot = lY;
        this.leftArm.zRot = lZ - breath;
    }
}
