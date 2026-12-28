package com.monsieur;

import com.mojang.blaze3d.platform.InputConstants;
import com.monsieur.entity.MonsieurEntity;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class MonsieurClient implements ClientModInitializer {
    public static final ModelLayerLocation MONSIEUR_LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(MonsieurMod.MOD_ID, "monsieur"), "main");

    public static KeyMapping openMirrorKey;

    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(MONSIEUR_LAYER, MonsieurModel::createBodyLayer);
        EntityRendererRegistry.register(MonsieurMod.MONSIEUR, MonsieurRenderer::new);

        BlockRenderLayerMap.INSTANCE.putBlock(MonsieurFlowers.ROSE, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(MonsieurFlowers.POTTED_ROSE, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(MonsieurFlowers.LAVENDER, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(MonsieurFlowers.POTTED_LAVENDER, RenderType.cutout());

        // Регистрируем встроенный виртуальный ресурспак в памяти для моделей цветов, горшков и русского перевода
        registerVirtualFlowerAssets();

        openMirrorKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.monsieur.open_mirror",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_M,
                "category.monsieur"
        ));

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            MonsieurMirrorScreen.resetEncounter();
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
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

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay) {
                String text = message.getString();
                if (text.contains("Житель ")) {
                    MonsieurMirrorScreen.recordGossip(text);
                }
            }
        });
    }

    private static void registerVirtualFlowerAssets() {
        Map<String, String> virtualJson = new HashMap<>();
        String[] flowers = {"rose", "lavender"};
        for (String flower : flowers) {
            virtualJson.put("blockstates/" + flower + ".json",
                    "{\"variants\":{\"\":{\"model\":\"monsieur:block/" + flower + "\"}}}");
            virtualJson.put("blockstates/potted_" + flower + ".json",
                    "{\"variants\":{\"\":{\"model\":\"monsieur:block/potted_" + flower + "\"}}}");
            virtualJson.put("models/block/" + flower + ".json",
                    "{\"parent\":\"minecraft:block/cross\",\"textures\":{\"cross\":\"monsieur:block/" + flower + "\"}}}");
            virtualJson.put("models/block/potted_" + flower + ".json",
                    "{\"parent\":\"minecraft:block/flower_pot_cross\",\"textures\":{\"plant\":\"monsieur:block/" + flower + "\"}}}");
            virtualJson.put("models/item/" + flower + ".json",
                    "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"monsieur:block/" + flower + "\"}}}");
        }
        virtualJson.put("lang/ru_ru.json",
                "{\"block.monsieur.rose\":\"Роза\",\"block.monsieur.potted_rose\":\"Роза в горшке\",\"block.monsieur.lavender\":\"Лаванда\",\"block.monsieur.potted_lavender\":\"Лаванда в горшке\"}");

        PackLocationInfo info = new PackLocationInfo(
                "monsieur_virtual_flowers",
                Component.literal("Monsieur Flowers Assets"),
                PackSource.BUILT_IN,
                Optional.empty()
        );

        PackResources resources = new PackResources() {
            @Nullable
            @Override
            public IoSupplier<InputStream> getRootResource(String... elements) {
                return null;
            }

            @Nullable
            @Override
            public IoSupplier<InputStream> getResource(PackType packType, ResourceLocation location) {
                if (packType == PackType.CLIENT_RESOURCES && location.getNamespace().equals(MonsieurMod.MOD_ID)) {
                    String content = virtualJson.get(location.getPath());
                    if (content != null) {
                        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
                        return () -> new ByteArrayInputStream(bytes);
                    }
                }
                return null;
            }

            @Override
            public void listResources(PackType packType, String namespace, String path, ResourceOutput resourceOutput) {
                if (packType == PackType.CLIENT_RESOURCES && namespace.equals(MonsieurMod.MOD_ID)) {
                    for (Map.Entry<String, String> entry : virtualJson.entrySet()) {
                        if (entry.getKey().startsWith(path)) {
                            byte[] bytes = entry.getValue().getBytes(StandardCharsets.UTF_8);
                            resourceOutput.accept(
                                    ResourceLocation.fromNamespaceAndPath(namespace, entry.getKey()),
                                    () -> new ByteArrayInputStream(bytes)
                            );
                        }
                    }
                }
            }

            @Override
            public Set<String> getNamespaces(PackType type) {
                return type == PackType.CLIENT_RESOURCES ? Set.of(MonsieurMod.MOD_ID) : Set.of();
            }

            @Nullable
            @Override
            public <T> T getMetadataSection(MetadataSectionSerializer<T> deserializer) throws IOException {
                return null;
            }

            @Override
            public PackLocationInfo location() {
                return info;
            }

            @Override
            public void close() {
            }
        };

        Pack pack = Pack.readMetaAndCreate(
                info,
                new Pack.ResourcesSupplier() {
                    @Override
                    public PackResources openPrimary(PackLocationInfo location) {
                        return resources;
                    }

                    @Override
                    public PackResources openFull(PackLocationInfo location, Pack.Metadata metadata) {
                        return resources;
                    }
                },
                PackType.CLIENT_RESOURCES,
                new PackSelectionConfig(true, Pack.Position.TOP, false)
        );

        if (pack != null) {
            Minecraft.getInstance().getResourcePackRepository().addPack(pack.getId());
        }
    }
}
