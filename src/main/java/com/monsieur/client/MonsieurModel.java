package com.monsieur.client;

import com.monsieur.entity.MonsieurEntity;
import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelPartNames;

public class MonsieurModel extends BipedEntityModel<MonsieurEntity> {
    public MonsieurModel(ModelPart root) {
        super(root);
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData modelData = new ModelData();
        ModelPartData root = modelData.getRoot();

        // Голова (поднята выше из-за длинного тела)
        root.addChild(EntityModelPartNames.HEAD,
                ModelPartBuilder.create().uv(0, 0).cuboid(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                ModelTransform.pivot(0.0F, -13.0F, 0.0F));

        root.addChild(EntityModelPartNames.HAT,
                ModelPartBuilder.create().uv(32, 0).cuboid(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new Dilation(0.5F)),
                ModelTransform.pivot(0.0F, -13.0F, 0.0F));

        // Удлинённое туловище (18 пикселей вместо 12)
        root.addChild(EntityModelPartNames.BODY,
                ModelPartBuilder.create().uv(16, 16).cuboid(-4.0F, 0.0F, -2.0F, 8.0F, 18.0F, 4.0F),
                ModelTransform.pivot(0.0F, -13.0F, 0.0F));

        // Длинные руки (18 пикселей вместо 12)
        root.addChild(EntityModelPartNames.RIGHT_ARM,
                ModelPartBuilder.create().uv(40, 16).cuboid(-3.0F, -2.0F, -2.0F, 4.0F, 18.0F, 4.0F),
                ModelTransform.pivot(-5.0F, -11.0F, 0.0F));

        root.addChild(EntityModelPartNames.LEFT_ARM,
                ModelPartBuilder.create().uv(32, 48).cuboid(-1.0F, -2.0F, -2.0F, 4.0F, 18.0F, 4.0F),
                ModelTransform.pivot(5.0F, -11.0F, 0.0F));

        // Длинные ноги (19 пикселей вместо 12 -> итого рост ~45 пикс. / ~2.85 блока)
        root.addChild(EntityModelPartNames.RIGHT_LEG,
                ModelPartBuilder.create().uv(0, 16).cuboid(-2.0F, 0.0F, -2.0F, 4.0F, 19.0F, 4.0F),
                ModelTransform.pivot(-1.9F, 5.0F, 0.0F));

        root.addChild(EntityModelPartNames.LEFT_LEG,
                ModelPartBuilder.create().uv(16, 48).cuboid(-2.0F, 0.0F, -2.0F, 4.0F, 19.0F, 4.0F),
                ModelTransform.pivot(1.9F, 5.0F, 0.0F));

        return TexturedModelData.of(modelData, 64, 64);
    }

    @Override
    public void setAngles(MonsieurEntity entity, float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch) {
        // Стандартная анимация головы (слежка за игроком) и ходьбы ногами
        super.setAngles(entity, limbAngle, limbDistance, animationProgress, headYaw, headPitch);

        // На стадии 0 (базовая): руки аккуратно сложены за спиной
        if (entity.getStage() == 0) {
            this.rightArm.pitch = 0.45F;  // отведены назад
            this.rightArm.yaw = -0.35F;   // сведены к центру спины
            this.rightArm.roll = 0.1F;

            this.leftArm.pitch = 0.45F;
            this.leftArm.yaw = 0.35F;
            this.leftArm.roll = -0.1F;
        }
    }
}
