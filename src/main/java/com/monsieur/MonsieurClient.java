package com.monsieur;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

public class MonsieurClient implements ClientModInitializer {
    public static final ModelLayerLocation MONSIEUR_LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(MonsieurMod.MOD_ID, "monsieur"), "main");

    public static KeyMapping openMirrorKey;

    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(MONSIEUR_LAYER, MonsieurModel::createBodyLayer);
        EntityRendererRegistry.register(MonsieurMod.MONSIEUR, MonsieurRenderer::new);

        // Клавиша M для открытия Зеркала Господина (можно назначить на экранную кнопку в лаунчере)
        openMirrorKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.monsieur.open_mirror",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_M,
                "category.monsieur"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMirrorKey.consumeClick()) {
                if (client.screen == null) {
                    client.setScreen(new MonsieurMirrorScreen());
                }
            }
        });

        // Автоматически записываем услышанные сплетни жителей из Action Bar в правую страницу Зеркала
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay) {
                String text = message.getString();
                if (text.contains("Житель ")) {
                    MonsieurMirrorScreen.recordGossip(text);
                }
            }
        });
    }
}
