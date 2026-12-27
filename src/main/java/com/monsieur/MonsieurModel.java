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

    // Храним прогресс взгляда (в тиках, 3 минуты = 3600 тиков) и результат редкого шанса для каждого Месье
    private static final Map<Integer, Float> stareTicksMap = new HashMap<>();
    private static final Map<Integer, Float> lastTickMap = new HashMap<>();
    private static final Map<Integer, Boolean> charismaRolledMap = new HashMap<>();
    private static final Map<Integer, Boolean> charismaAllowedMap = new HashMap<>();

    // 3 минуты = 180 секунд = 3600 тиков
    private static final float REQUIRED_STARE_TICKS = 3600.0F;
    // Редкий шанс (20% после 3 минут пристального взгляда на 8-9 стадии в настроении "Слегка обижен")
    private static final float CHARISMA_POSE_CHANCE = 0.20F;

    public MonsieurModel(ModelPart root) {
        super(root);
        this.mask = this.head.getChild("mask");
        this.leftPupil = this.head.getChild("left_pupil");
        this.rightPupil = this.head.getChild("right_pupil");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition head = partdefinition.addOrReplaceChild(PartNames.HEAD,
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                PartPose.offset(0.0F, -6.0F, 0.0F));

        partdefinition.addOrReplaceChild(PartNames.HAT,
                CubeListBuilder.create().texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.5F)),
                PartPose.offset(0.0F, -6.0F, 0.0F));

        PartDefinition mask = head.addOrReplaceChild("mask",
                CubeListBuilder.create(),
                PartPose.offset(0.0F, 0.0F, -5.65F));

        mask.addOrReplaceChild("mask_right_half",
                CubeListBuilder.create().texOffs(16, 64).addBox(-4.0F, -8.0F, 0.0F, 4.0F, 8.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.25F, 0.0F));

        mask.addOrReplaceChild("mask_left_half",
                CubeListBuilder.create().texOffs(0, 64).addBox(0.0F, -8.0F, 0.0F, 4.0F, 8.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.25F, 0.0F));

        head.addOrReplaceChild("right_pupil",
                CubeListBuilder.create().texOffs(32, 64).addBox(-0.225F, -0.425F, -0.25F, 0.45F, 0.85F, 0.5F),
                PartPose.offset(-2.5F, -3.75F, -4.25F));

        head.addOrReplaceChild("left_pupil",
                CubeListBuilder.create().texOffs(36, 64).addBox(-0.225F, -0.425F, -0.25F, 0.45F, 0.85F, 0.5F),
                PartPose.offset(1.75F, -3.75F, -4.25F));

        PartDefinition body = partdefinition.addOrReplaceChild(PartNames.BODY,
                CubeListBuilder.create().texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F),
                PartPose.offset(0.0F, -6.0F, 0.0F));

        body.addOrReplaceChild("jacket",
                CubeListBuilder.create().texOffs(16, 32).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.25F)),
                PartPose.ZERO);

        PartDefinition rightArm = partdefinition.addOrReplaceChild(PartNames.RIGHT_ARM,
                CubeListBuilder.create().texOffs(40, 16).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(-5.0F, -3.0F, 0.0F));

        rightArm.addOrReplaceChild("right_sleeve",
                CubeListBuilder.create().texOffs(40, 32).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.25F)),
                PartPose.ZERO);

        PartDefinition leftArm = partdefinition.addOrReplaceChild(PartNames.LEFT_ARM,
                CubeListBuilder.create().texOffs(32, 48).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(5.0F, -3.0F, 0.0F));

        leftArm.addOrReplaceChild("left_sleeve",
                CubeListBuilder.create().texOffs(48, 48).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.25F)),
                PartPose.ZERO);

        PartDefinition rightLeg = partdefinition.addOrReplaceChild(PartNames.RIGHT_LEG,
                CubeListBuilder.create().texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(-1.9F, 9.0F, 0.0F));

        rightLeg.addOrReplaceChild("right_pants",
                CubeListBuilder.create().texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.25F)),
                PartPose.ZERO);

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

    private boolean isPlayerStaringAt(MonsieurEntity entity) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.crosshairPickEntity == entity) {
            return true;
        }
        Player player = mc.player;
        if (player == null || player.distanceToSqr(entity) > 256.0D) {
            return false;
        }
        Vec3 lookVec = player.getViewVector(1.0F).normalize();
        Vec3 toEntity = entity.getEyePosition().subtract(player.getEyePosition()).normalize();
        return lookVec.dot(toEntity) > 0.90D && player.hasLineOfSight(entity);
    }

    @Override
    public void setupAnim(MonsieurEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        this.head.zRot = 0.0F;
        this.body.xRot = 0.0F;

        this.rightLeg.y = 9.0F;
        this.rightLeg.yScale = 1.25F;
        this.leftLeg.y = 9.0F;
        this.leftLeg.yScale = 1.25F;

        // Зрачки следят за игроком (на 8-9 стадии при обиде чуть сужаются/дрожат)
        int stage = entity.getStage();
        int mood = entity.getMood();

        float twitch = (stage >= 8 && mood == MonsieurEntity.MOOD_UNPREDICTABLE)
                ? Mth.sin(ageInTicks * 1.7F) * 0.04F : 0.0F;

        float lookX = Mth.clamp(netHeadYaw / 45.0F, -1.0F, 1.0F) * 0.25F + twitch;
        float lookY = Mth.clamp(headPitch / 45.0F, -0.5F, 1.0F) * 0.16F;

        this.rightPupil.x = -2.5F + lookX;
        this.rightPupil.y = -3.75F + lookY;
        this.leftPupil.x = 1.75F + lookX;
        this.leftPupil.y = -3.75F + lookY;

        // --- УСЛОВИЕ ПАСХАЛКИ (+ХАРИЗМА) ---
        // Только на 8-й или 9-й стадии + настроение "Слегка обижен" (MOOD_SLIGHTLY_OFFENDED)
        // + смотреть на него непрерывно 3 минуты (3600 тиков) + редкий шанс!
        int id = entity.getId();
        float lastTick = lastTickMap.getOrDefault(id, ageInTicks);
        float dt = Mth.clamp(ageInTicks - lastTick, 0.0F, 5.0F);
        lastTickMap.put(id, ageInTicks);

        boolean eligibleState = (stage == 8 || stage == 9) && (mood == MonsieurEntity.MOOD_SLIGHTLY_OFFENDED);
        float stareTicks = stareTicksMap.getOrDefault(id, 0.0F);

        if (eligibleState && isPlayerStaringAt(entity)) {
            stareTicks = Math.min(stareTicks + dt, REQUIRED_STARE_TICKS + 65.0F);

            // Как только игрок просмотрел полные 3 минуты (3600 тиков), один раз бросаем кубик на редкий шанс
            if (stareTicks >= REQUIRED_STARE_TICKS && !charismaRolledMap.getOrDefault(id, false)) {
                charismaRolledMap.put(id, true);
                boolean lucky = entity.getRandom().nextFloat() < CHARISMA_POSE_CHANCE;
                charismaAllowedMap.put(id, lucky);
            }
        } else {
            // Если отвёл взгляд или стадия/настроение сменились — плавно возвращаем позу и сбрасываем таймер
            stareTicks = Math.max(stareTicks - dt * 6.0F, 0.0F);
            if (stareTicks == 0.0F) {
                charismaRolledMap.put(id, false);
                charismaAllowedMap.put(id, false);
            }
        }
        stareTicksMap.put(id, stareTicks);

        // Прогресс самой анимации после прохождения 3-минутного рубежа и выпадения шанса (0..65 тиков = ~3.2 сек)
        boolean playCharisma = charismaAllowedMap.getOrDefault(id, false);
        float animTicks = playCharisma ? Math.max(0.0F, stareTicks - REQUIRED_STARE_TICKS) : 0.0F;

        float armsOut = smoothStep(0.0F, 20.0F, animTicks);
        float armsCross = smoothStep(20.0F, 45.0F, animTicks);
        float prideStretch = smoothStep(40.0F, 60.0F, animTicks);

        float stretch = 0.07F * prideStretch;
        float liftY = 1.05F * prideStretch;

        this.body.y = -6.0F - liftY;
        this.body.yScale = 1.25F + stretch;
        this.body.xRot = -0.05F * prideStretch;

        this.head.y = -6.0F - liftY;

        // Лёгкий характерный наклон головы в зависимости от стадии и настроения
        float baseStageTilt = switch (stage) {
            case 2, 3 -> 0.08F;   // Наблюдатель / Любопытство: лёгкий интерес
            case 6, 7 -> 0.11F;   // Симпатия / Влюблённость: мягкий наклон
            case 8, 9 -> (mood == MonsieurEntity.MOOD_SLIGHTLY_OFFENDED) ? -0.10F : 0.13F; // При обиде отворачивает голову чуть в другую сторону
            default -> 0.0F;
        };

        this.head.zRot = Mth.lerp(prideStretch, baseStageTilt, 0.07F);
        this.head.xRot -= 0.15F * prideStretch;
        this.hat.copyFrom(this.head);

        // Позиция и масштаб рук
        float rightShoulderDrop = 3.5F * armsCross;
        float leftShoulderDrop = 1.5F * armsCross;

        this.rightArm.y = -3.0F - liftY + rightShoulderDrop;
        this.rightArm.z = Mth.lerp(armsCross, 0.0F, -2.2F);
        this.rightArm.yScale = 1.25F + stretch;

        this.leftArm.y = -3.0F - liftY + leftShoulderDrop;
        this.leftArm.z = Mth.lerp(armsCross, 0.0F, -2.6F);
        this.leftArm.yScale = 1.25F + stretch;

        // Базовая стойка по стадиям (если пасхалка ещё не сработала)
        // На ранних стадиях (1-5) — строгие руки за спиной; на 6+ — чуть более расслабленные вдоль тела
        float baseRX = (stage <= 5) ? 0.35F : 0.12F;
        float baseRY = (stage <= 5) ? 0.22F : 0.08F;
        float baseRZ = (stage <= 5) ? -0.10F : -0.05F;

        float baseLX = (stage <= 5) ? 0.35F : 0.12F;
        float baseLY = (stage <= 5) ? -0.22F : -0.08F;
        float baseLZ = (stage <= 5) ? 0.10F : 0.05F;

        // Если идущий моб шагает (limbSwingAmount > 0.05) и не в позе харизмы — оставляем шаги из super.setupAnim
        if (limbSwingAmount > 0.05F && animTicks == 0.0F) {
            return;
        }

        // Фаза 1 -> Фаза 2: выпрямление рук
        float rX = Mth.lerp(armsOut, baseRX, -0.05F);
        float rY = Mth.lerp(armsOut, baseRY, 0.0F);
        float rZ = Mth.lerp(armsOut, baseRZ, 0.05F);

        float lX = Mth.lerp(armsOut, baseLX, -0.05F);
        float lY = Mth.lerp(armsOut, baseLY, 0.0F);
        float lZ = Mth.lerp(armsOut, baseLZ, -0.05F);

        // Фаза 2 -> Фаза 3: наша идеальная горизонтальная поза скрещенных рук "_"
        rX = Mth.lerp(armsCross, rX, -0.15F);
        rY = Mth.lerp(armsCross, rY, -0.10F);
        rZ = Mth.lerp(armsCross, rZ, -1.55F);

        lX = Mth.lerp(armsCross, lX, -0.15F);
        lY = Mth.lerp(armsCross, lY, 0.10F);
        lZ = Mth.lerp(armsCross, lZ, 1.55F);

        float breath = Mth.sin(ageInTicks * 0.08F) * 0.015F * prideStretch;

        this.rightArm.xRot = rX + breath;
        this.rightArm.yRot = rY;
        this.rightArm.zRot = rZ;

        this.leftArm.xRot = lX + breath;
        this.leftArm.yRot = lY;
        this.leftArm.zRot = lZ;
    }
}
