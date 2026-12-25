package com.monsieur.client;

import com.monsieur.MonsieurMod;
import com.monsieur.entity.MonsieurEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class MonsieurRenderer extends MobRenderer<MonsieurEntity, MonsieurModel> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(MonsieurMod.MOD_ID, "textures/entity/monsieur.png");

    public MonsieurRenderer(EntityRendererProvider.Context context) {
        super(context, new MonsieurModel(context.bakeLayer(MonsieurClient.MONSIEUR_LAYER)), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(MonsieurEntity entity) {
        return TEXTURE;
    }
}
