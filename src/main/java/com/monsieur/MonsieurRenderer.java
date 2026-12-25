package com.monsieur;

import com.monsieur.entity.MonsieurEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class MonsieurRenderer extends MobRenderer<MonsieurEntity, MonsieurModel> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("monsieur", "textures/entity/monsieur.png");

    public MonsieurRenderer(EntityRendererProvider.Context context) {
        super(context, new MonsieurModel(context.bakeLayer(MonsieurClient.MONSIEUR_LAYER)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(MonsieurEntity entity) {
        return TEXTURE;
    }
}
