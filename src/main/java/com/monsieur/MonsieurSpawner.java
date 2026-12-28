package com.monsieur;

import com.monsieur.entity.MonsieurEntity;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class MonsieurSpawner {
    private static final Map<UUID, Integer> PLAYER_ACTIVITY = new HashMap<>();
    private static final Map<UUID, Integer> LAST_ADVANCEMENT_COUNT = new HashMap<>();
    private static long lastSpawnTick = -9999L;
    private static long lastPresenceEventTick = -9999L;

    public static void register() {
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (!world.isClientSide() && world instanceof ServerLevel serverLevel) {
                addActivity(player.getUUID(), 4);
                MonsieurMemory memory = MonsieurMemory.get(serverLevel);
                if (pos.getY() < 52) {
                    memory.recordCaveVisit(pos);
                }
            }
        });

        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (!world.isClientSide() && world instanceof ServerLevel serverLevel) {
                addActivity(player.getUUID(), 3);
                BlockPos pos = hitResult.getBlockPos();
                BlockState state = world.getBlockState(pos);
                MonsieurMemory memory = MonsieurMemory.get(serverLevel);

                if (state.is(BlockTags.BEDS)) {
                    memory.recordHome(pos.above());
                }
            }
            return InteractionResult.PASS;
        });

        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, entity, killedEntity) -> {
            if (entity instanceof ServerPlayer player) {
                addActivity(player.getUUID(), 8);
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ServerLevel overworld = server.overworld();
            long gameTime = overworld.getGameTime();
            if (gameTime % 60L != 0L) return; // Проверка каждые 3 секунды

            List<ServerPlayer> players = server.getPlayerList().getPlayers();
            if (players.isEmpty()) return;

            MonsieurMemory memory = MonsieurMemory.get(overworld);
            int currentStage = memory.getStage();

            for (ServerPlayer player : players) {
                if (player.isSprinting()) addActivity(player.getUUID(), 3);
                if (!player.onGround() && player.getDeltaMovement().y > 0.1) addActivity(player.getUUID(), 3);
                addActivity(player.getUUID(), 1); // Базовая активность даже при спокойной игре

                int unlockedAdvancements = countUnlockedAdvancements(server, player);
                int previousCount = LAST_ADVANCEMENT_COUNT.getOrDefault(player.getUUID(), unlockedAdvancements);
                if (unlockedAdvancements > previousCount) {
                    addActivity(player.getUUID(), (unlockedAdvancements - previousCount) * 45);
                }
                LAST_ADVANCEMENT_COUNT.put(player.getUUID(), unlockedAdvancements);

                if (player.getY() < 52.0) {
                    memory.recordCaveVisit(player.blockPosition());
                } else if (!overworld.canSeeSky(player.blockPosition())) {
                    memory.recordHome(player.blockPosition());
                } else {
                    memory.recordFavoriteSpot(player.blockPosition());
                }

                List<Villager> villagers = overworld.getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(24.0));
                if (!villagers.isEmpty()) {
                    memory.recordVillage(player.blockPosition());
                }
            }

            if (isMonsieurAlreadyInWorld(overworld, players)) {
                return;
            }

            ServerPlayer targetPlayer = null;
            int maxActivity = -1;
            for (ServerPlayer player : players) {
                if (player.isSpectator()) continue;
                int act = PLAYER_ACTIVITY.getOrDefault(player.getUUID(), 0);
                if (act > maxActivity) {
                    maxActivity = act;
                    targetPlayer = player;
                }
            }

            if (targetPlayer == null) return;

            // Частые события «невидимого присутствия» (каждые 35 секунд с высоким шансом)
            if (gameTime - lastPresenceEventTick > 700L && overworld.random.nextFloat() < 0.65F) {
                lastPresenceEventTick = gameTime;
                triggerInvisiblePresenceEvent(overworld, targetPlayer, memory, currentStage);
            }

            // Логика частого спавна:
            // На 1-2 стадии появляется каждую ночь (перезарядка всего 1.5 минуты = 1800 тиков)
            // На 3+ стадии может прийти и днём, и ночью!
            boolean timeAllowed = (currentStage >= 3) || !overworld.isDay();
            long cooldown = (currentStage >= 5) ? 1000L : 1800L;

            if (timeAllowed && (gameTime - lastSpawnTick > cooldown) && maxActivity >= 15) {
                lastSpawnTick = gameTime;
                if (trySpawnNearPlayer(overworld, targetPlayer, memory, currentStage)) {
                    PLAYER_ACTIVITY.put(targetPlayer.getUUID(), maxActivity / 2);
                }
            }
        });
    }

    private static void triggerInvisiblePresenceEvent(ServerLevel level, ServerPlayer player, MonsieurMemory memory, int stage) {
        int roll = level.random.nextInt(4);

        if (roll == 0) {
            // 1. Фантомные шаги прямо за спиной игрока
            Vec3 behind = player.position().subtract(player.getLookAngle().scale(4.5));
            BlockPos stepPos = BlockPos.containing(behind.x, player.getY(), behind.z);
            level.playSound(null, stepPos, SoundEvents.GRASS_STEP, SoundSource.AMBIENT, 0.9F, 0.72F);
            level.playSound(null, stepPos, SoundEvents.STONE_STEP, SoundSource.AMBIENT, 0.7F, 0.68F);
        } else if (roll == 1 && stage >= 2) {
            // 2. Вспышка пары узких глаз (белый + алый) в темноте или за окном
            Vec3 forward = player.getLookAngle().normalize();
            Vec3 eyeCenter = player.getEyePosition().add(forward.scale(8.5));
            level.sendParticles(ParticleTypes.END_ROD, eyeCenter.x - 0.22, eyeCenter.y, eyeCenter.z, 2, 0.01, 0.02, 0.01, 0.0);
            level.sendParticles(ParticleTypes.CRIMSON_SPORE, eyeCenter.x + 0.22, eyeCenter.y, eyeCenter.z, 4, 0.02, 0.03, 0.02, 0.0);
            level.playSound(null, BlockPos.containing(eyeCenter), SoundEvents.ENDERMAN_STARE, SoundSource.AMBIENT, 0.25F, 0.55F);
        } else if (roll == 2 && stage >= 2 && memory.hasHome()) {
            // 3. В доме игрока неожиданно появляется синий цветок или подаренный ранее цветок
            BlockPos home = memory.getHomePos();
            if (player.blockPosition().distSqr(home) < 1600.0) {
                ItemStack flower = getRememberedOrBlueFlower(memory);
                ItemEntity item = new ItemEntity(level, home.getX() + 0.5, home.getY() + 0.4, home.getZ() + 0.5, flower);
                item.setPickUpDelay(10);
                level.addFreshEntity(item);
                level.sendParticles(ParticleTypes.SMOKE, home.getX() + 0.5, home.getY() + 0.5, home.getZ() + 0.5, 8, 0.2, 0.2, 0.2, 0.01);
            }
        } else if (roll == 3 && stage >= 6 && memory.hasHome()) {
            // 4. При возвращении домой Месье уже ждёт внутри комнаты
            BlockPos home = memory.getHomePos();
            if (player.blockPosition().distSqr(home) < 256.0 && !level.canSeeSky(home)) {
                spawnMonsieurAt(level, home, memory, stage);
                player.displayClientMessage(Component.literal("§7§o«Вы вернулись... Я ждал.»"), true);
            }
        }
    }

    private static ItemStack getRememberedOrBlueFlower(MonsieurMemory memory) {
        String remembered = memory.getRememberedGift();
        if (remembered.equals("rose")) return new ItemStack(MonsieurFlowers.ROSE);
        if (remembered.equals("lavender")) return new ItemStack(MonsieurFlowers.LAVENDER);
        return new ItemStack(Items.BLUE_ORCHID);
    }

    public static void addActivity(UUID uuid, int amount) {
        PLAYER_ACTIVITY.put(uuid, PLAYER_ACTIVITY.getOrDefault(uuid, 0) + amount);
    }

    private static int countUnlockedAdvancements(MinecraftServer server, ServerPlayer player) {
        int count = 0;
        for (var holder : server.getAdvancements().getAllAdvancements()) {
            if (holder.value().display().isPresent() && player.getAdvancements().getOrStartProgress(holder).isDone()) {
                count++;
            }
        }
        return count;
    }
        private static boolean isMonsieurAlreadyInWorld(ServerLevel level, List<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            if (!level.getEntitiesOfClass(MonsieurEntity.class, player.getBoundingBox().inflate(256.0)).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static boolean trySpawnNearPlayer(ServerLevel level, ServerPlayer player, MonsieurMemory memory, int stage) {
        double minDist = (stage <= 2) ? 18.0 : (stage <= 5 ? 12.0 : 7.0);
        double maxDist = (stage <= 2) ? 28.0 : (stage <= 5 ? 20.0 : 14.0);

        for (int attempt = 0; attempt < 20; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0;
            double distance = minDist + level.random.nextDouble() * (maxDist - minDist);

            int x = (int) (player.getX() + Math.cos(angle) * distance);
            int z = (int) (player.getZ() + Math.sin(angle) * distance);
            int y = (player.getY() < 52.0)
                    ? (int) player.getY()
                    : level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);

            BlockPos spawnPos = new BlockPos(x, y, z);
            if (!level.getBlockState(spawnPos.below()).isSolid()) continue;
            if (!level.getBlockState(spawnPos).isAir() || !level.getBlockState(spawnPos.above()).isAir()) continue;

            if (spawnMonsieurAt(level, spawnPos, memory, stage)) {
                level.playSound(null, player.blockPosition(), SoundEvents.AMBIENT_CAVE.value(), SoundSource.AMBIENT, 0.55F, 0.75F);
                return true;
            }
        }
        return false;
    }

    private static boolean spawnMonsieurAt(ServerLevel level, BlockPos pos, MonsieurMemory memory, int stage) {
        MonsieurEntity monsieur = MonsieurMod.MONSIEUR.create(level);
        if (monsieur == null) return false;
        monsieur.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
        monsieur.syncFromMemory(memory);
        if (monsieur.getStage() < 1) {
            monsieur.setStage(Math.max(1, stage));
        }
        level.addFreshEntity(monsieur);
        return true;
    }
}
