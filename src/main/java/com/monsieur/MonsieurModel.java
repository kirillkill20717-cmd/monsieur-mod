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

        // Р“РѕР»РѕРІР° Рё С€Р»СЏРїР° (РѕРїСѓС‰РµРЅС‹ РЅР° 4 РїРёРєСЃРµР»СЏ РЅРёР¶Рµ: y = -9.0F -> РѕР±С‰РёР№ СЂРѕСЃС‚ 41 РїРёРєСЃРµР»СЊ = ~2.56 Р±Р»РѕРєР°)
        partdefinition.addOrReplaceChild(PartNames.HEAD,
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                PartPose.offset(0.0F, -9.0F, 0.0F));

        partdefinition.addOrReplaceChild(PartNames.HAT,
                CubeListBuilder.create().texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.5F)),
                PartPose.offset(0.0F, -9.0F, 0.0F));

        // РўРµР»Рѕ: РѕСЃС‚Р°РІР»СЏРµРј РґР»РёРЅРЅС‹Рј (18 РїРёРєСЃРµР»РµР№, РѕС‚ -9.0F РґРѕ 9.0F)
        partdefinition.addOrReplaceChild(PartNames.BODY,
                CubeListBuilder.create().texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F),
                PartPose.offset(0.0F, -9.0F, 0.0F));

        // Р СѓРєРё: РѕС‚ РїР»РµС‡ РЅР° y = -7.0F, РґР»РёРЅР° 18 РїРёРєСЃРµР»РµР№
        partdefinition.addOrReplaceChild(PartNames.RIGHT_ARM,
                CubeListBuilder.create().texOffs(40, 16).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(-5.0F, -7.0F, 0.0F));

        partdefinition.addOrReplaceChild(PartNames.LEFT_ARM,
                CubeListBuilder.create().texOffs(32, 48).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(5.0F, -7.0F, 0.0F));

        // РќРѕРіРё: СѓРєРѕСЂРѕС‡РµРЅС‹ СЃ 19 РґРѕ 15 РїРёРєСЃРµР»РµР№ (РѕС‚ y = 9.0F РґРѕ РїРѕР»Р° 24.0F, yScale = 1.25F)
        partdefinition.addOrReplaceChild(PartNames.RIGHT_LEG,
                CubeListBuilder.create().texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(-1.9F, 9.0F, 0.0F));

        partdefinition.addOrReplaceChild(PartNames.LEFT_LEG,
                CubeListBuilder.create().texOffs(16, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(1.9F, 9.0F, 0.0F));

        return LayerDefinition.create(meshdefinition, 64, 64);
    }

    @Override
    public void setupAnim(MonsieurEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        // РћР±РЅРѕРІР»С‘РЅРЅС‹Рµ РїРѕР·РёС†РёРё РїРѕРґ СѓРєРѕСЂРѕС‡РµРЅРЅС‹Рµ РЅРѕРіРё Рё РґР»РёРЅРЅС‹Р№ С‚РѕСЂСЃ
        this.head.y = -9.0F;
        this.hat.y = -9.0F;

        this.body.y = -9.0F;
        this.body.yScale = 1.5F;

        this.rightArm.y = -7.0F;
        this.rightArm.yScale = 1.5F;

        this.leftArm.y = -7.0F;
        this.leftArm.yScale = 1.5F;

        this.rightLeg.y = 9.0F;
        this.rightLeg.yScale = 1.25F;

        this.leftLeg.y = 9.0F;
        this.leftLeg.yScale = 1.25F;

        // Р СѓРєРё Р·Р° СЃРїРёРЅРѕР№: СЃРІРµРґРµРЅС‹ РІРЅСѓС‚СЂСЊ Рє С†РµРЅС‚СЂСѓ СЃРїРёРЅС‹ (\ /)
        if (entity.getStage() == 0) {
            this.rightArm.xRot = 0.45F;
            this.rightArm.yRot = 0.35F;
            this.rightArm.zRot = -0.22F;

            this.leftArm.xRot = 0.45F;
            this.leftArm.yRot = -0.35F;
            this.leftArm.zRot = 0.22F;
        }
    }
}
