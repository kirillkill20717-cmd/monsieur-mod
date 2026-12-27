package com.monsieur;

import com.monsieur.entity.MonsieurEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

public class MonsieurRenderer extends HumanoidMobRenderer<MonsieurEntity, MonsieurModel> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("monsieur", "textures/entity/monsieur_skin_with_mask.png");

    private static final RenderType EYES_GLOW =
            RenderType.eyes(ResourceLocation.fromNamespaceAndPath("monsieur", "textures/entity/monsieur_eyes_glow.png"));

    public MonsieurRenderer(EntityRendererProvider.Context context) {
        super(context, new MonsieurModel(context.bakeLayer(MonsieurClient.MONSIEUR_LAYER)), 0.5F);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return EYES_GLOW;
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(MonsieurEntity entity) {
        return TEXTURE;
    }
}
