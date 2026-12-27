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

        float lookX = Mth.clamp(netHeadYaw / 45.0F, -1.0F, 1.0F) * 0.25F;
        float lookY = Mth.clamp(headPitch / 45.0F, -0.5F, 1.0F) * 0.16F;

        this.rightPupil.x = -2.5F + lookX;
        this.rightPupil.y = -3.75F + lookY;
        this.leftPupil.x = 1.75F + lookX;
        this.leftPupil.y = -3.75F + lookY;

        int id = entity.getId();
        float lastTick = lastTickMap.getOrDefault(id, ageInTicks);
        float dt = Mth.clamp(ageInTicks - lastTick, 0.0F, 5.0F);
        lastTickMap.put(id, ageInTicks);

        float stareTicks = stareProgressMap.getOrDefault(id, 0.0F);
        if (isPlayerStaringAt(entity)) {
            stareTicks = Math.min(stareTicks + dt, 100.0F);
        } else {
            stareTicks = Math.max(stareTicks - dt * 1.5F, 0.0F);
        }
        stareProgressMap.put(id, stareTicks);

        float armsOut = smoothStep(35.0F, 55.0F, stareTicks);
        float armsCross = smoothStep(55.0F, 80.0F, stareTicks);
        float prideStretch = smoothStep(75.0F, 95.0F, stareTicks);

        float stretch = 0.07F * prideStretch;
        float liftY = 1.05F * prideStretch;

        this.body.y = -6.0F - liftY;
        this.body.yScale = 1.25F + stretch;
        this.body.xRot = -0.05F * prideStretch;

        this.head.y = -6.0F - liftY;

        float tiltAmount = smoothStep(5.0F, 25.0F, stareTicks) * (1.0F - 0.5F * prideStretch);
        this.head.zRot = 0.14F * tiltAmount;
        this.head.xRot -= 0.15F * prideStretch;
        this.hat.copyFrom(this.head);

        // Опускаем плечи чуть ниже при скрещивании рук (+3.5F по Y для правой, +1.5F для левой),
        // чтобы руки легли строго горизонтально ("_") одна поверх другой в районе груди/живота!
        float rightShoulderDrop = 3.5F * armsCross;
        float leftShoulderDrop = 1.5F * armsCross;

        this.rightArm.y = -3.0F - liftY + rightShoulderDrop;
        this.rightArm.z = Mth.lerp(armsCross, 0.0F, -2.2F); // Чуть выводим вперёд перед пиджаком, чтобы не утопали в груди
        this.rightArm.yScale = 1.25F + stretch;

        this.leftArm.y = -3.0F - liftY + leftShoulderDrop;
        this.leftArm.z = Mth.lerp(armsCross, 0.0F, -2.6F);  // Левая чуть впереди правой, чтобы легла сверху без наложения
        this.leftArm.yScale = 1.25F + stretch;

        // Поза 1: руки расслабленно за спиной
        float rX = 0.35F, rY = 0.22F, rZ = -0.10F;
        float lX = 0.35F, lY = -0.22F, lZ = 0.10F;

        // Поза 2: руки выходят из-за спины и выпрямляются вдоль тела
        rX = Mth.lerp(armsOut, rX, -0.05F);
        rY = Mth.lerp(armsOut, rY, 0.0F);
        rZ = Mth.lerp(armsOut, rZ, 0.05F);

        lX = Mth.lerp(armsOut, lX, -0.05F);
        lY = Mth.lerp(armsOut, lY, 0.0F);
        lZ = Mth.lerp(armsOut, lZ, -0.05F);

        // Поза 3: строгие горизонтальные линии "_" одна над другой!
        // Секрет: в Minecraft оси вращаются в порядке Z -> Y -> X!
        // Поэтому сначала кладём руку на 90° (1.57F) вбок по Z (отрицательный zRot для правой, положительный для левой — уводят кулаки ВНУТРЬ к центру),
        // а yRot и xRot оставляем почти на 0, чтобы руки не задирались вверх к лицу!
        rX = Mth.lerp(armsCross, rX, -0.15F);
        rY = Mth.lerp(armsCross, rY, -0.10F);
        rZ = Mth.lerp(armsCross, rZ, -1.55F);  // Строго горизонтально "_" вправо (к центру)

        lX = Mth.lerp(armsCross, lX, -0.15F);
        lY = Mth.lerp(armsCross, lY, 0.10F);
        lZ = Mth.lerp(armsCross, lZ, 1.55F);   // Строго горизонтально "_" влево (к центру, поверх правой!)

        float breath = Mth.sin(ageInTicks * 0.08F) * 0.015F * prideStretch;

        this.rightArm.xRot = rX + breath;
        this.rightArm.yRot = rY;
        this.rightArm.zRot = rZ;

        this.leftArm.xRot = lX + breath;
        this.leftArm.yRot = lY;
        this.leftArm.zRot = lZ;
    }
}
