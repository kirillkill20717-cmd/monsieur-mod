package com.monsieur;

import com.mojang.blaze3d.platform.InputConstants;
import com.monsieur.entity.MonsieurEntity;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import org.lwjgl.glfw.GLFW;

public class MonsieurClient implements ClientModInitializer {
    public static final ModelLayerLocation MONSIEUR_LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(MonsieurMod.MOD_ID, "monsieur"), "main");

    public static KeyMapping openMirrorKey;

    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(MONSIEUR_LAYER, MonsieurModel::createBodyLayer);
        EntityRendererRegistry.register(MonsieurMod.MONSIEUR, MonsieurRenderer::new);

        openMirrorKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.monsieur.open_mirror",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_M,
                "category.monsieur"
        ));

        // При входе в новый мир сбрасываем состояние первой встречи (пока не увидим его вживую)
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            MonsieurMirrorScreen.resetEncounter();
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // Проверяем, не появился ли Мсье рядом с игроком — если да, он проявляется в Зеркале!
            if (client.level != null && client.player != null && client.player.tickCount % 10 == 0) {
                AABB box = client.player.getBoundingBox().inflate(48.0);
                if (!client.level.getEntitiesOfClass(MonsieurEntity.class, box).isEmpty()) {
                    MonsieurMirrorScreen.markEncountered();
                }
            }

            while (openMirrorKey.consumeClick()) {
                if (client.screen == null) {
                    client.setScreen(new MonsieurMirrorScreen());
                }
            }
        });

        // Записываем сплетни жителей из Action Bar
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
