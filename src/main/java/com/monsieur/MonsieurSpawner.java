package com.monsieur;

import com.monsieur.entity.MonsieurEntity;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class MonsieurSpawner {
    private static final Map<UUID, Integer> PLAYER_ACTIVITY = new HashMap<>();
    private static final Map<UUID, Integer> LAST_ADVANCEMENT_COUNT = new HashMap<>();
    private static long lastSpawnAttemptDay = -1;

    public static void register() {
        // 1. Ломание блоков добавляет активность (+2)
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (!world.isClientSide()) {
                addActivity(player.getUUID(), 2);
            }
        });

        // 2. Постройка / использование блоков добавляет активность (+1)
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (!world.isClientSide()) {
                addActivity(player.getUUID(), 1);
            }
            return InteractionResult.PASS;
        });

        // 3. Убийство существ добавляет сильную активность (+5)
        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, entity, killedEntity) -> {
            if (entity instanceof ServerPlayer player) {
                addActivity(player.getUUID(), 5);
            }
        });

        // 4. Основной тик проверки активности и ночного спавна (раз в 5 секунд)
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ServerLevel overworld = server.overworld();
            long gameTime = overworld.getGameTime();
            if (gameTime % 100L != 0L) return;

            List<ServerPlayer> players = server.getPlayerList().getPlayers();
            if (players.isEmpty()) return;

            // Обновляем очки активности игроков (бег, прыжки, новые достижения)
            for (ServerPlayer player : players) {
                if (player.isSprinting()) {
                    addActivity(player.getUUID(), 2);
                }
                if (!player.onGround() && player.getDeltaMovement().y > 0.1) {
                    addActivity(player.getUUID(), 2);
                }

                // Проверка новых достижений (очень сильно привлекает Мсье: +45 очков за каждое)
                int unlockedAdvancements = countUnlockedAdvancements(server, player);
                int previousCount = LAST_ADVANCEMENT_COUNT.getOrDefault(player.getUUID(), unlockedAdvancements);
                if (unlockedAdvancements > previousCount) {
                    int diff = unlockedAdvancements - previousCount;
                    addActivity(player.getUUID(), diff * 45);
                }
                LAST_ADVANCEMENT_COUNT.put(player.getUUID(), unlockedAdvancements);
            }

            // Проверяем, не существует ли уже Мсье в мире (СТРОГО ОДИН НА ВЕСЬ СЕРВЕР)
            if (isMonsieurAlreadyInWorld(overworld, players)) {
                return;
            }

            // На стадии 0/1 Мсье появляется ТОЛЬКО ночью
            if (overworld.isDay()) {
                return;
            }

            long currentDay = overworld.getDayTime() / 24000L; // 0 = 1-й день, 1 = 2-я ночь, 2 = 3-я ночь, 6 = 7-я ночь
            if (currentDay == lastSpawnAttemptDay) {
                return; // Максимум одна попытка появления за ночь
            }

            // Выбираем самого активного ("шумного") игрока
            ServerPlayer mostActivePlayer = null;
            int maxActivity = -1;
            for (ServerPlayer player : players) {
                int act = PLAYER_ACTIVITY.getOrDefault(player.getUUID(), 0);
                if (act > maxActivity) {
                    maxActivity = act;
                    mostActivePlayer = player;
                }
            }

            if (mostActivePlayer == null) return;

            // Логика дней появления:
            // - Первая ночь (currentDay == 0): не появляется вообще
            // - 2-3 ночи (currentDay == 1 или 2): только при ОЧЕНЬ высокой активности (>= 250 очков)
            // - 4-6 ночи (currentDay >= 3): при средней активности (>= 120 очков)
            // - 7+ ночь (currentDay >= 6): приходит даже к тихому игроку (>= 0 очков)
            boolean canSpawn = false;
            if (currentDay >= 6) {
                canSpawn = true;
            } else if (currentDay >= 3 && maxActivity >= 120) {
                canSpawn = true;
            } else if (currentDay >= 1 && maxActivity >= 250) {
                canSpawn = true;
            }

            if (canSpawn) {
                lastSpawnAttemptDay = currentDay;
                if (trySpawnNearPlayer(overworld, mostActivePlayer)) {
                    // Сбрасываем часть активности после визита
                    PLAYER_ACTIVITY.put(mostActivePlayer.getUUID(), maxActivity / 3);
                }
            }
        });
    }

    public static void addActivity(UUID uuid, int amount) {
        PLAYER_ACTIVITY.put(uuid, PLAYER_ACTIVITY.getOrDefault(uuid, 0) + amount);
    }

    public static int getActivity(UUID uuid) {
        return PLAYER_ACTIVITY.getOrDefault(uuid, 0);
    }

    private static int countUnlockedAdvancements(MinecraftServer server, ServerPlayer player) {
        int count = 0;
        for (var holder : server.getAdvancements().getAllAdvancements()) {
            // Считаем только настоящие достижения (игнорируем рецепты крафта)
            if (holder.value().display().isPresent()) {
                if (player.getAdvancements().getOrStartProgress(holder).isDone()) {
                    count++;
                }
            }
        }
        return count;
    }

    private static boolean isMonsieurAlreadyInWorld(ServerLevel level, List<ServerPlayer> players) {
        // Проверяем вокруг всех игроков и в загруженных чанках
        for (ServerPlayer player : players) {
            AABB hugeBox = player.getBoundingBox().inflate(256.0);
            if (!level.getEntitiesOfClass(MonsieurEntity.class, hugeBox).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static boolean trySpawnNearPlayer(ServerLevel level, ServerPlayer player) {
        // Спавним на дистанции 22–32 блоков от игрока (в тени/на поверхности)
        for (int attempt = 0; attempt < 15; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0;
            double distance = 22.0 + level.random.nextDouble() * 10.0;

            int x = (int) (player.getX() + Math.cos(angle) * distance);
            int z = (int) (player.getZ() + Math.sin(angle) * distance);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);

            BlockPos spawnPos = new BlockPos(x, y, z);
            if (!level.getBlockState(spawnPos.below()).isSolid()) continue;
            if (!level.getBlockState(spawnPos).isAir() || !level.getBlockState(spawnPos.above()).isAir()) continue;

            MonsieurEntity monsieur = MonsieurMod.MONSIEUR.create(level);
            if (monsieur != null) {
                monsieur.moveTo(x + 0.5, y, z + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
                monsieur.setStage(0); // Первая стадия: наблюдение джентльмена
                level.addFreshEntity(monsieur);

                // Тихий атмосферный звук появления вдалеке
                level.playSound(null, player.blockPosition(), SoundEvents.AMBIENT_CAVE.value(), SoundSource.AMBIENT, 0.6F, 0.7F);
                return true;
            }
        }
        return false;
    }
}
