package com.monsieur;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class MonsieurAdvancements {

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTING.register(MonsieurAdvancements::installDatapack);
    }

    public static void grant(ServerPlayer player, String id) {
        if (player == null || player.getServer() == null) return;
        ResourceLocation loc = ResourceLocation.fromNamespaceAndPath(MonsieurMod.MOD_ID, id);
        AdvancementHolder holder = player.getServer().getAdvancements().get(loc);
        if (holder == null) return;

        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(holder);
        if (!progress.isDone()) {
            for (String criterion : progress.getRemainingCriteria()) {
                player.getAdvancements().award(holder, criterion);
            }
            // Тот самый небесный звук достижения-испытания!
            player.level().playSound(
                    null,
                    player.blockPosition(),
                    SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                    SoundSource.MASTER,
                    0.95F,
                    1.0F
            );
        }
    }

    private static void installDatapack(MinecraftServer server) {
        try {
            Path datapacksDir = server.getWorldPath(LevelResource.DATAPACK_DIR);
            Path packRoot = datapacksDir.resolve("monsieur_advancements");
            Path advDir = packRoot.resolve("data").resolve(MonsieurMod.MOD_ID).resolve("advancement");
            Files.createDirectories(advDir);

            String mcmeta = """
                    {
                      "pack": {
                        "pack_format": 48,
                        "description": "Monsieur Story Advancements"
                      }
                    }
                    """;
            Files.writeString(packRoot.resolve("pack.mcmeta"), mcmeta, StandardCharsets.UTF_8);

            // 1. Корень ветки: Театр Теней 1661
            writeAdv(advDir, "root", null, "monsieur:theatre_feather",
                    "Театр Теней 1661",
                    "Впервые почувствовать чьё-то пристальное присутствие в темноте",
                    "task", true, false,
                    "\"background\": \"minecraft:textures/block/black_concrete.png\",");

            // 2. Язык цветов
            writeAdv(advDir, "gift_flower", "monsieur:root", "minecraft:blue_orchid",
                    "Язык цветов",
                    "Преподнести Господину цветок или угощение и тронуть его память",
                    "goal", true, false, "");

            // 3. Письмо из 1661-го
            writeAdv(advDir, "read_note", "monsieur:root", "monsieur:monsieur_note",
                    "Письмо из 1661-го",
                    "Прочитать записку, оставленную таинственным джентльменом",
                    "task", true, false, "");

            // 4. Сквозняк в темноте (задул факел)
            writeAdv(advDir, "extinguish_torch", "monsieur:root", "minecraft:soul_torch",
                    "Сквозняк в темноте",
                    "Почувствовать, как чей-то холодный вздох гасит ваш свет",
                    "task", true, false, "");

            // 5. Тайный знак (подкинул улику в сундук)
            writeAdv(advDir, "chest_clue", "monsieur:read_note", "minecraft:chest",
                    "Тайный знак",
                    "Обнаружить, что Господин оставил подарок прямо в вашем сундуке",
                    "goal", true, false, "");
                      // 6. Раз... Два... Три... (выиграть в прятки)
            writeAdv(advDir, "win_hide_and_seek", "monsieur:root", "minecraft:ender_eye",
                    "Раз... Два... Три...",
                    "Переиграть Господина в прятки, скрывшись в тишине за укрытием",
                    "challenge", true, false, "");

            // 7. Смелость или безумие? (погладить)
            writeAdv(advDir, "pet_monsieur", "monsieur:gift_flower", "monsieur:rose",
                    "Смелость или безумие?",
                    "Осмелиться погладить Господина и услышать его тихое мурлыканье",
                    "goal", true, false, "");

            // 8. Опасная партия (ударить и вызвать гнев)
            writeAdv(advDir, "anger_monsieur", "monsieur:win_hide_and_seek", "minecraft:iron_sword",
                    "Опасная партия",
                    "Вызвать гнев Господина и испытать на себе его злопамятность",
                    "challenge", true, true, "");

            // 9. Акт V: Присутствие
            writeAdv(advDir, "stage_5", "monsieur:pet_monsieur", "minecraft:soul_lantern",
                    "Акт V: Присутствие",
                    "Завоевать доверие: теперь он больше не прячется в тенях",
                    "goal", true, false, "");

            // 10. Акт X: Навсегда в пьесе
            writeAdv(advDir, "stage_10", "monsieur:stage_5", "minecraft:amethyst_cluster",
                    "Акт X: Навсегда в пьесе",
                    "Достичь предела одержимости — ваша история сплелась с его",
                    "challenge", true, false, "");

            server.reloadResources(server.getPackRepository().getSelectedIds());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void writeAdv(
            Path dir,
            String name,
            String parent,
            String iconItem,
            String title,
            String description,
            String frame,
            boolean showToast,
            boolean hidden,
            String extraDisplay
    ) throws Exception {
        String parentLine = (parent == null) ? "" : "\"parent\": \"" + parent + "\",";
        String json = """
                {
                  %s
                  "display": {
                    %s
                    "icon": { "id": "%s" },
                    "title": { "text": "%s" },
                    "description": { "text": "%s" },
                    "frame": "%s",
                    "show_toast": %s,
                    "announce_to_chat": true,
                    "hidden": %s
                  },
                  "criteria": {
                    "unlocked": {
                      "trigger": "minecraft:impossible"
                    }
                  }
                }
                """.formatted(parentLine, extraDisplay, iconItem, title, description, frame, showToast, hidden);

        Files.writeString(dir.resolve(name + ".json"), json, StandardCharsets.UTF_8);
    }
}
