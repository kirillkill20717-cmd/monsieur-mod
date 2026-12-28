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
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.world.phys.AABB;
import org.lwjgl.glfw.GLFW;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class MonsieurClient implements ClientModInitializer {
    public static final ModelLayerLocation MONSIEUR_LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(MonsieurMod.MOD_ID, "monsieur"), "main");

    public static KeyMapping openMirrorKey;
    private static boolean flowerPackLoaded = false;

    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(MONSIEUR_LAYER, MonsieurModel::createBodyLayer);
        EntityRendererRegistry.register(MonsieurMod.MONSIEUR, MonsieurRenderer::new);

        BlockRenderLayerMap.INSTANCE.putBlock(MonsieurFlowers.ROSE, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(MonsieurFlowers.POTTED_ROSE, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(MonsieurFlowers.LAVENDER, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(MonsieurFlowers.POTTED_LAVENDER, RenderType.cutout());

        createAndEnableFlowerResourcePack();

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
            if (!flowerPackLoaded && client.getResourcePackRepository() != null) {
                flowerPackLoaded = true;
                PackRepository repo = client.getResourcePackRepository();
                repo.reload();
                if (repo.addPack("file/monsieur_flowers.zip")) {
                    client.options.updateResourcePacks(repo);
                    client.reloadResourcePacks();
                }
            }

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

    private static void createAndEnableFlowerResourcePack() {
        try {
            Path resourcePacksDir = FabricLoader.getInstance().getGameDir().resolve("resourcepacks");
            Files.createDirectories(resourcePacksDir);
            Path zipPath = resourcePacksDir.resolve("monsieur_flowers.zip");

            try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipPath.toFile()))) {
                writeZipEntry(zos, "pack.mcmeta",
                        "{\"pack\":{\"pack_format\":34,\"description\":\"Monsieur Assets\"}}");

                String[] flowers = {"rose", "lavender"};
                for (String flower : flowers) {
                    writeZipEntry(zos, "assets/monsieur/blockstates/" + flower + ".json",
                            "{\"variants\":{\"\":{\"model\":\"monsieur:block/" + flower + "\"}}}");
                    writeZipEntry(zos, "assets/monsieur/blockstates/potted_" + flower + ".json",
                            "{\"variants\":{\"\":{\"model\":\"monsieur:block/potted_" + flower + "\"}}}");
                    writeZipEntry(zos, "assets/monsieur/models/block/" + flower + ".json",
                            "{\"parent\":\"minecraft:block/cross\",\"textures\":{\"cross\":\"monsieur:block/" + flower + "\"}}}");
                    writeZipEntry(zos, "assets/monsieur/models/block/potted_" + flower + ".json",
                            "{\"parent\":\"minecraft:block/flower_pot_cross\",\"textures\":{\"plant\":\"monsieur:block/" + flower + "\"}}}");
                    writeZipEntry(zos, "assets/monsieur/models/item/" + flower + ".json",
                            "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"monsieur:block/" + flower + "\"}}}");
                }

                // Модели и 16x16 иконки для Записки Месье и Театрального пера
                writeZipEntry(zos, "assets/monsieur/models/item/monsieur_note.json",
                        "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"monsieur:item/monsieur_note\"}}}");
                writeZipEntry(zos, "assets/monsieur/models/item/theatre_feather.json",
                        "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"monsieur:item/theatre_feather\"}}}");

                writeZipBytes(zos, "assets/monsieur/textures/item/monsieur_note.png", buildNoteIconPng());
                writeZipBytes(zos, "assets/monsieur/textures/item/theatre_feather.png", buildFeatherIconPng());

                writeZipEntry(zos, "assets/monsieur/lang/ru_ru.json",
                        "{\"block.monsieur.rose\":\"Роза\",\"block.monsieur.potted_rose\":\"Роза в горшке\",\"block.monsieur.lavender\":\"Лаванда\",\"block.monsieur.potted_lavender\":\"Лаванда в горшке\",\"item.monsieur.monsieur_note\":\"Записка Господина\",\"item.monsieur.theatre_feather\":\"Театральное перо\"}");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static byte[] buildNoteIconPng() throws Exception {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 3; y <= 13; y++) {
            for (int x = 3; x <= 12; x++) {
                boolean border = (x == 3 || x == 12 || y == 3 || y == 13);
                img.setRGB(x, y, border ? 0xFF8C7A5B : 0xFFE8DEC8);
            }
        }
        // Тёмные строчки текста и алая сургучная печать
        for (int x = 5; x <= 10; x++) {
            img.setRGB(x, 5, 0xFF3A3228);
            img.setRGB(x, 7, 0xFF3A3228);
        }
        img.setRGB(9, 10, 0xFFB81D24);
        img.setRGB(10, 10, 0xFF8A1118);
        img.setRGB(9, 11, 0xFF8A1118);
        img.setRGB(10, 11, 0xFFB81D24);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "PNG", baos);
        return baos.toByteArray();
    }

    private static byte[] buildFeatherIconPng() throws Exception {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < 11; i++) {
            int x = 3 + i;
            int y = 12 - i;
            img.setRGB(x, y, 0xFF1F1B24);
            if (i >= 2) {
                img.setRGB(x - 1, y, 0xFF4A2545);
                img.setRGB(x, y + 1, 0xFF2F1D36);
            }
            if (i >= 4 && i <= 8) {
                img.setRGB(x - 2, y, 0xFF7B2C4E);
            }
        }
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "PNG", baos);
        return baos.toByteArray();
    }

    private static void writeZipEntry(ZipOutputStream zos, String path, String content) throws Exception {
        zos.putNextEntry(new ZipEntry(path));
        zos.write(content.getBytes(StandardCharsets.UTF_8));
        zos.closeEntry();
    }

    private static void writeZipBytes(ZipOutputStream zos, String path, byte[] data) throws Exception {
        zos.putNextEntry(new ZipEntry(path));
        zos.write(data);
        zos.closeEntry();
    }
}
