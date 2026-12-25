package com.monsieur;

import com.monsieur.MonsieurMod;
import com.monsieur.client.MonsieurModel;
import com.monsieur.client.MonsieurRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;

public class MonsieurClient implements ClientModInitializer {
    public static final ModelLayerLocation MONSIEUR_LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(MonsieurMod.MOD_ID, "monsieur"), "main");

    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(MONSIEUR_LAYER, MonsieurModel::createBodyLayer);
        EntityRendererRegistry.register(MonsieurMod.MONSIEUR, MonsieurRenderer::new);
    }
}
