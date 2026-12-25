package com.monsieur.client;

import com.monsieur.MonsieurMod;
import com.monsieur.entity.MonsieurEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.util.Identifier;

public class MonsieurRenderer extends MobEntityRenderer<MonsieurEntity, MonsieurModel> {
    private static final Identifier TEXTURE = Identifier.of(MonsieurMod.MOD_ID, "textures/entity/monsieur.png");

    public MonsieurRenderer(EntityRendererFactory.Context context) {
        super(context, new MonsieurModel(context.getPart(MonsieurClient.MONSIEUR_LAYER)), 0.5f);
    }

    @Override
    public Identifier getTexture(MonsieurEntity entity) {
        return TEXTURE;
    }
}
