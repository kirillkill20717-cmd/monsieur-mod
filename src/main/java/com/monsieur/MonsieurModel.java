package com.monsieur;

import com.monsieur.entity.MonsieurEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartNames;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public class MonsieurModel extends HumanoidModel<MonsieurEntity> {
    private final ModelPart mask;
    private final ModelPart leftPupil;
    private final ModelPart rightPupil;

    // Храним прогресс взгляда для каждого заспавненного Месье (по его ID)
    private static final Map<Integer, Float> stareProgressMap = new HashMap<>();
    private static final Map<Integer, Float> lastTickMap = new HashMap<>();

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

        mask.addOrReplaceChild("mask_right_half",
                CubeListBuilder.create().texOffs(16, 64).addBox(-4.0F, -8.0F, 0.0F, 4.0F, 8.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.25F, 0.0F));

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

        // Тело и пиджак
        PartDefinition body = partdefinition.addOrReplaceChild(PartNames.BODY,
                CubeListBuilder.create().texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F),
                PartPose.offset(0.0F, -6.0F, 0.0F));

        body.addOrReplaceChild("jacket",
                CubeListBuilder.create().texOffs(16, 32).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.25F)),
                PartPose.ZERO);

        // Правая рука и рукав
        PartDefinition rightArm = partdefinition.addOrReplaceChild(PartNames.RIGHT_ARM,
                CubeListBuilder.create().texOffs(40, 16).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(-5.0F, -3.0F, 0.0F));

        rightArm.addOrReplaceChild("right_sleeve",
                CubeListBuilder.create().texOffs(40, 32).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.25F)),
                PartPose.ZERO);

        // Левая рука и рукав
        PartDefinition leftArm = partdefinition.addOrReplaceChild(PartNames.LEFT_ARM,
                CubeListBuilder.create().texOffs(32, 48).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(5.0F, -3.0F, 0.0F));

        leftArm.addOrReplaceChild("left_sleeve",
                CubeListBuilder.create().texOffs(48, 48).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.25F)),
                PartPose.ZERO);

        // Правая нога и штанина
        PartDefinition rightLeg = partdefinition.addOrReplaceChild(PartNames.RIGHT_LEG,
                CubeListBuilder.create().texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(-1.9F, 9.0F, 0.0F));

        rightLeg.addOrReplaceChild("right_pants",
                CubeListBuilder.create().texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.25F)),
                PartPose.ZERO);

        // Левая нога и штанина
        PartDefinition leftLeg = partdefinition.addOrReplaceChild(PartNames.LEFT_LEG,
                CubeListBuilder.create().texOffs(16, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(1.9F, 9.0F, 0.0F));

        leftLeg.addOrReplaceChild("left_pants",
                CubeListBuilder.create().texOffs(0, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.25F)),
                PartPose.ZERO);

        return LayerDefinition.create(meshdefinition, 64, 128);
    }

    private static float smoothStep(float edge0, float edge1, float x) {
        float t = Mth.clamp((x - edge0) / (edge1 - edge0), 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    // Проверяем, смотрит ли игрок на Месье (наведён прицел или смотрит в его сторону)
    private boolean isPlayerStaringAt(MonsieurEntity entity) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.crosshairPickEntity == entity) {
            return true;
        }
        Player player = mc.player;
        if (player == null || player.distanceToSqr(entity) > 256.0D) { // Дальше 16 блоков не считаем
            return false;
        }
        Vec3 lookVec = player.getViewVector(1.0F).normalize();
        Vec3 toEntity = entity.getEyePosition().subtract(player.getEyePosition()).normalize();
        // Косинус угла ~25 градусов (0.90) — засчитывается, даже если прицел чуть рядом с телом
        return lookVec.dot(toEntity) > 0.90D && player.hasLineOfSight(entity);
    }

    @Override
    public void setupAnim(MonsieurEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        // Обязательный сброс наклона головы по Z, чтобы голова НИКОГДА не крутилась пропеллером!
        this.head.zRot = 0.0F;
        this.body.xRot = 0.0F;

        // Ноги
        this.rightLeg.y = 9.0F;
        this.rightLeg.yScale = 1.25F;
        this.leftLeg.y = 9.0F;
        this.leftLeg.yScale = 1.25F;

        // Зрачки следят за игроком
        float lookX = Mth.clamp(netHeadYaw / 45.0F, -1.0F, 1.0F) * 0.25F;
        float lookY = Mth.clamp(headPitch / 45.0F, -0.5F, 1.0F) * 0.16F;

        this.rightPupil.x = -2.5F + lookX;
        this.rightPupil.y = -3.75F + lookY;
        this.leftPupil.x = 1.75F + lookX;
        this.leftPupil.y = -3.75F + lookY;

        // --- ОТСЧЁТ ВРЕМЕНИ, КОГДА НА НЕГО СМОТРЯТ ---
        int id = entity.getId();
        float lastTick = lastTickMap.getOrDefault(id, ageInTicks);
        float dt = Mth.clamp(ageInTicks - lastTick, 0.0F, 5.0F);
        lastTickMap.put(id, ageInTicks);

        float stareTicks = stareProgressMap.getOrDefault(id, 0.0F);
        if (isPlayerStaringAt(entity)) {
            stareTicks = Math.min(stareTicks + dt, 100.0F); // Копим до 5 секунд (100 тиков)
        } else {
            stareTicks = Math.max(stareTicks - dt * 1.5F, 0.0F); // Плавно возвращаем, если отвернулся
        }
        stareProgressMap.put(id, stareTicks);

        // --- ФАЗЫ АНИМАЦИИ ---
        // 0..35 тиков (1.75 сек взгляда): стоит с руками за спиной, слегка наклонив голову на игрока
        // 35..55 тиков: медленно выводит руки из-за спины и опускает по бокам
        // 55..80 тиков: складывает руки горизонтально друг над другом на груди (как на твоём рисунке!)
        // 75..95 тиков: гордо вытягивается вверх и приподнимает подбородок
        float armsOut = smoothStep(35.0F, 55.0F, stareTicks);
        float armsCross = smoothStep(55.0F, 80.0F, stareTicks);
        float prideStretch = smoothStep(75.0F, 95.0F, stareTicks);

        // 1. Вытягивание тела (+харизма)
        float stretch = 0.07F * prideStretch;
        float liftY = 1.05F * prideStretch;

        this.body.y = -6.0F - liftY;
        this.body.yScale = 1.25F + stretch;
        this.body.xRot = -0.05F * prideStretch; // Лёгкий гордый прогиб спины назад

        this.head.y = -6.0F - liftY;

        // 2. Голова: сначала слегка наклонена к игроку (как только начали смотреть), потом гордо приподнимается
        float tiltAmount = smoothStep(5.0F, 25.0F, stareTicks) * (1.0F - 0.5F * prideStretch);
        this.head.zRot = 0.14F * tiltAmount;        // Лёгкий харизматичный наклон набок
        this.head.xRot -= 0.15F * prideStretch;     // Приподнимает подбородок (показывает силу)
        this.hat.copyFrom(this.head);

        // 3. Руки (строго по твоему рисунку: одна горизонтально над другой!)
        this.rightArm.y = -3.0F - liftY;
        this.rightArm.yScale = 1.25F + stretch;
        this.leftArm.y = -3.0F - liftY;
        this.leftArm.yScale = 1.25F + stretch;

        // Поза 1: руки расслабленно за спиной
        float rX = 0.35F, rY = 0.22F, rZ = -0.10F;
        float lX = 0.35F, lY = -0.22F, lZ = 0.10F;

        // Поза 2: руки выходят из-за спины и выпрямляются вдоль тела
        
