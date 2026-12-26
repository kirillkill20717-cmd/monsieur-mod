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

        // Р“РѕР»РѕРІР° Рё С€Р»СЏРїР° (РІС‹СЃРѕС‚Р° 8, РЅРёР¶РЅРёР№ РєСЂР°Р№ РЅР° -13.0F, РІРµСЂС…РЅРёР№ РЅР° -21.0F -> РёС‚РѕРіРѕ 45 РїРёРєСЃРµР»РµР№ = 2.81 Р±Р»РѕРєР°)
        partdefinition.addOrReplaceChild(PartNames.HEAD,
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                PartPose.offset(0.0F, -13.0F, 0.0F));

        partdefinition.addOrReplaceChild(PartNames.HAT,
                CubeListBuilder.create().texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.5F)),
                PartPose.offset(0.0F, -13.0F, 0.0F));

        // РўСѓР»РѕРІРёС‰Рµ: Р±РµСЂРµРј РІРµСЂС…РЅРёРµ 12 РїРёРєСЃРµР»РµР№ С‚РµРєСЃС‚СѓСЂС‹ (16, 16) Рё СЂР°СЃС‚СЏРіРёРІР°РµРј РїРѕ Y (scaleY = 1.5F -> 12 * 1.5 = 18 РїРёРєСЃРµР»РµР№, РѕС‚ -13.0F РґРѕ 5.0F)
        partdefinition.addOrReplaceChild(PartNames.BODY,
                CubeListBuilder.create().texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F),
                PartPose.offset(0.0F, -13.0F, 0.0F));

        // Р СѓРєРё: СЃС‚Р°РЅРґР°СЂС‚РЅР°СЏ РґР»РёРЅР° 12 РїРёРєСЃРµР»РµР№ (40, 16 Рё 32, 48), СЂР°СЃС‚СЏРЅСѓС‚Р°СЏ РІ 1.5 СЂР°Р·Р° РґРѕ 18 РїРёРєСЃРµР»РµР№
        partdefinition.addOrReplaceChild(PartNames.RIGHT_ARM,
                CubeListBuilder.create().texOffs(40, 16).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(-5.0F, -11.0F, 0.0F));

        partdefinition.addOrReplaceChild(PartNames.LEFT_ARM,
                CubeListBuilder.create().texOffs(32, 48).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(5.0F, -11.0F, 0.0F));

        // РќРѕРіРё: СЃС‚Р°РЅРґР°СЂС‚РЅР°СЏ РґР»РёРЅР° 12 РїРёРєСЃРµР»РµР№ (0, 16 Рё 16, 48), СЂР°СЃС‚СЏРЅСѓС‚Р°СЏ РІ ~1.5833 СЂР°Р·Р° РґРѕ 19 РїРёРєСЃРµР»РµР№ (РѕС‚ 5.0F РґРѕ РїРѕР»Р° 24.0F)
        partdefinition.addOrReplaceChild(PartNames.RIGHT_LEG,
                CubeListBuilder.create().texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(-1.9F, 5.0F, 0.0F));

        partdefinition.addOrReplaceChild(PartNames.LEFT_LEG,
                CubeListBuilder.create().texOffs(16, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(1.9F, 5.0F, 0.0F));

        return LayerDefinition.create(meshdefinition, 64, 64);
    }

    @Override
    public void setupAnim(MonsieurEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        // Р¤РёРєСЃРёСЂСѓРµРј РїРѕР·РёС†РёРё Рё СЂР°СЃС‚СЏРіРёРІР°РµРј 12-РїРёРєСЃРµР»СЊРЅС‹Рµ РґРµС‚Р°Р»Рё С‚РµРєСЃС‚СѓСЂС‹ РґРѕ РЅСѓР¶РЅРѕР№ РІС‹СЃРѕС‚С‹ Р±РµР· РїСЂРѕР·СЂР°С‡РЅС‹С… РґС‹СЂ
        this.head.y = -13.0F;
        this.hat.y = -13.0F;

        this.body.y = -13.0F;
        this.body.yScale = 1.5F;

        this.rightArm.y = -11.0F;
        this.rightArm.yScale = 1.5F;

        this.leftArm.y = -11.0F;
        this.leftArm.yScale = 1.5F;

        this.rightLeg.y = 5.0F;
        this.rightLeg.yScale = 1.5833F;

        this.leftLeg.y = 5.0F;
        this.leftLeg.yScale = 1.5833F;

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
