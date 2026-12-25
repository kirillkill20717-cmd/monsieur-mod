package com.monsieur.client;

import com.monsieur.MonsieurMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.util.Identifier;

public class MonsieurClient implements ClientModInitializer {
    public static final EntityModelLayer MONSIEUR_LAYER =
            new EntityModelLayer(Identifier.of(MonsieurMod.MOD_ID, "monsieur"), "main");

    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(MONSIEUR_LAYER, MonsieurModel::getTexturedModelData);
        EntityRendererRegistry.register(MonsieurMod.MONSIEUR, MonsieurRenderer::new);
    }
}
